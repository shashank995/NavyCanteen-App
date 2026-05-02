package com.navy.canteen.ui.foodmenu

import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.sync.SyncEvent
import com.navy.canteen.data.local.sync.SyncEventBus
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.ui.BaseViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class FoodMenuMasterViewModel(
    private val repository: FoodMenuRepository,
    private val foodMenuScheduleRepository: FoodMenuScheduleRepository,
    userContextRepository: UserContextRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _foodTypeFilter = MutableStateFlow<FoodType?>(null)
    val foodTypeFilter = _foodTypeFilter.asStateFlow()

    private val _foodMenus = MutableStateFlow<List<FoodMenu>>(emptyList())
    val foodMenus = combine(
        _searchQuery, _foodTypeFilter, _foodMenus
    ) { query, foodType, menus ->
        val filteredMenus = if (foodType == null) {
            menus
        } else {
            menus.filter { it.foodType == foodType.ordinal }
        }

        if (query.isBlank()) {
            filteredMenus.sortedBy { it.menuName }
        } else {
            filteredMenus.filter { it.menuName.contains(query, ignoreCase = true) }
                .sortedBy { it.menuName }
        }
    }

    private val _deleteResultMessage = MutableSharedFlow<String>()
    val deleteResultMessage = _deleteResultMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.getAllFoodMenus().collect {
                _foodMenus.value = it
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFoodTypeFilterChange(foodType: FoodType?) {
        _foodTypeFilter.value = foodType
    }

    fun addFoodMenu(foodMenu: FoodMenu, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            val existingMenu = repository.getFoodMenuByName(foodMenu.menuName)
            if (existingMenu == null || existingMenu.id == foodMenu.id) {
                val newId = repository.insertFoodMenu(foodMenu)
                if (newId != -1L) {
                    SyncEventBus.postEvent(SyncEvent.FoodMenuUpserted(foodMenu.copy(id = newId.toInt())))
                }
                callback(true)
            } else {
                callback(false)
            }
        }
    }

    fun updateFoodMenu(foodMenu: FoodMenu, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            val existingMenu = repository.getFoodMenuByName(foodMenu.menuName)
            if (existingMenu == null || existingMenu.id == foodMenu.id) {
                repository.updateFoodMenu(foodMenu)
                SyncEventBus.postEvent(SyncEvent.FoodMenuUpserted(foodMenu))
                callback(true)
            } else {
                callback(false)
            }
        }
    }

    fun deleteFoodMenu(foodMenu: FoodMenu) {
        viewModelScope.launch {
            if (foodMenuScheduleRepository.isFoodMenuInUse(foodMenu.id)) {
                _deleteResultMessage.emit("This food menu is in use and cannot be deleted.")
            } else {
                val deletedFoodMenu = foodMenu.copy(isDeleted = true)
                repository.updateFoodMenu(deletedFoodMenu)
                SyncEventBus.postEvent(SyncEvent.FoodMenuUpserted(deletedFoodMenu))
                _deleteResultMessage.emit("Food menu deleted successfully.")
            }
        }
    }
}
