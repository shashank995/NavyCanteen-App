package com.navy.canteen.data.local.sync

import java.util.Date

data class DinerFeedbackSync(
    val rowGuid: String,
    val date: Date,
    val menuName: String?,
    val scheduleGuid: String?,
    val menuSlot: Int,
    val chefGuid: String?,
    val rating: Int?,
    val comments: String?,
    val dinerName: String,
    val dinerPhone: String,
    val createdByLoginId: String?,
    val createdOn: Date?
)
