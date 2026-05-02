package com.navy.canteen.ui.slot

import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.slot.SlotSettings
import com.navy.canteen.data.local.slot.SlotSettingsRepository
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.ui.BaseViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SlotSettingsViewModel(
    private val slotSettingsRepository: SlotSettingsRepository,
    userContextRepository: UserContextRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    val slotSettings = slotSettingsRepository.getSlotSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveSlotSettings(slotSettings: List<SlotSettings>) {
        viewModelScope.launch {
            slotSettingsRepository.insertOrUpdateSlotSettings(slotSettings)
        }
    }
}
