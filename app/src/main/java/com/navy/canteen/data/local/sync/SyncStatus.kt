package com.navy.canteen.data.local.sync

enum class SyncStatus(val intValue: Int) {
    NOT_STARTED(0),
    IN_PROCESS(1),
    COMPLETED(2),
    FAILED(3);

    companion object {
        fun fromInt(value: Int) = values().first { it.intValue == value }
    }
}
