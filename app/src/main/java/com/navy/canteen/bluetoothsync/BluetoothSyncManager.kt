package com.navy.canteen.bluetoothsync

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.util.UUID

class BluetoothSyncManager(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private val _pairedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDevice>> = _pairedDevices

    private val _connectionState = MutableStateFlow("Disconnected")
    val connectionState: StateFlow<String> = _connectionState

    private val _syncProgress = MutableStateFlow("")
    val syncProgress: StateFlow<String> = _syncProgress

    private val appUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var activeSocket: BluetoothSocket? = null
    private var connectionJob: Job? = null

    fun getPairedDevices() {
        if (bluetoothAdapter?.isEnabled != true) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        _pairedDevices.value = bluetoothAdapter.bondedDevices.toList()
    }

    fun updateSyncProgress(message: String) {
        _syncProgress.value = message
    }

    fun startServer(onDataReceived: (String) -> Unit) {
        disconnect()
        connectionJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return@launch
                val serverSocket: BluetoothServerSocket? = bluetoothAdapter?.listenUsingRfcommWithServiceRecord("CanteenApp", appUuid)
                _connectionState.value = "Listening for connection..."
                val clientSocket = serverSocket?.accept()

                activeSocket = clientSocket
                val deviceName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) "Unknown" else clientSocket?.remoteDevice?.name ?: "Unknown"
                _connectionState.value = "Connected to $deviceName"
                serverSocket?.close()

                listenForIncomingData(onDataReceived)

            } catch (e: IOException) {
                _connectionState.value = "Server Failed: ${e.message}"
                disconnect()
            }
        }
    }

    fun connect(device: BluetoothDevice, onDataReceived: (String) -> Unit) {
        disconnect()
        connectionJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return@launch
                _connectionState.value = "Connecting..."
                val socket = device.createRfcommSocketToServiceRecord(appUuid)
                socket.connect()

                activeSocket = socket
                val deviceName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) "Unknown" else device.name ?: "Unknown"
                _connectionState.value = "Connected to $deviceName"

                listenForIncomingData(onDataReceived)

            } catch (e: IOException) {
                _connectionState.value = "Connection Failed"
                disconnect()
            }
        }
    }

    private fun listenForIncomingData(onDataReceived: (String) -> Unit) {
        val dataInputStream = DataInputStream(activeSocket?.inputStream)
        while (activeSocket?.isConnected == true) {
            try {
                val messageLength = dataInputStream.readInt()
                val messageBytes = ByteArray(messageLength)
                dataInputStream.readFully(messageBytes)
                val receivedJson = String(messageBytes)
                onDataReceived(receivedJson)
            } catch (e: IOException) {
                // This is expected when the other side disconnects
                break
            }
        }
        // When the loop breaks, it means we are disconnected
        disconnect()
    }

    fun sendMessage(message: String) {
        if (activeSocket?.isConnected != true) {
            _syncProgress.value = "Not Connected"
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                _syncProgress.value = "Sending..."
                val dataOutputStream = DataOutputStream(activeSocket?.outputStream)
                val messageBytes = message.toByteArray()

                dataOutputStream.writeInt(messageBytes.size)
                dataOutputStream.write(messageBytes)
                dataOutputStream.flush()

                _syncProgress.value = "Sent Successfully"
            } catch (e: IOException) {
                _syncProgress.value = "Send Failed: ${e.message}"
                disconnect()
            }
        }
    }

    fun disconnect() {
        try {
            activeSocket?.close()
        } catch (_: IOException) { /* Ignore */ }
        activeSocket = null
        connectionJob?.cancel()
        _connectionState.value = "Disconnected"
        _syncProgress.value = ""
    }
}
