package com.navy.canteen.data.local.sync

import java.util.Date

data class FoodMenuSync(
    val rowGuid: String,
    val menuName: String,
    val menuDesc: String?,
    val foodType: Int,
    val photoData: String? = null,
    val photoName: String? = null,
    val createdByLoginId: String,
    val createdOn: Date?,
    val updatedByLoginId: String,
    val updatedOn: Date?,
    val isDeleted: Boolean = false
)
