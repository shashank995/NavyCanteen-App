package com.navy.canteen.data.local.dinerfeedback

import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.sync.SyncEvent
import com.navy.canteen.data.local.sync.SyncEventBus
import java.util.Date

class DinerFeedbackRepository(private val dinerFeedbackDao: DinerFeedbackDao) {

    suspend fun addDinerFeedback(feedback: DinerFeedback) {
        dinerFeedbackDao.insert(feedback)
    }

    suspend fun hasFeedback(scheduleId: Int): Boolean {
        return dinerFeedbackDao.getFeedbackForFoodMenuSchedule(scheduleId) != null
    }

    suspend fun getAnalyticsSummary(fromDate: Date, toDate: Date, chefId: Int?, foodTypeId: Int?, menuSlot: MenuSlot?): AnalyticsSummary {
        return dinerFeedbackDao.getAnalyticsSummary(fromDate, toDate, chefId, foodTypeId, menuSlot?.ordinal)
    }

    suspend fun getTopRatedFood(fromDate: Date, toDate: Date, chefId: Int?, foodTypeId: Int?, menuSlot: MenuSlot?): List<FoodRating> {
        return dinerFeedbackDao.getTopRatedFood(fromDate, toDate, chefId, foodTypeId, menuSlot?.ordinal)
    }

    suspend fun getLowestRatedFood(fromDate: Date, toDate: Date, chefId: Int?, foodTypeId: Int?, menuSlot: MenuSlot?): List<FoodRating> {
        return dinerFeedbackDao.getLowestRatedFood(fromDate, toDate, chefId, foodTypeId, menuSlot?.ordinal)
    }

    suspend fun getBestRatedChef(fromDate: Date, toDate: Date, foodTypeId: Int?, menuSlot: MenuSlot?): ChefRating? {
        return dinerFeedbackDao.getBestRatedChef(fromDate, toDate, foodTypeId, menuSlot?.ordinal)
    }
}
