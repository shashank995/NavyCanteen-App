package com.navy.canteen.utils

import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.slot.SlotSettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.util.Calendar

class TimeBasedMenuSlot(private val slotSettingsRepository: SlotSettingsRepository) {

    fun getCurrentMenuSlotFlow(): Flow<MenuSlot?> {
        return flow {
            while (true) {
                val slotSettings = slotSettingsRepository.getSlotSettings().first()
                val calendar = Calendar.getInstance()
                val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
                val currentMinute = calendar.get(Calendar.MINUTE)
                val currentTimeInMinutes = currentHour * 60 + currentMinute

                // Determine current slot, handling overnight slots
                val currentSlot = slotSettings.find {
                    val startTime = it.startHour * 60 + it.startMinute
                    val endTime = it.endHour * 60 + it.endMinute

                    if (startTime > endTime) { // Overnight slot
                        currentTimeInMinutes >= startTime || currentTimeInMinutes < endTime
                    } else { // Same day slot
                        currentTimeInMinutes >= startTime && currentTimeInMinutes < endTime
                    }
                }?.let { MenuSlot.fromInt(it.menuSlot) }

                emit(currentSlot)

                // Calculate delay until the next slot boundary (start or end of a slot)
                val boundaryTimes = slotSettings.flatMap {
                    listOf(it.startHour * 60 + it.startMinute, it.endHour * 60 + it.endMinute)
                }.distinct().sorted()

                val nextBoundaryTime = boundaryTimes.find { it > currentTimeInMinutes }

                val delayMillis = if (nextBoundaryTime != null) {
                    val nextChange = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, nextBoundaryTime / 60)
                        set(Calendar.MINUTE, nextBoundaryTime % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    nextChange.timeInMillis - System.currentTimeMillis()
                } else {
                    // No more boundaries today. The next one is the first one of tomorrow.
                    val firstBoundaryTomorrow = boundaryTimes.firstOrNull() ?: 0
                    val nextChange = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, firstBoundaryTomorrow / 60)
                        set(Calendar.MINUTE, firstBoundaryTomorrow % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    nextChange.timeInMillis - System.currentTimeMillis()
                }

                if (delayMillis > 0) {
                    delay(delayMillis)
                } else {
                    // Fallback delay to prevent tight loop in case of miscalculation
                    delay(60000) // 1 minute
                }
            }
        }
    }
}
