package com.navy.canteen.data.local.sync

enum class QueueType(val intValue: Int) {
    USER(0),
    FOOD_MENU(1),
    //FOOD_MENU_ITEM(2),
    FOOD_MENU_SCHEDULE(2),
    DINER_FEEDBACK(3);

    companion object {
        fun fromInt(value: Int) = values().first { it.intValue == value }
    }
}
