package com.navy.canteen.data.local.foodmenu

import androidx.room.ColumnInfo

data class ScheduledFoodMenuItemDetails(
    val id: Int, // food_menu_schedule_item.id
    val scheduleId: Int,
    val foodMenuId: Int,
    val menuName: String,
    val foodType: Int,
    val photoUri: String?,
    var chefId: Int,
    val chefName: String
)
