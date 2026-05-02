package com.navy.canteen.data.local.dinerfeedback

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity(
    tableName = "diner_feedback",
    indices = [Index(value = ["foodMenuId"]), Index(value = ["scheduleId"]), Index(value = ["chefId"]), Index(value = ["menuSlot"])]
)
data class DinerFeedback(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rowGuid: String = UUID.randomUUID().toString(),
    val date: Date,
    val foodMenuId: Int? = null,
    val scheduleId: Int? = null,
    val menuSlot: Int,
    val chefId: Int? = null,
    val rating: Int? = null,
    val comments: String? = null,
    val dinerName: String,
    val dinerPhone: String,
    val createdBy: Int? = null,
    val createdOn: Date? = null
)
