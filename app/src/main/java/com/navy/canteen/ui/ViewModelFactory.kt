package com.navy.canteen.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.navy.canteen.bluetoothsync.BluetoothSyncViewModel
import com.google.gson.Gson
import com.navy.canteen.data.local.AppDatabase
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.slot.SlotSettingsRepository
import com.navy.canteen.data.local.sync.SyncProcessor
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.analytics.AnalyticsViewModel
import com.navy.canteen.ui.datamanagement.DataManagementViewModel
import com.navy.canteen.ui.foodmenu.FoodMenuMasterViewModel
import com.navy.canteen.ui.foodmenu.FoodMenuScheduleListViewModel
import com.navy.canteen.ui.foodmenu.FoodMenuScheduleUploadViewModel
import com.navy.canteen.ui.foodmenu.AddEditFoodMenuScheduleViewModel
import com.navy.canteen.ui.review.DinerReviewViewModel
import com.navy.canteen.ui.slot.SlotSettingsViewModel
import com.navy.canteen.ui.usermanagement.UserViewModel
import com.navy.canteen.utils.TimeBasedMenuSlot
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class ViewModelFactory(
    private val application: Application,
    private val userRepository: UserRepository,
    private val foodMenuRepository: FoodMenuRepository,
    private val foodMenuScheduleRepository: FoodMenuScheduleRepository,
    private val dinerFeedbackRepository: DinerFeedbackRepository,
    private val userContextRepository: UserContextRepository,
    private val syncRepository: SyncRepository,
    private val syncProcessor: SyncProcessor,
    private val db: AppDatabase,
    private val gson: Gson,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val slotSettingsRepository = SlotSettingsRepository(db)

        // Since we can't run this in a viewmodel scope, we'll use the global scope
        // to prevent blocking the main thread.
        @OptIn(DelicateCoroutinesApi::class)
        GlobalScope.launch {
            slotSettingsRepository.insertDefaultSlotSettingsIfEmpty()
        }

        return when {
            modelClass.isAssignableFrom(UserViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                UserViewModel(userRepository, foodMenuScheduleRepository, userContextRepository, syncRepository) as T
            }
            modelClass.isAssignableFrom(FoodMenuScheduleUploadViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                FoodMenuScheduleUploadViewModel(foodMenuScheduleRepository, userRepository, foodMenuRepository, userContextRepository, syncRepository) as T
            }
            modelClass.isAssignableFrom(DinerReviewViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                DinerReviewViewModel(foodMenuScheduleRepository, dinerFeedbackRepository, userContextRepository, TimeBasedMenuSlot(slotSettingsRepository), syncRepository) as T
            }
            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                AnalyticsViewModel(dinerFeedbackRepository, userRepository, userContextRepository, syncRepository) as T
            }
            modelClass.isAssignableFrom(BluetoothSyncViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                BluetoothSyncViewModel(application, syncRepository, syncProcessor, gson) as T
            }
            modelClass.isAssignableFrom(DataManagementViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                DataManagementViewModel(db, userContextRepository, gson, syncRepository) as T
            }
            modelClass.isAssignableFrom(FoodMenuMasterViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                FoodMenuMasterViewModel(foodMenuRepository, foodMenuScheduleRepository, userContextRepository, syncRepository) as T
            }
            modelClass.isAssignableFrom(FoodMenuScheduleListViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                FoodMenuScheduleListViewModel(foodMenuScheduleRepository, userContextRepository, userRepository, dinerFeedbackRepository, syncRepository) as T
            }
            modelClass.isAssignableFrom(AddEditFoodMenuScheduleViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                AddEditFoodMenuScheduleViewModel(foodMenuRepository, userRepository, foodMenuScheduleRepository, userContextRepository, syncRepository) as T
            }
            modelClass.isAssignableFrom(SlotSettingsViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                SlotSettingsViewModel(slotSettingsRepository, userContextRepository, syncRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
