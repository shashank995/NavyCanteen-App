package com.navy.canteen.data.local.foodmenu

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodMenuDao {

    @Query("SELECT * FROM food_menus WHERE rowGuid = :guid AND isDeleted = 0 LIMIT 1")
    suspend fun getFoodMenuByGuid(guid: String): FoodMenu?

    @Query("SELECT * FROM food_menus WHERE isDeleted = 0")
    fun getAllFoodMenus(): Flow<List<FoodMenu>>

    @Query("SELECT * FROM food_menus WHERE id IN (:ids) AND isDeleted = 0")
    suspend fun getFoodMenusByIds(ids: List<Int>): List<FoodMenu>

    @Query("SELECT * FROM food_menus WHERE id = :id AND isDeleted = 0 LIMIT 1")
    suspend fun getFoodMenuById(id: Int): FoodMenu?

    @Query("SELECT * FROM food_menus WHERE LOWER(menuName) = LOWER(:name) AND isDeleted = 0 LIMIT 1")
    suspend fun getFoodMenuByName(name: String): FoodMenu?

    @Query("SELECT * FROM food_menus WHERE menuName LIKE :query || '%' AND isDeleted = 0  ORDER BY menuName ASC LIMIT :limit OFFSET :offset")
    suspend fun searchFoodMenus(query: String, limit: Int, offset: Int): List<FoodMenu>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodMenu(foodMenu: FoodMenu): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodMenus(foodMenus: List<FoodMenu>)

    @Update
    suspend fun updateFoodMenu(foodMenu: FoodMenu)

    @Query("UPDATE food_menus SET isDeleted = 1 WHERE id = :foodMenuId")
    suspend fun deleteFoodMenu(foodMenuId: Int)

    @Transaction
    suspend fun upsert(foodMenu: FoodMenu) {
        val existingFoodMenu = getFoodMenuByGuid(foodMenu.rowGuid.toString())
        if (existingFoodMenu != null) {
            updateFoodMenu(foodMenu.copy(id = existingFoodMenu.id))
        } else {
            insertFoodMenu(foodMenu)
        }
    }
}
