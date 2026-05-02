package com.navy.canteen.data.local.dinerfeedback

import com.navy.canteen.data.local.foodmenu.FoodType

data class AnalyticsSummary(
    val totalReviews: Int,
    val averageRating: Double
)

data class FoodRating(
    val foodName: String,
    val rating: Double,
    val foodType: FoodType
)

data class ChefRating(
    val chefName: String,
    val rating: Double
)
