package com.navy.canteen.data.local.foodmenu

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity(
    tableName = "food_menu_schedule",
    indices = [
        Index(value = ["chefId", "menuDate", "menuSlot"], unique = true),
        Index(value = ["chefId"])
    ]
)
data class FoodMenuSchedule(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rowGuid: String = UUID.randomUUID().toString(),
    val chefId: Int,
    val menuDate: Date,
    val menuSlot: Int,
    val createdBy: Int? = null,
    val createdOn: Date? = null,
    val updatedBy: Int? = null,
    val updatedOn: Date? = null,
    val isDeleted: Boolean = false
)
