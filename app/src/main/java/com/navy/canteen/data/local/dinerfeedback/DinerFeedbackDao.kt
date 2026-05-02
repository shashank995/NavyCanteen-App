package com.navy.canteen.data.local.dinerfeedback

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.navy.canteen.data.local.foodmenu.MenuSlot
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface DinerFeedbackDao {

    @Query("SELECT * FROM diner_feedback")
    fun getAll(): Flow<List<DinerFeedback>>

    @Query("SELECT id FROM diner_feedback WHERE scheduleId = :scheduleId LIMIT 1")
    suspend fun getFeedbackForFoodMenuSchedule(scheduleId: Int): Int?

    @Query("SELECT * FROM diner_feedback WHERE rowGuid = :guid LIMIT 1")
    suspend fun getDinerFeedbackByGuid(guid: String): DinerFeedback?

    @Query("""
        SELECT df.* FROM diner_feedback df
        JOIN food_menu_schedule fms ON df.scheduleId = fms.id
        LEFT JOIN food_menus fm ON df.foodMenuId = fm.id
        WHERE
            (:fromDate IS NULL OR fms.menuDate >= :fromDate) AND
            (:toDate IS NULL OR fms.menuDate <= :toDate) AND
            (:chefId IS NULL OR fms.chefId = :chefId) AND
            (:foodType IS NULL OR fm.foodType = :foodType) AND
            (:mealSlot IS NULL OR fms.menuSlot = :mealSlot)
    """)
    suspend fun getFilteredDinerFeedback(
        fromDate: Date?,
        toDate: Date?,
        chefId: Int?,
        foodType: Int?,
        mealSlot: Int?
    ): List<DinerFeedback>

    @Query("""
        SELECT
            COUNT(df.id) as totalReviews,
            AVG(df.rating) as averageRating
        FROM diner_feedback df
        JOIN food_menu_schedule fms ON df.scheduleId = fms.id
        LEFT JOIN food_menus fm ON df.foodMenuId = fm.id
        WHERE fms.menuDate BETWEEN :fromDate AND :toDate
        AND (:chefId IS NULL OR fms.chefId = :chefId)
        AND (:foodTypeId IS NULL OR fm.foodType = :foodTypeId)
        AND (:menuSlot IS NULL OR fms.menuSlot = :menuSlot)
    """)
    suspend fun getAnalyticsSummary(fromDate: Date, toDate: Date, chefId: Int?, foodTypeId: Int?, menuSlot: Int?): AnalyticsSummary

    @Query("""
        SELECT
            fm.menuName as foodName,
            fm.foodType as foodType,
            AVG(df.rating) as rating
        FROM diner_feedback df
        JOIN food_menu_schedule fms ON df.scheduleId = fms.id
        JOIN food_menus fm ON df.foodMenuId = fm.id
        WHERE fms.menuDate BETWEEN :fromDate AND :toDate
        AND (:chefId IS NULL OR fms.chefId = :chefId)
        AND (:foodTypeId IS NULL OR fm.foodType = :foodTypeId)
        AND (:menuSlot IS NULL OR fms.menuSlot = :menuSlot)
        GROUP BY fm.menuName, fm.foodType
        ORDER BY rating DESC
        LIMIT 5
    """)
    suspend fun getTopRatedFood(fromDate: Date, toDate: Date, chefId: Int?, foodTypeId: Int?, menuSlot: Int?): List<FoodRating>

    @Query("""
        SELECT
            fm.menuName as foodName,
            fm.foodType as foodType,
            AVG(df.rating) as rating
        FROM diner_feedback df
        JOIN food_menu_schedule fms ON df.scheduleId = fms.id
        JOIN food_menus fm ON df.foodMenuId = fm.id
        WHERE fms.menuDate BETWEEN :fromDate AND :toDate
        AND (:chefId IS NULL OR fms.chefId = :chefId)
        AND (:foodTypeId IS NULL OR fm.foodType = :foodTypeId)
        AND (:menuSlot IS NULL OR fms.menuSlot = :menuSlot)
        GROUP BY fm.menuName, fm.foodType
        ORDER BY rating ASC
        LIMIT 5
    """)
    suspend fun getLowestRatedFood(fromDate: Date, toDate: Date, chefId: Int?, foodTypeId: Int?, menuSlot: Int?): List<FoodRating>

    @Query("""
        SELECT
            u.userName as chefName,
            AVG(df.rating) as rating
        FROM diner_feedback df
        JOIN food_menu_schedule fms ON df.scheduleId = fms.id
        JOIN users u ON fms.chefId = u.id
        LEFT JOIN food_menus fm ON df.foodMenuId = fm.id
        WHERE fms.menuDate BETWEEN :fromDate AND :toDate
        AND (:foodTypeId IS NULL OR fm.foodType = :foodTypeId)
        AND (:menuSlot IS NULL OR fms.menuSlot = :menuSlot)
        GROUP BY u.userName
        ORDER BY rating DESC
        LIMIT 1
    """)
    suspend fun getBestRatedChef(fromDate: Date, toDate: Date, foodTypeId: Int?, menuSlot: Int?): ChefRating?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dinerFeedback: DinerFeedback)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDinerFeedbacks(dinerFeedbacks: List<DinerFeedback>)

    @Delete
    suspend fun deleteFeedback(feedback: List<DinerFeedback>)
}
