package com.navy.canteen.ui.foodmenu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackRepository
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.sync.SyncEvent
import com.navy.canteen.data.local.sync.SyncEventBus
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class FoodMenuScheduleListViewModel(
    private val repository: FoodMenuScheduleRepository,
    userContextRepository: UserContextRepository,
    private val userRepository: UserRepository,
    private val dinerFeedbackRepository: DinerFeedbackRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val allChefs = User(
        id = -1,
        rowGuid = "",
        loginId = "",
        password = "",
        userName = "All Chefs",
        userEmail = null,
        mobileNumber = null,
        createdBy = null,
        createdOn = null,
        updatedBy = null,
        role = -1
    )

    private val _scheduleList = MutableStateFlow<List<FoodMenuSchedule>>(emptyList())
    val scheduleList: StateFlow<List<FoodMenuSchedule>> = _scheduleList.asStateFlow()

    private val _foodMenuList = MutableStateFlow<Map<Int, List<FoodMenu>>>(emptyMap())
    val foodMenuList: StateFlow<Map<Int, List<FoodMenu>>> = _foodMenuList.asStateFlow()

    private val _chefs = MutableStateFlow<List<User>>(emptyList())
    val allChefsList: StateFlow<List<User>> = _chefs.asStateFlow()
    private val _chefSearchQuery = MutableStateFlow("")
    val chefSearchQuery: StateFlow<String> = _chefSearchQuery.asStateFlow()

    private val _deleteResultMessage = MutableSharedFlow<String>()
    val deleteResultMessage = _deleteResultMessage.asSharedFlow()

    val chefs: StateFlow<List<User>> = combine(
        _chefs,
        _chefSearchQuery
    ) { chefs, query ->
        val filtered = if (query.isBlank() || query.equals(allChefs.userName, ignoreCase = true)) {
            chefs
        } else {
            chefs.filter { it.userName?.contains(query, ignoreCase = true) ?: false }
        }
        listOf(allChefs) + filtered
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Lazily, listOf(allChefs))

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    var fromDate by mutableStateOf(getStartOfDayUtc(Date()))
    var toDate by mutableStateOf(getEndOfDayUtc(Date()))
    var selectedChef by mutableStateOf<User?>(null)
    var selectedMenuSlot by mutableStateOf<MenuSlot?>(null)

    init {
        loadChefs()
        onChefSelected(allChefs)
    }

    fun getFoodMenuItemsForSchedule(scheduleId: Int) {
        viewModelScope.launch {
            val items = repository.getFoodMenuItemsForSchedule(scheduleId)
            _foodMenuList.value += (scheduleId to items)
        }
    }

    private fun loadChefs() {
        userRepository.getUsers().onEach { users ->
            _chefs.value = users.filter { it.role == Role.CHEF.intValue && !it.isDeleted }
        }.launchIn(viewModelScope)
    }

    fun onChefQueryChange(query: String) {
        _chefSearchQuery.value = query
        if (query.isBlank()) {
            selectedChef = null
        }
    }

    fun onChefSelected(chef: User?) {
        if (selectedChef == chef) {
            selectedChef = null
            _chefSearchQuery.value = ""
            return
        }

        if (chef?.id == allChefs.id) {
            selectedChef = null
            _chefSearchQuery.value = allChefs.userName ?: ""
        } else {
            selectedChef = chef
            _chefSearchQuery.value = chef?.userName ?: ""
        }
    }

    private fun getStartOfDayUtc(date: Date): Date {
        val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCalendar.time = date
        utcCalendar.set(Calendar.HOUR_OF_DAY, 0)
        utcCalendar.set(Calendar.MINUTE, 0)
        utcCalendar.set(Calendar.SECOND, 0)
        utcCalendar.set(Calendar.MILLISECOND, 0)
        return utcCalendar.time
    }

    private fun getEndOfDayUtc(date: Date): Date {
        val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCalendar.time = date
        utcCalendar.set(Calendar.HOUR_OF_DAY, 0)
        utcCalendar.set(Calendar.MINUTE, 0)
        utcCalendar.set(Calendar.SECOND, 0)
        utcCalendar.set(Calendar.MILLISECOND, 0)
        return utcCalendar.time
    }

    fun deleteSchedule(schedule: FoodMenuSchedule) {
        viewModelScope.launch {
            if (dinerFeedbackRepository.hasFeedback(schedule.id)) {
                _deleteResultMessage.emit("This schedule has diner feedback and cannot be deleted.")
            } else {
                repository.deleteSchedule(schedule)
                SyncEventBus.postEvent(SyncEvent.FoodMenuScheduleUpserted(schedule.copy(isDeleted = true)))
                _deleteResultMessage.emit("Schedule deleted successfully.")
                searchSchedules()
            }
        }
    }

    fun searchSchedules() {
        viewModelScope.launch {
            _isLoading.value = true
            withContext(Dispatchers.IO) {
                /*val startDate = getStartOfDayUtc(fromDate)
                val endDate = getEndOfDayUtc(toDate)*/

                _scheduleList.value = repository.getSchedules(
                    fromDate = fromDate,
                    toDate = toDate,
                    chefId = selectedChef?.id,
                    menuSlot = selectedMenuSlot?.ordinal
                ).sortedByDescending { it.menuDate }
            }
            _isLoading.value = false
        }
    }
}
