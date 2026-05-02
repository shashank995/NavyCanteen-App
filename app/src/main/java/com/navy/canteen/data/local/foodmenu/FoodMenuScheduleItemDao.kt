package com.navy.canteen.data.local.foodmenu

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface FoodMenuScheduleItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FoodMenuScheduleItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleItems(items: List<FoodMenuScheduleItem>)

    @Update
    suspend fun update(item: FoodMenuScheduleItem)

    @Query("SELECT * FROM food_menu_schedule_items")
    suspend fun getAll(): List<FoodMenuScheduleItem>

    @Query("SELECT * FROM food_menu_schedule_items WHERE scheduleId = :scheduleId AND isDeleted = 0")
    suspend fun getItemsForSchedule(scheduleId: Int): List<FoodMenuScheduleItem>

    @Query("SELECT * FROM food_menu_schedule_items WHERE scheduleId IN (:scheduleIds)")
    suspend fun getItemsForSchedules(scheduleIds: List<Int>): List<FoodMenuScheduleItem>

    @Query("SELECT * FROM food_menu_schedule_items WHERE scheduleId = :scheduleId AND foodMenuId = :foodMenuId")
    suspend fun findByScheduleAndFoodMenuId(scheduleId: Int, foodMenuId: Int): FoodMenuScheduleItem?

    @Query("UPDATE food_menu_schedule_items SET isDeleted = 1 WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM food_menu_schedule_items WHERE id IN (:ids)")
    suspend fun deleteItemsByIds(ids: List<Int>)

    @Query("UPDATE food_menu_schedule_items SET isDeleted = 1 WHERE scheduleId = :scheduleId")
    suspend fun markItemsAsDeletedForSchedule(scheduleId: Int)

    @Query("SELECT COUNT(*) FROM food_menu_schedule_items WHERE foodMenuId = :foodMenuId AND isDeleted = 0")
    suspend fun countByFoodMenuId(foodMenuId: Int): Int

}
