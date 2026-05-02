package com.navy.canteen.data.local.foodmenu

import kotlinx.coroutines.flow.Flow

class FoodMenuRepository(private val foodMenuDao: FoodMenuDao) {

    fun getAllFoodMenus(): Flow<List<FoodMenu>> = foodMenuDao.getAllFoodMenus()

    suspend fun getFoodMenuByName(name: String): FoodMenu? {
        return foodMenuDao.getFoodMenuByName(name)
    }

    suspend fun insertFoodMenu(foodMenu: FoodMenu) : Long {
        return foodMenuDao.insertFoodMenu(foodMenu)
    }

    suspend fun updateFoodMenu(foodMenu: FoodMenu) {
        foodMenuDao.updateFoodMenu(foodMenu)
    }

    suspend fun deleteFoodMenu(foodMenu: FoodMenu) {
        foodMenuDao.deleteFoodMenu(foodMenu.id)
    }

}
