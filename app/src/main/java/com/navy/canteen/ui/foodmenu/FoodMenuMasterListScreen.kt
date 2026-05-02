package com.navy.canteen.ui.foodmenu

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.OptionButtons
import com.navy.canteen.ui.components.ValidationMessage
import com.navy.canteen.ui.navigation.Screen
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodMenuMasterListScreen(
    navController: NavController,
    viewModelFactory: ViewModelFactory
) {
    val viewModel: FoodMenuMasterViewModel = viewModel(factory = viewModelFactory)
    val foodMenus by viewModel.foodMenus.collectAsState(initial = emptyList())
    val searchQuery by viewModel.searchQuery.collectAsState()
    val foodTypeFilter by viewModel.foodTypeFilter.collectAsState()
    val userContext by viewModel.userContext.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    var foodMenuToDelete by remember { mutableStateOf<FoodMenu?>(null) }
    var showSearchPanel by remember { mutableStateOf(true) }
    var validationMessage by remember { mutableStateOf("") }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        viewModel.deleteResultMessage.collect { message ->
            validationMessage = message
        }
    }

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "Food Menu Management",
                userContext = userContext,
                onLogout = { viewModel.logout(navController) },
                onToggleSearch = { showSearchPanel = !showSearchPanel },
                pendingSyncCount = pendingSyncCount
            )
        },
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            ) {
                FloatingActionButton(
                    onClick = { navController.navigate(Screen.AddEditFoodMenuMaster.createRoute(foodMenu = null)) },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add new Food menu", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(it)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                AnimatedVisibility(visible = showSearchPanel) {
                    FoodMenuSearchAndFilter(
                        searchQuery = searchQuery,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        foodTypeFilter = foodTypeFilter,
                        onFoodTypeFilterChange = viewModel::onFoodTypeFilterChange
                    )
                }

                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(foodMenus) { foodMenu ->
                        FoodMenuMasterListItem(
                            foodMenu = foodMenu,
                            onEdit = { navController.navigate(Screen.AddEditFoodMenuMaster.createRoute(it)) },
                            onDelete = { foodMenuToDelete = it }
                        )
                    }
                }
            }
            ValidationMessage(message = validationMessage, onDismiss = { validationMessage = "" })
        }
    }

    foodMenuToDelete?.let {
        AlertDialog(
            onDismissRequest = { foodMenuToDelete = null },
            title = { Text("Delete Food Menu") },
            text = { Text("Are you sure you want to delete ${it.menuName}?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteFoodMenu(it)
                    foodMenuToDelete = null
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { foodMenuToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun FoodMenuSearchAndFilter(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    foodTypeFilter: FoodType?,
    onFoodTypeFilterChange: (FoodType?) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        val useColumn = maxWidth < 600.dp
        val foodTypes = listOf(null) + FoodType.values().toList()

        if (useColumn) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50)
                )
                OptionButtons(
                    label = "Food Type",
                    options = foodTypes,
                    selectedOption = foodTypeFilter,
                    onOptionSelected = onFoodTypeFilterChange,
                    optionToString = { it?.displayName ?: "All" },
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50)
                )
                OptionButtons(
                    label = "Food Type",
                    options = foodTypes,
                    selectedOption = foodTypeFilter,
                    onOptionSelected = onFoodTypeFilterChange,
                    optionToString = { it?.displayName ?: "All" },
                )
            }
        }
    }
}

@Composable
fun FoodMenuMasterListItem(foodMenu: FoodMenu, onEdit: (FoodMenu) -> Unit, onDelete: (FoodMenu) -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageSize = 100.dp
            val imageShape = RoundedCornerShape(8.dp)

            if (foodMenu.photoUri != null) {
                AsyncImage(
                    model = Uri.parse(foodMenu.photoUri),
                    contentDescription = "Food menu image",
                    modifier = Modifier
                        .size(imageSize)
                        .clip(imageShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(imageSize)
                        .clip(imageShape)
                        .background(MaterialTheme.colorScheme.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    if (foodMenu.menuName.isNotBlank()) {
                        Text(
                            text = foodMenu.menuName.first().uppercase(),
                            color = MaterialTheme.colorScheme.onSecondary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = foodMenu.menuName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    when (FoodType.fromInt(foodMenu.foodType)) {
                        FoodType.VEG -> Box(modifier = Modifier.size(12.dp).background(Color.Green, CircleShape))
                        FoodType.NON_VEG -> Box(modifier = Modifier.size(12.dp).background(Color.Red, CircleShape))
                        FoodType.SPECIAL -> Icon(Icons.Default.Star, contentDescription = "Special", tint = Color(0xFFFFC107), modifier = Modifier.size(16.dp))
                    }
                }
                if (!foodMenu.menuDesc.isNullOrBlank()) {
                    Text(
                        text = foodMenu.menuDesc.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2
                    )
                }
                Text(
                    text = FoodType.fromInt(foodMenu.foodType).displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = { onEdit(foodMenu); showMenu = false }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = { onDelete(foodMenu); showMenu = false }
                    )
                }
            }
        }
    }
}
