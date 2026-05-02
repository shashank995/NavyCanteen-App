package com.navy.canteen.data.local.sync

enum class MessageType(val intValue: Int) {
    REQUEST(0),
    RESPONSE(1);

    companion object {
        fun fromInt(value: Int) = values().first { it.intValue == value }
    }
}
