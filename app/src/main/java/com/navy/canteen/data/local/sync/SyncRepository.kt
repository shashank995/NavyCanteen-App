package com.navy.canteen.data.local.sync

import android.util.Base64
import com.google.gson.Gson
import com.navy.canteen.data.local.dinerfeedback.DinerFeedback
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuDao
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleDao
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItemDao
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.File
import java.net.URI
import java.util.Date
import java.util.UUID

class SyncRepository(
    private val syncQueueDao: SyncQueueDao,
    private val userDao: UserDao,
    private val foodMenuDao: FoodMenuDao,
    private val foodMenuScheduleDao: FoodMenuScheduleDao,
    private val foodMenuScheduleItemDao: FoodMenuScheduleItemDao,
    private val gson: Gson = Gson()
) {

    fun startListening() {
        SyncEventBus.events.onEach { event ->
            CoroutineScope(Dispatchers.IO).launch {
                when (event) {
                    is SyncEvent.UserUpserted -> enqueueUserRequest(event.user)
                    is SyncEvent.FoodMenuUpserted -> enqueueFoodMenuRequest(event.foodMenu)
                    is SyncEvent.DinerFeedbackUpserted -> enqueueDinerFeedbackRequest(event.dinerFeedback)
                    is SyncEvent.FoodMenuScheduleUpserted -> enqueueFoodMenuScheduleRequest(event.foodMenuSchedule)
                }
            }
        }.launchIn(CoroutineScope(Dispatchers.IO))

        // Trigger cleanup on start
        CoroutineScope(Dispatchers.IO).launch {
            clearAllCompletedSyncs()
        }
    }

    suspend fun clearAllCompletedSyncs() {
        syncQueueDao.clearAllCompletedSyncs()
    }

    fun getAllRequests(): Flow<List<SyncQueue>> = syncQueueDao.getAllRequestsFlow()
    
    fun getReceivedResponses(): Flow<List<SyncQueue>> = syncQueueDao.getAllReceivedResponsesFlow()

    fun getSyncSummary(): Flow<List<SyncSummary>> = syncQueueDao.getSyncSummaryFlow()

    fun getTotalPendingRequests(): Flow<Int> = syncQueueDao.getTotalPendingRequestsFlow()

    fun getReceivedSummary(): Flow<List<ReceivedSummary>> = syncQueueDao.getReceivedSummaryFlow()

    suspend fun updateSyncQueue(syncQueue: SyncQueue) {
        syncQueueDao.update(syncQueue)
    }

    suspend fun enqueueUserRequest(user: User) {
        val createdByUser = user.createdBy?.let { userDao.getUserById(it).first() }
        val updatedByUser = user.updatedBy?.let { userDao.getUserById(it).first() }

        val userSync = UserSync(
            rowGuid = user.rowGuid,
            loginId = user.loginId,
            password = user.password,
            userName = user.userName,
            userEmail = user.userEmail,
            mobileNumber = user.mobileNumber,
            createdByLoginId = createdByUser?.loginId ?: "",
            createdOn = user.createdOn,
            updatedByLoginId = updatedByUser?.loginId ?: "",
            updatedOn = user.updatedOn,
            role = user.role,
            isSystemUser = user.isSystemUser,
            isDeleted = user.isDeleted
        )

        val payload = SyncPayload(
            businessData = userSync,
            businessKey = user.rowGuid,
            lastUpdatedUtc = user.updatedOn?.time ?: user.createdOn?.time
        )
        enqueue(QueueType.USER, payload)
    }

    private suspend fun enqueueFoodMenuRequest(foodMenu: FoodMenu) {
        val createdByUser = foodMenu.createdBy?.let { userDao.getUserById(it).first() }
        val updatedByUser = foodMenu.updatedBy?.let { userDao.getUserById(it).first() }

        var photoData: String? = null
        var photoName: String? = null
        foodMenu.photoUri?.let {
            try {
                val file = File(URI.create(it).path)
                if (file.exists()) {
                    val bytes = file.readBytes()
                    photoData = Base64.encodeToString(bytes, Base64.DEFAULT)
                    photoName = file.name
                }
            } catch (e: Exception) {
                // Ignore error
            }
        }

        val foodMenuSync = FoodMenuSync(
            rowGuid = foodMenu.rowGuid,
            menuName = foodMenu.menuName,
            menuDesc = foodMenu.menuDesc,
            foodType = foodMenu.foodType,
            photoData = photoData,
            photoName = photoName,
            createdByLoginId = createdByUser?.loginId ?: "",
            createdOn = foodMenu.createdOn,
            updatedByLoginId = updatedByUser?.loginId ?: "",
            updatedOn = foodMenu.updatedOn,
            isDeleted = foodMenu.isDeleted
        )

        val payload = SyncPayload(
            businessData = foodMenuSync,
            businessKey = foodMenu.rowGuid,
            lastUpdatedUtc = foodMenu.updatedOn?.time ?: foodMenu.createdOn?.time
        )
        enqueue(QueueType.FOOD_MENU, payload)
    }

    private suspend fun enqueueFoodMenuScheduleRequest(foodMenuSchedule: FoodMenuSchedule) {
        val chef = userDao.getUserById(foodMenuSchedule.chefId).first()
        val createdByUser = foodMenuSchedule.createdBy?.let { userDao.getUserById(it).first() }
        val updatedByUser = foodMenuSchedule.updatedBy?.let { userDao.getUserById(it).first() }
        val items = foodMenuScheduleItemDao.getItemsForSchedule(foodMenuSchedule.id)
        val itemSyncList = items.mapNotNull { item ->
            foodMenuDao.getFoodMenuById(item.foodMenuId)?.let {
                FoodMenuScheduleItemSync(menuName = it.menuName, isDeleted = item.isDeleted)
            }
        }

        val foodMenuScheduleSync = FoodMenuScheduleSync(
            rowGuid = foodMenuSchedule.rowGuid,
            chefGuid = chef?.rowGuid ?: "",
            menuDate = foodMenuSchedule.menuDate,
            menuSlot = foodMenuSchedule.menuSlot,
            createdByLoginId = createdByUser?.loginId ?: "",
            createdOn = foodMenuSchedule.createdOn,
            updatedByLoginId = updatedByUser?.loginId ?: "",
            updatedOn = foodMenuSchedule.updatedOn,
            isDeleted = foodMenuSchedule.isDeleted,
            items = itemSyncList
        )

        val payload = SyncPayload(
            businessData = foodMenuScheduleSync,
            businessKey = foodMenuSchedule.id.toString(),
            lastUpdatedUtc = foodMenuSchedule.updatedOn?.time ?: foodMenuSchedule.createdOn?.time
        )
        enqueue(QueueType.FOOD_MENU_SCHEDULE, payload)
    }


    private suspend fun enqueueDinerFeedbackRequest(dinerFeedback: DinerFeedback) {
        val createdByUser = dinerFeedback.createdBy?.let { userDao.getUserById(it).first() }
        val foodMenu = dinerFeedback.foodMenuId?.let { foodMenuDao.getFoodMenuById(it) }
        val schedule = dinerFeedback.scheduleId?.let { foodMenuScheduleDao.getById(it) }
        val chef = dinerFeedback.chefId?.let { userDao.getUserById(it).first() }

        val dinerFeedbackSync = DinerFeedbackSync(
            rowGuid = dinerFeedback.rowGuid,
            date = dinerFeedback.date,
            menuName = foodMenu?.menuName,
            scheduleGuid = schedule?.rowGuid,
            menuSlot = dinerFeedback.menuSlot,
            chefGuid = chef?.rowGuid,
            rating = dinerFeedback.rating,
            comments = dinerFeedback.comments,
            dinerName = dinerFeedback.dinerName,
            dinerPhone = dinerFeedback.dinerPhone,
            createdByLoginId = createdByUser?.loginId,
            createdOn = dinerFeedback.createdOn
        )

        val payload = SyncPayload(
            businessData = dinerFeedbackSync,
            businessKey = dinerFeedback.rowGuid,
            lastUpdatedUtc = dinerFeedback.createdOn?.time
        )
        enqueue(QueueType.DINER_FEEDBACK, payload)
    }


    private suspend fun <T> enqueue(type: QueueType, payload: SyncPayload<T>) {
        val payloadJson = gson.toJson(payload)
        val syncQueue = SyncQueue(
            rowGuid = UUID.randomUUID(),
            businessKey = payload.businessKey,
            queueType = type,
            queueData = payloadJson,
            syncStatus = SyncStatus.NOT_STARTED,
            messageType = MessageType.REQUEST,
            sentTimeUtc = null,
            retryCount = 0,
            createdOn = Date()
        )
        syncQueueDao.insert(syncQueue)
    }
}
