package com.navy.canteen.ui.foodmenu

import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItem
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.sync.SyncEvent
import com.navy.canteen.data.local.sync.SyncEventBus
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.BaseViewModel
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

sealed class AddEditFoodMenuScheduleUiState {
    object Initial : AddEditFoodMenuScheduleUiState()
    object Success : AddEditFoodMenuScheduleUiState()
    data class Error(val message: String) : AddEditFoodMenuScheduleUiState()
}

class AddEditFoodMenuScheduleViewModel(
    private val foodMenuRepository: FoodMenuRepository,
    private val userRepository: UserRepository,
    private val foodMenuScheduleRepository: FoodMenuScheduleRepository,
    userContextRepository: UserContextRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _foodMenus = foodMenuRepository.getAllFoodMenus()
    private val _allUsers = userRepository.getUsers()

    private val _selectedFoodType = MutableStateFlow<FoodType?>(null)
    val selectedFoodType: StateFlow<FoodType?> = _selectedFoodType.asStateFlow()

    private val _selectedDate = MutableStateFlow<Date?>(null)
    val selectedDate: StateFlow<Date?> = _selectedDate.asStateFlow()

    private val _chefSearchQuery = MutableStateFlow("")
    val chefSearchQuery: StateFlow<String> = _chefSearchQuery.asStateFlow()

    private val _schedule = MutableStateFlow<FoodMenuSchedule?>(null)
    val schedule: StateFlow<FoodMenuSchedule?> = _schedule.asStateFlow()

    private val _scheduleItems = MutableStateFlow<List<FoodMenuScheduleItem>>(emptyList())
    val scheduleItems: StateFlow<List<FoodMenuScheduleItem>> = _scheduleItems.asStateFlow()

    private val _uiState = MutableStateFlow<AddEditFoodMenuScheduleUiState>(AddEditFoodMenuScheduleUiState.Initial)
    val uiState: StateFlow<AddEditFoodMenuScheduleUiState> = _uiState.asStateFlow()

    val foodMenus: StateFlow<List<FoodMenu>> = combine(
        _foodMenus,
        _selectedFoodType,
        _selectedDate
    ) { menus, type, date ->
        val isTuesday = date?.let {
            val cal = Calendar.getInstance().apply { time = it }
            cal.get(Calendar.DAY_OF_WEEK) == Calendar.TUESDAY
        } ?: false

        menus.filter { menu ->
            val matchesType = if (type == null) true else menu.foodType == type.intValue
            val matchesTuesdayRule = if (isTuesday) menu.foodType == FoodType.VEG.intValue else true
            matchesType && matchesTuesdayRule
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val chefs: StateFlow<List<User>> = combine<List<User>, String, List<User>>(
        _allUsers,
        _chefSearchQuery
    ) { users, query ->
        val chefUsers = users.filter { it.role == Role.CHEF.intValue }
        if (query.isBlank()) {
            chefUsers
        } else {
            chefUsers.filter { it.userName?.contains(query, ignoreCase = true) == true }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun onChefQueryChange(query: String) {
        _chefSearchQuery.value = query
    }

    fun setFoodType(foodType: FoodType?) {
        _selectedFoodType.value = foodType
    }

    fun onDateSelected(date: Date?) {
        _selectedDate.value = date
    }

    fun loadSchedule(scheduleId: Int) {
        viewModelScope.launch {
            if (scheduleId != -1) {
                val loadedSchedule = foodMenuScheduleRepository.getScheduleById(scheduleId)
                _schedule.value = loadedSchedule
                _selectedDate.value = loadedSchedule?.menuDate
                _scheduleItems.value = foodMenuScheduleRepository.getItemsForSchedule(scheduleId)
                    .filter { !it.isDeleted }
            }
        }
    }

    fun saveSchedule(chefId: Int?, menuDate: Date?, menuSlot: MenuSlot, selectedFoodMenuIds: List<Int>) {
        viewModelScope.launch {
            if (chefId == null) {
                _uiState.value = AddEditFoodMenuScheduleUiState.Error("Please select a chef.")
                return@launch
            }
            if (menuDate == null) {
                _uiState.value = AddEditFoodMenuScheduleUiState.Error("Please select a menu date.")
                return@launch
            }

            // Verify Tuesday rule during save
            val cal = Calendar.getInstance().apply { time = menuDate }
            if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.TUESDAY) {
                val allMenus = _foodMenus.first()
                val hasNonVeg = selectedFoodMenuIds.any { id ->
                    allMenus.find { it.id == id }?.foodType != FoodType.VEG.intValue
                }
                if (hasNonVeg) {
                    _uiState.value = AddEditFoodMenuScheduleUiState.Error("Only Veg Food Menu items can be selected for Tuesday.")
                    return@launch
                }
            }

            val existingSchedules = foodMenuScheduleRepository.getSchedules(
                fromDate = menuDate.withoutTimeUTC(),
                toDate = menuDate.withoutTimeUTC(),
                chefId = null,
                menuSlot = menuSlot.ordinal
            )

            val currentScheduleId = _schedule.value?.id
            val isDuplicate = existingSchedules.any { it.id != currentScheduleId }

            if (isDuplicate) {
                _uiState.value = AddEditFoodMenuScheduleUiState.Error("A schedule with the same date and slot already exists.")
                return@launch
            }

            val userContext = userContextRepository.userContext.first()

            val scheduleToSave = _schedule.value?.copy(
                chefId = chefId,
                menuDate = menuDate.withoutTimeUTC(),
                menuSlot = menuSlot.ordinal,
                updatedBy = userContext.loggedInUserId,
                updatedOn = Date()
            ) ?: FoodMenuSchedule(
                chefId = chefId,
                menuDate = menuDate.withoutTimeUTC(),
                menuSlot = menuSlot.ordinal,
                createdBy = userContext.loggedInUserId,
                createdOn = Date(),
                updatedBy = userContext.loggedInUserId,
                updatedOn = Date()
            )

            val savedSchedule = foodMenuScheduleRepository.saveFoodMenuSchedule(
                scheduleToSave,
                selectedFoodMenuIds,
            )
            SyncEventBus.postEvent(SyncEvent.FoodMenuScheduleUpserted(savedSchedule))
            _uiState.update { AddEditFoodMenuScheduleUiState.Success }
        }
    }

    fun resetUiState() {
        _uiState.value = AddEditFoodMenuScheduleUiState.Initial
    }
}
