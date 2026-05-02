package com.navy.canteen.ui.review

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.navy.canteen.bluetoothsync.BluetoothSyncViewModel
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.StarRating

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinerReviewScreen(navController: NavController, viewModelFactory: ViewModelFactory) {
    val viewModel: DinerReviewViewModel = viewModel(factory = viewModelFactory)
    val bluetoothSyncViewModel: BluetoothSyncViewModel = viewModel(factory = viewModelFactory)
    val foodMenuListItem by viewModel.foodMenuListItem.collectAsState()
    val userContext by viewModel.userContext.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val connectionState by bluetoothSyncViewModel.connectionState.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var feedbackMap by remember { mutableStateOf(mapOf<Int, Pair<Int, String?>>()) }
    var showCommentDialog by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "Dinner Review",
                userContext = userContext,
                showBackButton = false,
                onSync = { bluetoothSyncViewModel.syncData() },
                syncEnabled = connectionState.startsWith("Connected"),
                onLogout = { viewModel.logout(navController) },
                pendingSyncCount = pendingSyncCount
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (foodMenuListItem.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No food menu available for the slot.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
            ) {
                item {
                    Text(
                        text = "Please rate your food",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
                items(foodMenuListItem) { item ->
                    val comment = feedbackMap[item.foodMenuId]?.second
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (item.photoUri != null) {
                                    AsyncImage(
                                        model = Uri.parse(item.photoUri),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            item.menuName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        FoodTypeIndicator(foodType = FoodType.fromInt(item.foodType))
                                    }
                                    if (!item.chefName.isNullOrBlank()) {
                                        Text(
                                            "Chef: ${item.chefName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                
                                IconButton(
                                    onClick = { showCommentDialog = item.foodMenuId },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Comment,
                                        contentDescription = "Add Comment",
                                        tint = if (comment.isNullOrBlank()) 
                                            MaterialTheme.colorScheme.outline 
                                        else 
                                            MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StarRating(
                                    rating = feedbackMap[item.foodMenuId]?.first ?: 0,
                                    onRatingChanged = { rating ->
                                        feedbackMap = feedbackMap + (item.foodMenuId to Pair(rating, feedbackMap[item.foodMenuId]?.second))
                                    }
                                )
                            }

                            if (!comment.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = comment,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { showDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = feedbackMap.any { it.value.first > 0 },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            "Submit Feedback",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Diner Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Please provide your details (optional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitFeedback(feedbackMap.filter { it.value.first > 0 }, name, phone)
                        feedbackMap = emptyMap()
                        showDialog = false
                    }
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCommentDialog != null) {
        var commentText by remember { mutableStateOf(feedbackMap[showCommentDialog]?.second ?: "") }
        AlertDialog(
            onDismissRequest = { showCommentDialog = null },
            title = { Text("Food Comment") },
            text = {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 500) commentText = it },
                    label = { Text("How was the food?") },
                    modifier = Modifier
                        .height(150.dp)
                        .fillMaxWidth(),
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    feedbackMap = feedbackMap + (showCommentDialog!! to Pair(feedbackMap[showCommentDialog!!]?.first ?: 0, commentText))
                    showCommentDialog = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCommentDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FoodTypeIndicator(foodType: FoodType) {
    val color = when (foodType) {
        FoodType.VEG -> Color(0xFF4CAF50)
        FoodType.NON_VEG -> Color(0xFFF44336)
        FoodType.SPECIAL -> Color(0xFFFFC107)
    }
    Box(modifier = Modifier
        .size(12.dp)
        .background(color, CircleShape))
}
