package com.navy.canteen.data.local.usermanagement

enum class Role(val displayName: String, val intValue: Int) {
    SYSTEM_ADMINISTRATOR("System Admin", 0),
    KITCHEN_ADMINISTRATOR("Kitchen Admin", 1),
    CHEF("Chef", 2),
    DINER("Diner", 3);

    companion object {
        fun fromInt(value: Int) = values().first { it.intValue == value }
    }
}
