package com.navy.canteen.data.local.foodmenu

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "food_menu_schedule_items",
    foreignKeys = [
        ForeignKey(
            entity = FoodMenuSchedule::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FoodMenu::class,
            parentColumns = ["id"],
            childColumns = ["foodMenuId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["scheduleId", "foodMenuId"], unique = true),
        Index(value = ["scheduleId"]),
        Index(value = ["foodMenuId"])
    ]
)
data class FoodMenuScheduleItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val scheduleId: Int,

    val foodMenuId: Int,

    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)
