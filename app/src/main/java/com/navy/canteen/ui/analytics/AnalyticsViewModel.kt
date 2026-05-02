package com.navy.canteen.ui.analytics

import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.dinerfeedback.AnalyticsSummary
import com.navy.canteen.data.local.dinerfeedback.ChefRating
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackRepository
import com.navy.canteen.data.local.dinerfeedback.FoodRating
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.BaseViewModel
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class AnalyticsViewModel(
    private val dinerFeedbackRepository: DinerFeedbackRepository,
    private val userRepository: UserRepository,
    userContextRepository: UserContextRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _analyticsSummary = MutableStateFlow<AnalyticsSummary?>(null)
    val analyticsSummary: StateFlow<AnalyticsSummary?> = _analyticsSummary.asStateFlow()

    private val _topRatedFood = MutableStateFlow<List<FoodRating>>(emptyList())
    val topRatedFood: StateFlow<List<FoodRating>> = _topRatedFood.asStateFlow()

    private val _lowestRatedFood = MutableStateFlow<List<FoodRating>>(emptyList())
    val lowestRatedFood: StateFlow<List<FoodRating>> = _lowestRatedFood.asStateFlow()

    private val _bestRatedChef = MutableStateFlow<ChefRating?>(null)
    val bestRatedChef: StateFlow<ChefRating?> = _bestRatedChef.asStateFlow()

    private val _chefs = MutableStateFlow<List<User>>(emptyList())
    val chefs: StateFlow<List<User>> = _chefs.asStateFlow()

    private val _fromDate = MutableStateFlow(getInitialFromDate())
    val fromDate: StateFlow<Date> = _fromDate.asStateFlow()

    private val _toDate = MutableStateFlow(Date())
    val toDate: StateFlow<Date> = _toDate.asStateFlow()

    private val _selectedChef = MutableStateFlow<User?>(null)
    val selectedChef: StateFlow<User?> = _selectedChef.asStateFlow()

    private val _selectedFoodType = MutableStateFlow<FoodType?>(null)
    val selectedFoodType: StateFlow<FoodType?> = _selectedFoodType.asStateFlow()

    private val _selectedMenuSlot = MutableStateFlow<MenuSlot?>(null)
    val selectedMenuSlot: StateFlow<MenuSlot?> = _selectedMenuSlot.asStateFlow()


    init {
        fetchAnalytics()
        viewModelScope.launch {
            _chefs.value = userRepository.getUsers().first().filter { it.role == Role.CHEF.intValue }
        }
    }

    fun onFromDateChange(date: Date) {
        _fromDate.value = date
    }

    fun onToDateChange(date: Date) {
        _toDate.value = date
    }

    fun onChefSelected(user: User?) {
        _selectedChef.value = user
    }

    fun onFoodTypeSelected(foodType: FoodType?) {
        _selectedFoodType.value = foodType
    }

    fun onMenuSlotSelected(menuSlot: MenuSlot?) {
        _selectedMenuSlot.value = menuSlot
    }

    fun fetchAnalytics() {
        viewModelScope.launch {
            val from = _fromDate.value.withoutTimeUTC()
            val to = _toDate.value.withoutTimeUTC()
            val chefId = _selectedChef.value?.id
            val foodTypeId = _selectedFoodType.value?.intValue
            val menuSlot = _selectedMenuSlot.value

            _analyticsSummary.value = null
            _analyticsSummary.value = dinerFeedbackRepository.getAnalyticsSummary(from, to, chefId, foodTypeId, menuSlot)
            _topRatedFood.value = dinerFeedbackRepository.getTopRatedFood(from, to, chefId, foodTypeId, menuSlot)
            _lowestRatedFood.value = dinerFeedbackRepository.getLowestRatedFood(from, to, chefId, foodTypeId, menuSlot)
            _bestRatedChef.value = dinerFeedbackRepository.getBestRatedChef(from, to, foodTypeId, menuSlot)
        }
    }

    companion object {
        private fun getInitialFromDate(): Date {
            val calendar = Calendar.getInstance()
            //calendar.add(Calendar.DAY_OF_YEAR, -30)
            return calendar.time
        }
    }
}