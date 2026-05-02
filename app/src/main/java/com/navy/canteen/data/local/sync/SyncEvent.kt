package com.navy.canteen.data.local.sync

import com.navy.canteen.data.local.dinerfeedback.DinerFeedback
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.usermanagement.User

sealed class SyncEvent {
    data class UserUpserted(val user: User) : SyncEvent()
    data class FoodMenuUpserted(val foodMenu: FoodMenu) : SyncEvent()
    data class DinerFeedbackUpserted(val dinerFeedback: DinerFeedback) : SyncEvent()
    data class FoodMenuScheduleUpserted(val foodMenuSchedule: FoodMenuSchedule) : SyncEvent()
}
