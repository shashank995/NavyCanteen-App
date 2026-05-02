package com.navy.canteen.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Reviews
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppModule(val displayName: String, val icon: ImageVector) {
    KITCHEN("Kitchen", Icons.Default.Kitchen),
    REVIEW_ADMIN("Review Admin", Icons.Default.Reviews)
}
