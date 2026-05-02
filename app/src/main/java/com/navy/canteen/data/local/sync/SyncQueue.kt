package com.navy.canteen.data.local.sync

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.navy.canteen.data.local.DateConverter
import java.util.Date
import java.util.UUID

@Entity(tableName = "sync_queue")
@TypeConverters(DateConverter::class)
data class SyncQueue(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rowGuid: UUID,
    val businessKey: String, // from payload to make it easier to query
    val queueType: QueueType,
    val queueData: String? = null, // JSON of SyncPayload
    val syncStatus: SyncStatus = SyncStatus.NOT_STARTED,
    val messageType: MessageType = MessageType.REQUEST,
    val retryCount: Int = 0,
    val sentTimeUtc: Date? = null,
    val ackedUtc: Date? = null,
    val createdOn: Date = Date(),
)

data class SyncSummary(
    val queueType: QueueType,
    val pendingCount: Int,
    val completedCount: Int,
    val failedCount: Int
)

data class ReceivedSummary(
    val queueType: QueueType,
    val count: Int
)
