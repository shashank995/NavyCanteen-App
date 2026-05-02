package com.navy.canteen.data.local

import androidx.room.TypeConverter
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.sync.MessageType
import com.navy.canteen.data.local.sync.QueueType
import com.navy.canteen.data.local.sync.SyncStatus
import com.navy.canteen.data.local.usermanagement.Role
import java.util.Date
import java.util.UUID

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    @TypeConverter
    fun toRole(value: Int?): Role? {
        return value?.let { Role.fromInt(it) }
    }

    @TypeConverter
    fun fromRole(role: Role?): Int? {
        return role?.intValue
    }

    @TypeConverter
    fun toMenuSlot(value: Int?): MenuSlot? {
        return value?.let { MenuSlot.fromInt(it) }
    }

    @TypeConverter
    fun fromMenuSlot(menuSlot: MenuSlot?): Int? {
        return menuSlot?.intValue
    }

    @TypeConverter
    fun toFoodType(value: Int?): FoodType? {
        return value?.let { FoodType.fromInt(it) }
    }

    @TypeConverter
    fun fromFoodType(foodType: FoodType?): Int? {
        return foodType?.intValue
    }

    @TypeConverter
    fun fromSyncStatus(status: SyncStatus?): Int? {
        return status?.intValue
    }

    @TypeConverter
    fun toSyncStatus(value: Int?): SyncStatus? {
        return value?.let { SyncStatus.fromInt(it) }
    }

    @TypeConverter
    fun fromMessageType(type: MessageType?): Int? {
        return type?.intValue
    }

    @TypeConverter
    fun toMessageType(value: Int?): MessageType? {
        return value?.let { MessageType.fromInt(it) }
    }

    @TypeConverter
    fun fromQueueType(type: QueueType?): Int? {
        return type?.intValue
    }

    @TypeConverter
    fun toQueueType(value: Int?): QueueType? {
        return value?.let { QueueType.fromInt(it) }
    }

    @TypeConverter
    fun fromUUID(uuid: UUID?): String? {
        return uuid?.toString()
    }

    @TypeConverter
    fun toUUID(uuid: String?): UUID? {
        return uuid?.let { UUID.fromString(it) }
    }
}
