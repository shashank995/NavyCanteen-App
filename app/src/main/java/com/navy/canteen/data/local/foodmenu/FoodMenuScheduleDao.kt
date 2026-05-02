package com.navy.canteen.data.local.foodmenu

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import java.util.Date

@Dao
interface FoodMenuScheduleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: FoodMenuSchedule): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<FoodMenuSchedule>)

    @Update
    suspend fun update(schedule: FoodMenuSchedule)

    @Delete
    suspend fun deleteSchedules(schedules: List<FoodMenuSchedule>)

    @Query("SELECT * FROM food_menu_schedule WHERE isDeleted = 0")
    suspend fun getAll(): List<FoodMenuSchedule>

    @Query("SELECT * FROM food_menu_schedule WHERE id = :id AND isDeleted = 0")
    suspend fun getById(id: Int): FoodMenuSchedule?

    @Query("SELECT * FROM food_menu_schedule WHERE rowGuid = :guid LIMIT 1")
    suspend fun getScheduleByGuid(guid: String): FoodMenuSchedule?

    @Query("SELECT * FROM food_menu_schedule WHERE chefId = :chefId AND menuDate = :menuDate AND menuSlot = :menuSlot AND isDeleted = 0")
    suspend fun findByChefSlotAndDate(chefId: Int, menuDate: Date, menuSlot: Int): FoodMenuSchedule?

    @Query("UPDATE food_menu_schedule SET isDeleted = 1 WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query(
        """
        SELECT * FROM food_menu_schedule
        WHERE (:chefId IS NULL OR chefId = :chefId)
        AND (menuDate BETWEEN :fromDate AND :toDate)
        AND (:menuSlot IS NULL OR menuSlot = :menuSlot)
        AND isDeleted = 0
        ORDER BY menuDate DESC
        """
    )
    suspend fun getSchedules(
        fromDate: Date,
        toDate: Date,
        chefId: Int?,
        menuSlot: Int?
    ): List<FoodMenuSchedule>

    @Query("""
    SELECT
        fmsi.id,
        fms.id as scheduleId,
        fm.id as foodMenuId,
        fm.menuName as menuName,
        fm.foodType as foodType,
        fm.photoUri as photoUri,
        u.Id as chefId,
        u.userName as chefName
    FROM food_menu_schedule_items fmsi
    JOIN food_menu_schedule fms ON fmsi.scheduleId = fms.id
    JOIN food_menus fm ON fmsi.foodMenuId = fm.id
    LEFT JOIN users u ON fms.chefId = u.id
    WHERE date(fms.menuDate / 1000, 'unixepoch') = date(:date / 1000, 'unixepoch') AND fms.menuSlot = :menuSlot AND fms.isDeleted = 0 AND fmsi.isDeleted = 0
    """
    )
    suspend fun getScheduledFoodMenuDetailsForDateAndSlot(date: Date, menuSlot: Int): List<ScheduledFoodMenuItemDetails>
}