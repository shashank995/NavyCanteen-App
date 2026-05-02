package com.navy.canteen.data.local.sync

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import java.util.Date

@Dao
interface SyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(syncQueue: SyncQueue)

    @Update
    suspend fun update(syncQueue: SyncQueue)

    @Query("SELECT * FROM sync_queue WHERE businessKey = :businessKey")
    suspend fun getByBusinessKey(businessKey: String): SyncQueue?

    @Query("SELECT * FROM sync_queue WHERE rowGuid = :rowGuid")
    suspend fun getByGuid(rowGuid: UUID): SyncQueue?

    // MessageType.REQUEST = 0
    @Query("SELECT * FROM sync_queue WHERE messageType = 0 ORDER BY createdOn ASC, retryCount ASC")
    fun getAllRequestsFlow(): Flow<List<SyncQueue>>

    @Query("""
        SELECT 
            queueType,
            SUM(CASE WHEN syncStatus IN (0, 1) THEN 1 ELSE 0 END) as pendingCount,
            SUM(CASE WHEN syncStatus = 2 THEN 1 ELSE 0 END) as completedCount,
            SUM(CASE WHEN syncStatus = 3 THEN 1 ELSE 0 END) as failedCount
        FROM sync_queue 
        WHERE messageType = 0
        GROUP BY queueType
    """)
    fun getSyncSummaryFlow(): Flow<List<SyncSummary>>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE messageType = 0 AND syncStatus IN (0, 1)")
    fun getTotalPendingRequestsFlow(): Flow<Int>

    @Query("""
        SELECT 
            queueType,
            COUNT(*) as count
        FROM sync_queue 
        WHERE messageType = 1 AND syncStatus = 2
        GROUP BY queueType
    """)
    fun getReceivedSummaryFlow(): Flow<List<ReceivedSummary>>

    // MessageType.RESPONSE = 1, SyncStatus.COMPLETED = 2
    @Query("SELECT * FROM sync_queue WHERE messageType = 1 AND syncStatus = 2 ORDER BY createdOn DESC")
    fun getAllReceivedResponsesFlow(): Flow<List<SyncQueue>>

    // MessageType.RESPONSE = 1, SyncStatus.COMPLETED = 2
    @Query("SELECT * FROM sync_queue WHERE messageType = 1 AND syncStatus != 2 ORDER BY createdOn ASC LIMIT 1")
    suspend fun getNextPendingResponse(): SyncQueue?

    // MessageType.REQUEST = 0, SyncStatus.COMPLETED = 2
    @Query("SELECT * FROM sync_queue WHERE syncStatus != 2 AND messageType = 0 ORDER BY createdOn ASC, retryCount ASC LIMIT 1")
    suspend fun getNextPendingRequest(): SyncQueue?

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun delete(id: Int)

    // SyncStatus.COMPLETED = 2
    @Query("DELETE FROM sync_queue WHERE syncStatus = 2")
    suspend fun clearAllCompletedSyncs()
}
