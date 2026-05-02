package com.navy.canteen.data.local.foodmenu

import androidx.room.withTransaction
import com.navy.canteen.data.local.AppDatabase
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.flow.first
import java.util.Date

class FoodMenuScheduleRepository(
    private val db: AppDatabase
) {
    private val foodMenuScheduleDao = db.foodMenuScheduleDao()
    private val foodMenuScheduleItemDao = db.foodMenuScheduleItemDao()
    private val foodMenuDao = db.foodMenuDao()

    suspend fun createSchedule(schedule: FoodMenuSchedule): Long {
        return foodMenuScheduleDao.insert(schedule)
    }

    suspend fun updateSchedule(schedule: FoodMenuSchedule) {
        foodMenuScheduleDao.update(schedule)
    }

    suspend fun getScheduleById(id: Int): FoodMenuSchedule? {
        return foodMenuScheduleDao.getById(id)
    }

    suspend fun findScheduleByChefSlotAndDate(chefId: Int, menuDate: Date, menuSlot: Int): FoodMenuSchedule? {
        return foodMenuScheduleDao.findByChefSlotAndDate(chefId, menuDate, menuSlot)
    }

    suspend fun deleteSchedule(schedule: FoodMenuSchedule) {
        val deletedSchedule = schedule.copy(isDeleted = true)
        foodMenuScheduleDao.update(deletedSchedule)
    }

    suspend fun addScheduleItem(item: FoodMenuScheduleItem): Long {
        return foodMenuScheduleItemDao.insert(item)
    }

    suspend fun updateScheduleItem(item: FoodMenuScheduleItem) {
        foodMenuScheduleItemDao.update(item)
    }

    suspend fun getItemsForSchedule(scheduleId: Int): List<FoodMenuScheduleItem> {
        return foodMenuScheduleItemDao.getItemsForSchedule(scheduleId)
    }

    suspend fun getFoodMenuItemsForSchedule(scheduleId: Int): List<FoodMenu> {
        val itemIds = foodMenuScheduleItemDao.getItemsForSchedule(scheduleId).map { it.foodMenuId }
        return foodMenuDao.getFoodMenusByIds(itemIds)
    }

    suspend fun getScheduledFoodMenuDetailsForDateAndSlot(date: Date, menuSlot: Int): List<ScheduledFoodMenuItemDetails> {
        return foodMenuScheduleDao.getScheduledFoodMenuDetailsForDateAndSlot(date, menuSlot)
    }

    suspend fun removeScheduleItem(id: Int) {
        foodMenuScheduleItemDao.deleteById(id)
    }

    suspend fun markItemsAsDeletedForSchedule(scheduleId: Int) {
        foodMenuScheduleItemDao.markItemsAsDeletedForSchedule(scheduleId)
    }

    suspend fun findByScheduleAndFoodMenuId(scheduleId: Int, foodMenuId: Int): FoodMenuScheduleItem? {
        return foodMenuScheduleItemDao.findByScheduleAndFoodMenuId(scheduleId, foodMenuId)
    }

    suspend fun saveFoodMenuSchedule(schedule: FoodMenuSchedule, foodMenuIds: List<Int>): FoodMenuSchedule {
        return db.withTransaction {
            var scheduleId = schedule.id
            if (scheduleId == 0) { // New schedule, insert and get id
                scheduleId = foodMenuScheduleDao.insert(schedule).toInt()
            } else { // Existing schedule, update
                foodMenuScheduleDao.update(schedule)
            }

            val existingItems = foodMenuScheduleItemDao.getItemsForSchedule(scheduleId)

            // Items to be removed (present in DB but not in new list)
            val itemsToRemove = existingItems.filter { it.foodMenuId !in foodMenuIds }
            itemsToRemove.forEach {
                if (!it.isDeleted) {
                    foodMenuScheduleItemDao.update(it.copy(isDeleted = true))
                }
            }

            // Items to be added or re-enabled
            foodMenuIds.forEach { foodMenuId ->
                val existingItem = existingItems.find { it.foodMenuId == foodMenuId }
                if (existingItem != null) {
                    // if it was marked as deleted, un-delete it.
                    if (existingItem.isDeleted) {
                        foodMenuScheduleItemDao.update(existingItem.copy(isDeleted = false))
                    }
                } else {
                    // new item, insert it
                    val newItem = FoodMenuScheduleItem(scheduleId = scheduleId, foodMenuId = foodMenuId)
                    foodMenuScheduleItemDao.insert(newItem)
                }
            }
            getScheduleById(scheduleId)!!
        }
    }

    suspend fun getSchedules(fromDate: Date, toDate: Date, chefId: Int?, menuSlot: Int?): List<FoodMenuSchedule> {
        return foodMenuScheduleDao.getSchedules(fromDate.withoutTimeUTC(), toDate.withoutTimeUTC(), chefId, menuSlot)
    }

    suspend fun isFoodMenuInUse(foodMenuId: Int): Boolean {
        return foodMenuScheduleItemDao.countByFoodMenuId(foodMenuId) > 0
    }
}
