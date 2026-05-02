package com.navy.canteen.data.local.foodmenu

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity(tableName = "food_menus")
data class FoodMenu(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rowGuid: String = UUID.randomUUID().toString(),
    val menuName: String,
    val menuDesc: String? = null,
    val foodType: Int,
    val photoUri: String? = null,
    val createdBy: Int? = null,
    val createdOn: Date? = null,
    val updatedBy: Int? = null,
    val updatedOn: Date? = null,
    val isDeleted: Boolean = false
)
