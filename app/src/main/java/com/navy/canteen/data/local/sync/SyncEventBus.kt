package com.navy.canteen.data.local.sync

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object SyncEventBus {
    private val _events = MutableSharedFlow<SyncEvent>()
    val events = _events.asSharedFlow()

    suspend fun postEvent(event: SyncEvent) {
        _events.emit(event)
    }
}
