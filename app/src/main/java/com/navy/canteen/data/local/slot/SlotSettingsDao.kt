package com.navy.canteen.data.local.slot

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.navy.canteen.data.local.slot.SlotSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface SlotSettingsDao {

    @Query("SELECT * FROM slotsettings")
    fun getSlotSettings(): Flow<List<SlotSettings>>

    @Query("SELECT COUNT(*) FROM slotsettings")
    fun getSlotSettingsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSlotSettings(slotSettings: List<SlotSettings>)

}
