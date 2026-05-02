package com.navy.canteen.data.local.sync

import java.util.Date

data class FoodMenuScheduleSync(
    val rowGuid: String,
    val chefGuid: String,
    val menuDate: Date,
    val menuSlot: Int,
    val createdByLoginId: String,
    val createdOn: Date?,
    val updatedByLoginId: String,
    val updatedOn: Date?,
    val isDeleted: Boolean = false,
    val items: List<FoodMenuScheduleItemSync>
)
