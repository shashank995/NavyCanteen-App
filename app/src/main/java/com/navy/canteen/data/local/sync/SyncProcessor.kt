package com.navy.canteen.data.local.sync

import android.content.Context
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.navy.canteen.data.local.dinerfeedback.DinerFeedback
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackDao
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuDao
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleDao
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItem
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItemDao
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserDao
import com.navy.canteen.utils.FileUtils
import java.util.Date

class SyncProcessor(
    private val context: Context,
    private val syncQueueDao: SyncQueueDao,
    private val userDao: UserDao,
    private val foodMenuDao: FoodMenuDao,
    private val foodMenuScheduleDao: FoodMenuScheduleDao,
    private val foodMenuScheduleItemDao: FoodMenuScheduleItemDao,
    private val dinerFeedbackDao: DinerFeedbackDao,
    private val gson: Gson = GsonBuilder().setDateFormat("MMM d, yyyy HH:mm:ss").create()
) {

    companion object {
        private const val RESPONSE_TIMEOUT_MS = 120_000L // 60 seconds
        private const val MAX_RETRIES = 3
    }

    fun processIncomingRequest(requestJson: String): Pair<SyncQueue, SyncPayload<*>>? {
        return try {
            val incoming = gson.fromJson(requestJson, SyncQueue::class.java)
            val data = incoming.queueData ?: return null
            if (incoming.messageType != MessageType.REQUEST) return null

            val payload: SyncPayload<*> = when (incoming.queueType) {
                QueueType.USER -> {
                    val type = object : TypeToken<SyncPayload<UserSync>>() {}.type
                    gson.fromJson<SyncPayload<UserSync>>(data, type)
                }
                QueueType.FOOD_MENU -> {
                    val type = object : TypeToken<SyncPayload<FoodMenuSync>>() {}.type
                    gson.fromJson<SyncPayload<FoodMenuSync>>(data, type)
                }
                QueueType.FOOD_MENU_SCHEDULE -> {
                    val type = object : TypeToken<SyncPayload<FoodMenuScheduleSync>>() {}.type
                    gson.fromJson<SyncPayload<FoodMenuScheduleSync>>(data, type)
                }
                QueueType.DINER_FEEDBACK -> {
                    val type = object : TypeToken<SyncPayload<DinerFeedbackSync>>() {}.type
                    gson.fromJson<SyncPayload<DinerFeedbackSync>>(data, type)
                }
            }
            Pair(incoming, payload)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun applyIncomingUpsert(payload: SyncPayload<*>): Boolean {
        return try {
            when (val businessData = payload.businessData) {
                is UserSync -> {
                    val existingUser = if (businessData.loginId.isNotBlank()) {
                        userDao.getUserByLoginId(businessData.loginId)
                    } else {
                        userDao.getUserByGuid(businessData.rowGuid)
                    }
                    val createdByUser = userDao.getUserByLoginId(businessData.createdByLoginId)
                    val updatedByUser = userDao.getUserByLoginId(businessData.updatedByLoginId)

                    val userToSave = User(
                        id = existingUser?.id ?: 0,
                        rowGuid = businessData.rowGuid,
                        loginId = businessData.loginId,
                        password = businessData.password,
                        userName = businessData.userName,
                        userEmail = businessData.userEmail,
                        mobileNumber = businessData.mobileNumber,
                        createdBy = createdByUser?.id,
                        createdOn = businessData.createdOn,
                        updatedBy = updatedByUser?.id,
                        updatedOn = businessData.updatedOn,
                        role = businessData.role,
                        isSystemUser = businessData.isSystemUser,
                        isDeleted = businessData.isDeleted
                    )
                    userDao.insertUser(userToSave)
                }
                is FoodMenuSync -> {
                    val existing = foodMenuDao.getFoodMenuByName(businessData.menuName)
                    val createdByUser = userDao.getUserByLoginId(businessData.createdByLoginId)
                    val updatedByUser = userDao.getUserByLoginId(businessData.updatedByLoginId)

                    var photoUri: String? = existing?.photoUri
                    if (businessData.photoData != null && businessData.photoName != null) {
                        val decodedBytes = Base64.decode(businessData.photoData, Base64.DEFAULT)
                        val savedUri = FileUtils.saveImageFromBytes(context, decodedBytes, businessData.photoName)
                        if (savedUri != null) {
                            photoUri = savedUri.toString()
                        }
                    }

                    val menuToSave = FoodMenu(
                        id = existing?.id ?: 0,
                        rowGuid = businessData.rowGuid,
                        menuName = businessData.menuName,
                        menuDesc = businessData.menuDesc,
                        foodType = businessData.foodType,
                        photoUri = photoUri,
                        createdBy = createdByUser?.id,
                        createdOn = businessData.createdOn,
                        updatedBy = updatedByUser?.id,
                        updatedOn = businessData.updatedOn,
                        isDeleted = businessData.isDeleted
                    )
                    foodMenuDao.insertFoodMenu(menuToSave)
                }
                is FoodMenuScheduleSync -> {
                    val existing = foodMenuScheduleDao.getScheduleByGuid(businessData.rowGuid)
                    val chef = userDao.getUserByGuid(businessData.chefGuid)
                    val createdByUser = userDao.getUserByLoginId(businessData.createdByLoginId)
                    val updatedByUser = userDao.getUserByLoginId(businessData.updatedByLoginId)

                    val scheduleToSave = FoodMenuSchedule(
                        id = existing?.id ?: 0,
                        rowGuid = businessData.rowGuid,
                        chefId = chef?.id ?: 0,
                        menuDate = businessData.menuDate,
                        menuSlot = businessData.menuSlot,
                        createdBy = createdByUser?.id,
                        createdOn = businessData.createdOn,
                        updatedBy = updatedByUser?.id,
                        updatedOn = businessData.updatedOn,
                        isDeleted = businessData.isDeleted
                    )
                    val scheduleId = foodMenuScheduleDao.insert(scheduleToSave).toInt()
                    val actualScheduleId = if (existing != null) existing.id else scheduleId

                    // Handle items
                    businessData.items.forEach { itemSync ->
                        val foodMenu = foodMenuDao.getFoodMenuByName(itemSync.menuName)
                        foodMenu?.let {
                            val existingItem = foodMenuScheduleItemDao.findByScheduleAndFoodMenuId(actualScheduleId, it.id)
                            val itemToSave = FoodMenuScheduleItem(
                                id = existingItem?.id ?: 0,
                                scheduleId = actualScheduleId,
                                foodMenuId = it.id,
                                isDeleted = itemSync.isDeleted
                            )
                            foodMenuScheduleItemDao.insert(itemToSave)
                        }
                    }
                }
                is DinerFeedbackSync -> {
                    val existing = dinerFeedbackDao.getDinerFeedbackByGuid(businessData.rowGuid)
                    val foodMenu = businessData.menuName?.let { foodMenuDao.getFoodMenuByName(it) }
                    val schedule = businessData.scheduleGuid?.let { foodMenuScheduleDao.getScheduleByGuid(it) }
                    val chef = businessData.chefGuid?.let { userDao.getUserByGuid(it) }
                    val createdByUser = businessData.createdByLoginId?.let { userDao.getUserByLoginId(it) }

                    val feedbackToSave = DinerFeedback(
                        id = existing?.id ?: 0,
                        rowGuid = businessData.rowGuid,
                        date = businessData.date,
                        foodMenuId = foodMenu?.id,
                        scheduleId = schedule?.id,
                        menuSlot = businessData.menuSlot,
                        chefId = chef?.id,
                        rating = businessData.rating,
                        comments = businessData.comments,
                        dinerName = businessData.dinerName,
                        dinerPhone = businessData.dinerPhone,
                        createdBy = createdByUser?.id,
                        createdOn = businessData.createdOn
                    )
                    dinerFeedbackDao.insert(feedbackToSave)
                }
                else -> return false
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun buildResponse(incoming: SyncQueue, success: Boolean): SyncQueue {
        return SyncQueue(
            rowGuid = incoming.rowGuid,
            businessKey = incoming.businessKey,
            queueType = incoming.queueType,
            queueData = null,
            syncStatus = if (success) SyncStatus.COMPLETED else SyncStatus.IN_PROCESS,
            messageType = MessageType.RESPONSE,
            sentTimeUtc = null,
            createdOn = Date() // Assign current date time
        )
    }

    suspend fun finalizeResponse(responseJson: String): Boolean {
        return try {
            val ack = gson.fromJson(responseJson, SyncQueue::class.java)
            if (ack.messageType != MessageType.RESPONSE || ack.queueData != null) return false

            val localRequest = syncQueueDao.getByGuid(ack.rowGuid)
            if (localRequest != null) {
                val completedRequest = localRequest.copy(
                    syncStatus = SyncStatus.COMPLETED,
                    ackedUtc = Date()
                )
                syncQueueDao.update(completedRequest)
                return true
            }
            false
        } catch (e: Exception) {
            false
        }
    }

    suspend fun prepareNextResponseForSync(): SyncQueue? {
        val nextResponse = syncQueueDao.getNextPendingResponse()
        if (nextResponse != null) {
            // Update to indicate it's being handled. 
            // Responses are marked COMPLETED immediately upon being sent.
            val updatedResponse = nextResponse.copy(
                syncStatus = SyncStatus.COMPLETED,
                sentTimeUtc = Date()
            )
            syncQueueDao.update(updatedResponse)
            return nextResponse
        }
        return null
    }

    suspend fun prepareNextRequestForSync(): SyncQueue? {
        // We only prepare requests here, responses are handled by prepareNextResponseForSync
        val nextItem = syncQueueDao.getNextPendingRequest() ?: return null
        val now = Date().time

        if (nextItem.syncStatus == SyncStatus.IN_PROCESS) {
            val sentTime = nextItem.sentTimeUtc?.time ?: 0L
            if ((now - sentTime) > RESPONSE_TIMEOUT_MS) {
                // Timeout exceeded, reset to NOT_STARTED and increment retry to allow re-sending
                val retryItem = nextItem.copy(
                    //syncStatus = SyncStatus.NOT_STARTED,
                    retryCount = nextItem.retryCount + 1,
                    sentTimeUtc = Date()
                )
                syncQueueDao.update(retryItem)
                return retryItem
            } else {
                // Still waiting for response within timeout period
                return null
            }
        }

        // Fresh request or previously failed/reset request
        val updatedItem = nextItem.copy(
            syncStatus = SyncStatus.IN_PROCESS,
            sentTimeUtc = Date()
        )

        syncQueueDao.update(updatedItem)
        return updatedItem
    }

    suspend fun saveIncomingResponse(response: SyncQueue) {
        if (response.messageType == MessageType.RESPONSE) {
            val existing = syncQueueDao.getByGuid(response.rowGuid)
            val toSave = if (existing != null) {
                response.copy(
                    id = existing.id,
                    syncStatus = SyncStatus.NOT_STARTED,
                    createdOn = existing.createdOn
                )
            } else {
                response.copy(
                    id = 0,
                    syncStatus = SyncStatus.NOT_STARTED,
                    createdOn = Date()
                )
            }
            syncQueueDao.insert(toSave)
        }
    }
}
