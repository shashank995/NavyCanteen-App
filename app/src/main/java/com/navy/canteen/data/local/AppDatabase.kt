package com.navy.canteen.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.navy.canteen.data.local.dinerfeedback.DinerFeedback
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackDao
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuDao
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleDao
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItem
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItemDao
import com.navy.canteen.data.local.slot.SlotSettings
import com.navy.canteen.data.local.slot.SlotSettingsDao
import com.navy.canteen.data.local.sync.SyncQueue
import com.navy.canteen.data.local.sync.SyncQueueDao
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserDao

@Database(entities = [User::class, FoodMenu::class, DinerFeedback::class, SyncQueue::class, FoodMenuSchedule::class, FoodMenuScheduleItem::class, SlotSettings::class], version = 3, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun foodMenuDao(): FoodMenuDao
    abstract fun dinerFeedbackDao(): DinerFeedbackDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun foodMenuScheduleDao(): FoodMenuScheduleDao
    abstract fun foodMenuScheduleItemDao(): FoodMenuScheduleItemDao
    abstract fun slotSettingsDao(): SlotSettingsDao
}