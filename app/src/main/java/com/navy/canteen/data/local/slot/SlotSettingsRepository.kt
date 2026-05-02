package com.navy.canteen.data.local.slot

import com.navy.canteen.data.local.AppDatabase
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.utils.DefaultSlots
import kotlinx.coroutines.flow.Flow

class SlotSettingsRepository(private val db: AppDatabase) {
    private val slotSettingsDao = db.slotSettingsDao()

    fun getSlotSettings(): Flow<List<SlotSettings>> {
        return slotSettingsDao.getSlotSettings()
    }

    suspend fun insertDefaultSlotSettingsIfEmpty() {
        if (slotSettingsDao.getSlotSettingsCount() == 0) {
            insertOrUpdateSlotSettings(
                listOf(
                    SlotSettings(
                        MenuSlot.BREAKFAST.intValue,
                        DefaultSlots.DefaultBreakfastStartHour,
                        DefaultSlots.DefaultBreakfastStartMin,
                        DefaultSlots.DefaultBreakfastEndHour,
                        DefaultSlots.DefaultBreakfastEndMin
                    ),
                    SlotSettings(
                        MenuSlot.LUNCH.intValue,
                        DefaultSlots.DefaultLunchStartHour,
                        DefaultSlots.DefaultLunchStartMin,
                        DefaultSlots.DefaultLunchEndHour,
                        DefaultSlots.DefaultLunchEndMin
                    ),
                    SlotSettings(
                        MenuSlot.DINNER.intValue,
                        DefaultSlots.DefaultDinnerStartHour,
                        DefaultSlots.DefaultDinnerStartMin,
                        DefaultSlots.DefaultDinnerEndHour,
                        DefaultSlots.DefaultDinnerEndMin
                    )
                )
            )
        }
    }

    suspend fun insertOrUpdateSlotSettings(slotSettings: List<SlotSettings>) {
        slotSettingsDao.insertOrUpdateSlotSettings(slotSettings)
    }
}
