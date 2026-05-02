package com.navy.canteen.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.StarHalf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RatingBar(
    rating: Double,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    starSize: Dp = 24.dp
) {
    Row(modifier = modifier) {
        val fullStars = rating.toInt()
        val halfStar = if (rating - fullStars >= 0.5) 1 else 0
        val emptyStars = 5 - fullStars - halfStar

        repeat(fullStars) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(starSize)
            )
        }

        if (halfStar == 1) {
            Icon(
                Icons.Filled.StarHalf,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(starSize)
            )
        }

        repeat(emptyStars) {
            Icon(
                Icons.Filled.StarBorder,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(starSize)
            )
        }
    }
}
