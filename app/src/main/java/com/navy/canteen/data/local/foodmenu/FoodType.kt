package com.navy.canteen.data.local.foodmenu

enum class FoodType(val displayName: String, val intValue: Int) {
    VEG("Veg", 0),
    NON_VEG("Non-Veg", 1),
    SPECIAL("Special", 2);

    companion object {
        fun fromInt(value: Int) = FoodType.values().first { it.intValue == value }
    }
}
