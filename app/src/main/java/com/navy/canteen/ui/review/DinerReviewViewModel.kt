package com.navy.canteen.ui.review

import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.dinerfeedback.DinerFeedback
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.foodmenu.ScheduledFoodMenuItemDetails
import com.navy.canteen.data.local.sync.SyncEvent
import com.navy.canteen.data.local.sync.SyncEventBus
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.ui.BaseViewModel
import com.navy.canteen.utils.TimeBasedMenuSlot
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class DinerReviewViewModel(
    private val foodMenuScheduleRepository: FoodMenuScheduleRepository,
    private val dinerFeedbackRepository: DinerFeedbackRepository,
    userContextRepository: UserContextRepository,
    timeBasedMenuSlot: TimeBasedMenuSlot,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _foodMenuListItem = MutableStateFlow<List<ScheduledFoodMenuItemDetails>>(emptyList())
    val foodMenuListItem: StateFlow<List<ScheduledFoodMenuItemDetails>> = _foodMenuListItem.asStateFlow()
    private var currentMenuSlot: MenuSlot? = null

    init {
        viewModelScope.launch {
            timeBasedMenuSlot.getCurrentMenuSlotFlow().collectLatest { menuSlot ->
                currentMenuSlot = menuSlot
                if (menuSlot != null) {
                    fetchDinerMenuForToday(menuSlot)
                } else {
                    _foodMenuListItem.value = emptyList()
                }
            }
        }
    }

    private fun fetchDinerMenuForToday(menuSlot: MenuSlot) {
        viewModelScope.launch {
            _foodMenuListItem.value = foodMenuScheduleRepository.getScheduledFoodMenuDetailsForDateAndSlot(Date().withoutTimeUTC(), menuSlot.ordinal)
        }
    }

    fun submitFeedback(feedbackMap: Map<Int, Pair<Int, String?>>, dinerName: String, dinerPhone: String) {
        viewModelScope.launch {
            val userContext = userContext.first()
            val menuSlot = currentMenuSlot
            if (menuSlot != null) {
                feedbackMap.forEach { (foodMenuId, feedbackData) ->
                    val rating = feedbackData.first
                    val comments = feedbackData.second
                    val foodMenuItem = _foodMenuListItem.value.find { it.foodMenuId == foodMenuId }
                    foodMenuItem?.let {
                        val feedback = DinerFeedback(
                            rowGuid = UUID.randomUUID().toString(),
                            date = Date().withoutTimeUTC(),
                            foodMenuId = it.foodMenuId,
                            scheduleId = it.scheduleId,
                            menuSlot = menuSlot.ordinal,
                            chefId = it.chefId,
                            rating = rating,
                            comments = comments,
                            dinerName = dinerName,
                            dinerPhone = dinerPhone,
                            createdBy = userContext.loggedInUserId,
                            createdOn = Date()
                        )
                        dinerFeedbackRepository.addDinerFeedback(feedback)
                        SyncEventBus.postEvent(SyncEvent.DinerFeedbackUpserted(feedback))
                    }
                }
            }
        }
    }
}
