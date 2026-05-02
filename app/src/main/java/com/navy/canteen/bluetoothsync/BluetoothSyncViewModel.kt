package com.navy.canteen.bluetoothsync

import android.app.Application
import android.bluetooth.BluetoothDevice
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.navy.canteen.data.local.sync.MessageType
import com.navy.canteen.data.local.sync.SyncProcessor
import com.navy.canteen.data.local.sync.SyncQueue
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.sync.SyncSummary
import com.navy.canteen.data.local.sync.ReceivedSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

// A specific packet for file data
data class FileTransfer(val filename: String, val content: ByteArray)

// A universal packet to distinguish between message types
enum class PacketType { TEXT, FILE, SYNC_DATA }
data class TransferPacket(val type: PacketType, val jsonData: String)

class BluetoothSyncViewModel(
    application: Application,
    val syncRepository: SyncRepository,
    private val syncProcessor: SyncProcessor,
    private val gson: Gson
) : AndroidViewModel(application) {

    private val bluetoothSyncManager = BluetoothSyncManager(application)

    val bluetoothAdapter = bluetoothSyncManager.bluetoothAdapter
    val pairedDevices = bluetoothSyncManager.pairedDevices
    val connectionState = bluetoothSyncManager.connectionState
    val syncProgress = bluetoothSyncManager.syncProgress

    private val _receivedMessage = MutableStateFlow("")
    val receivedMessage: StateFlow<String> = _receivedMessage.asStateFlow()

    val syncSummary: Flow<List<SyncSummary>> = syncRepository.getSyncSummary()
    val receivedSummary: Flow<List<ReceivedSummary>> = syncRepository.getReceivedSummary()

    private var isSyncing = false
    private var isSendingResponses = false
    private val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        clearAllCompletedSyncs()
    }

    // The receiver logic is now smarter
    private val onDataReceived: (String) -> Unit = { jsonString ->
        viewModelScope.launch {
            try {
                val packet = gson.fromJson(jsonString, TransferPacket::class.java)
                when (packet.type) {
                    PacketType.TEXT -> {
                        _receivedMessage.value = "Received Text: '${packet.jsonData}'"
                    }
                    PacketType.FILE -> {
                        val fileTransfer = gson.fromJson(packet.jsonData, FileTransfer::class.java)
                        saveReceivedFile(fileTransfer.filename, fileTransfer.content)
                    }
                    PacketType.SYNC_DATA -> {
                        handleIncomingSyncData(packet.jsonData)
                    }
                }
            } catch (e: Exception) {
                _receivedMessage.value = "Received data, but format was incorrect."
            }
        }
    }

    private suspend fun handleIncomingSyncData(jsonData: String) {
        // 1. Try processing as a Response (Finalize sender side)
        val ack = try { gson.fromJson(jsonData, SyncQueue::class.java) } catch (e: Exception) { null }
        if (ack != null && ack.messageType == MessageType.RESPONSE) { // RESPONSE
            val finalized = syncProcessor.finalizeResponse(jsonData)
            if (finalized) {
                _receivedMessage.value = "Sync Acknowledgement Received"
                return
            }
        }

        // 2. Try processing as a Request (Receiver side)
        val requestPair = syncProcessor.processIncomingRequest(jsonData)
        if (requestPair != null) {
            val (incoming, payload) = requestPair
            
            // Apply and prepare response record
            val success = syncProcessor.applyIncomingUpsert(payload)
            val response = syncProcessor.buildResponse(incoming, success)
            
            // Save as a local RESPONSE item to be picked up by the dedicated response loop
            syncProcessor.saveIncomingResponse(response)
            
            _receivedMessage.value = "Processed Sync Request: ${incoming.queueType}"
            
            // Initiate dedicated response loop
            sendPendingResponses()
        }
    }

    private fun saveReceivedFile(filename: String, content: ByteArray) {
        try {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, filename)
            FileOutputStream(file).use { it.write(content) }
            _receivedMessage.value = "Saved file: '$filename' to Downloads folder."
        } catch (e: Exception) {
            _receivedMessage.value = "Failed to save file: ${e.message}"
        }
    }

    fun getPairedDevices() {
        bluetoothSyncManager.getPairedDevices()
    }

    fun startServer() {
        bluetoothSyncManager.startServer(onDataReceived)
    }

    fun connectToDevice(device: BluetoothDevice) {
        bluetoothSyncManager.connect(device, onDataReceived)
    }

    fun syncData() {
        if (isSyncing) return
        viewModelScope.launch {
            try {
                updateSyncProgress("Starting sync loop.")
                startSyncLoop()
            } catch (e: Exception) {
                updateSyncProgress("Sync failed: ${e.message}")
            }
        }
    }

    private fun startSyncLoop() {
        if (isSyncing) return
        isSyncing = true
        
        viewModelScope.launch {
            while (isSyncing && connectionState.value.startsWith("Connected")) {
                val nextRequest = syncProcessor.prepareNextRequestForSync()
                if (nextRequest != null) {
                    val requestJson = gson.toJson(nextRequest)
                    val packet = TransferPacket(PacketType.SYNC_DATA, requestJson)
                    bluetoothSyncManager.sendMessage(gson.toJson(packet))
                    updateSyncProgress("Sending Request for ${nextRequest.queueType}...")
                } else {
                    delay(2000) 
                }
                delay(500)
            }
            isSyncing = false
            updateSyncProgress("Sync loop stopped.")
        }
    }

    fun sendPendingResponses() {
        if (isSendingResponses) return
        isSendingResponses = true
        
        viewModelScope.launch {
            while (isSendingResponses && connectionState.value.startsWith("Connected")) {
                val nextResponse = syncProcessor.prepareNextResponseForSync()
                if (nextResponse != null) {
                    val responseJson = gson.toJson(nextResponse)
                    val packet = TransferPacket(PacketType.SYNC_DATA, responseJson)
                    bluetoothSyncManager.sendMessage(gson.toJson(packet))
                    updateSyncProgress("Sending Response for ${nextResponse.queueType}...")
                    delay(200) // Small delay between responses
                } else {
                    // No more responses to send
                    break
                }
            }
            isSendingResponses = false
        }
    }

    fun clearAllCompletedSyncs() {
        viewModelScope.launch {
            syncRepository.clearAllCompletedSyncs()
        }
    }

    fun sendFile(uri: Uri) {
        val context = getApplication<Application>().applicationContext
        val fileContent = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        var fileName = "Unknown File"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    fileName = cursor.getString(nameIndex)
                }
            }
        }

        if (fileContent != null) {
            val fileTransfer = FileTransfer(fileName, fileContent)
            val fileJson = gson.toJson(fileTransfer)
            val packet = TransferPacket(PacketType.FILE, fileJson)
            bluetoothSyncManager.sendMessage(gson.toJson(packet))
        } else {
            updateSyncProgress("Error reading file content.")
        }
    }
    
    fun sendTextMessage(message: String) {
        if (message.isNotBlank()) {
            val packet = TransferPacket(PacketType.TEXT, message)
            bluetoothSyncManager.sendMessage(gson.toJson(packet))
        }
    }

    fun updateSyncProgress(message: String) {
        bluetoothSyncManager.updateSyncProgress(message)
    }

    fun disconnect() {
        isSyncing = false
        isSendingResponses = false
        bluetoothSyncManager.disconnect()
    }

    override fun onCleared() {
        super.onCleared()
        disconnect()
    }
}
