package com.navy.canteen.data.local.foodmenu

import com.navy.canteen.data.local.usermanagement.Role

enum class MenuSlot(val displayName: String, val intValue: Int ) {
    BREAKFAST("Breakfast",0),
    LUNCH("Lunch", 1),
    DINNER("Dinner",2);

    companion object {
        fun fromInt(value: Int) = MenuSlot.values().first { it.intValue == value }
    }
}
