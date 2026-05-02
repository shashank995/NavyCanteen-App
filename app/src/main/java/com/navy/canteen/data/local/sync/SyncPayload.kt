package com.navy.canteen.data.local.sync

data class SyncPayload<T>(
    val businessKey: String,
    val businessData: T,
    val lastUpdatedUtc: Long? = null
)
