package com.navy.canteen.data.local.slot

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class SlotSettings(
    @PrimaryKey
    val menuSlot: Int,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
)
