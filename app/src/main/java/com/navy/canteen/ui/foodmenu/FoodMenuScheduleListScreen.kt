package com.navy.canteen.ui.foodmenu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.navy.canteen.bluetoothsync.BluetoothSyncViewModel
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.usercontext.UserContext
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.SearchableDropdown
import com.navy.canteen.ui.components.ValidationMessage
import com.navy.canteen.ui.navigation.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodMenuScheduleListScreen(
    navController: NavController,
    viewModelFactory: ViewModelFactory
) {
    val viewModel: FoodMenuScheduleListViewModel = viewModel(factory = viewModelFactory)
    val bluetoothSyncViewModel: BluetoothSyncViewModel = viewModel(factory = viewModelFactory)
    val scheduleList by viewModel.scheduleList.collectAsState()
    val userContext by viewModel.userContext.collectAsState(initial = UserContext())
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val chefs by viewModel.chefs.collectAsState(initial = emptyList())
    val allChefsList by viewModel.allChefsList.collectAsState()
    val foodMenuList by viewModel.foodMenuList.collectAsState()
    val chefSearchQuery by viewModel.chefSearchQuery.collectAsState()

    var showSearchPanel by remember { mutableStateOf(true) }
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var scheduleToDelete by remember { mutableStateOf<FoodMenuSchedule?>(null) }

    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var validationMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.searchSchedules()
    }

    LaunchedEffect(key1 = viewModel.deleteResultMessage) {
        scope.launch {
            viewModel.deleteResultMessage.collectLatest { message ->
                validationMessage = message
            }
        }
    }

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "Food Menu Schedule",
                userContext = userContext,
                onLogout = { /* viewModel.logout(navController) */ },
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
                    onClick = { navController.navigate(Screen.AddEditFoodMenuSchedule.createRoute(-1)) },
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
                    Icon(Icons.Default.Add, contentDescription = "Add Schedule", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedVisibility(visible = showSearchPanel) {
                SearchAndFilterSection(
                    fromDate = viewModel.fromDate,
                    toDate = viewModel.toDate,
                    onFromDateClick = { showFromDatePicker = true },
                    onToDateClick = { showToDatePicker = true },
                    chefs = chefs,
                    selectedChef = viewModel.selectedChef,
                    onChefSelected = viewModel::onChefSelected,
                    chefSearchQuery = chefSearchQuery,
                    onChefQueryChange = viewModel::onChefQueryChange,
                    menuSlots = listOf(null) + MenuSlot.values().toList(),
                    selectedMenuSlot = viewModel.selectedMenuSlot,
                    onMenuSlotSelected = { viewModel.selectedMenuSlot = it },
                    onSearchClicked = { viewModel.searchSchedules() }
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(scheduleList) { schedule ->
                    ScheduleListItem(
                        schedule = schedule,
                        chefs = allChefsList,
                        foodItems = foodMenuList[schedule.id] ?: emptyList(),
                        onFetchFoodItems = { viewModel.getFoodMenuItemsForSchedule(schedule.id) },
                        onEdit = { navController.navigate(Screen.AddEditFoodMenuSchedule.createRoute(schedule.id)) },
                        onDelete = {
                            scheduleToDelete = schedule
                            showDeleteConfirmation = true
                        }
                    )
                }
            }
            ValidationMessage(message = validationMessage, onDismiss = { validationMessage = "" })
        }
    }

    if (showFromDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = viewModel.fromDate.time)
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { viewModel.fromDate = Date(it) }
                        showFromDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showFromDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showToDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = viewModel.toDate.time)
        DatePickerDialog(
            onDismissRequest = { showToDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { viewModel.toDate = Date(it) }
                        showToDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showToDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Schedule") },
            text = { Text("Are you sure you want to delete this schedule?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scheduleToDelete?.let { viewModel.deleteSchedule(it) }
                        showDeleteConfirmation = false
                    }
                ) {
                    Text("Yes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("No")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchAndFilterSection(
    fromDate: Date,
    toDate: Date,
    onFromDateClick: () -> Unit,
    onToDateClick: () -> Unit,
    chefs: List<User>,
    selectedChef: User?,
    onChefSelected: (User?) -> Unit,
    chefSearchQuery: String,
    onChefQueryChange: (String) -> Unit,
    menuSlots: List<MenuSlot?>,
    selectedMenuSlot: MenuSlot?,
    onMenuSlotSelected: (MenuSlot?) -> Unit,
    onSearchClicked: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = dateFormat.format(fromDate),
                    onValueChange = { },
                    label = { Text("From") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Default.DateRange, null) },
                    shape = RoundedCornerShape(12.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(onClick = onFromDateClick)
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = dateFormat.format(toDate),
                    onValueChange = { },
                    label = { Text("To") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Default.DateRange, null) },
                    shape = RoundedCornerShape(12.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(onClick = onToDateClick)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                SearchableDropdown(
                    label = "Chef",
                    query = chefSearchQuery,
                    onQueryChange = onChefQueryChange,
                    options = chefs,
                    onOptionSelected = onChefSelected,
                    optionToString = { it.userName ?: "" },
                    onLoadMore = { /*TODO*/ }
                )
            }

            var menuSlotMenuExpanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.weight(1f)) {
                ExposedDropdownMenuBox(expanded = menuSlotMenuExpanded, onExpandedChange = { menuSlotMenuExpanded = !menuSlotMenuExpanded }) {
                    OutlinedTextField(
                        value = selectedMenuSlot?.displayName ?: "All Slots",
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Slot") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuSlotMenuExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = menuSlotMenuExpanded,
                        onDismissRequest = { menuSlotMenuExpanded = false })
                    {
                        menuSlots.forEach { slot ->
                            DropdownMenuItem(text = { Text(slot?.displayName ?: "All Slots") }, onClick = {
                                onMenuSlotSelected(slot)
                                menuSlotMenuExpanded = false
                            })
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(onClick = {
                onSearchClicked()
                focusManager.clearFocus()
            }) {
                Icon(Icons.Default.Search, contentDescription = "Search")
            }
        }
    }
}

@Composable
fun ScheduleListItem(
    schedule: FoodMenuSchedule,
    chefs: List<User>,
    foodItems: List<FoodMenu>,
    onFetchFoodItems: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val chef = chefs.find { it.id == schedule.chefId }
    var isExpanded by remember { mutableStateOf(false) }
    val gradient = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
        )
    )


    LaunchedEffect(Unit) {
        onFetchFoodItems()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            )
            .background(gradient, RoundedCornerShape(12.dp)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, contentDescription = "Chef", modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = chef?.userName ?: "Unknown",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DateRange, contentDescription = "Date", modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = dateFormat.format(schedule.menuDate),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.Timer, contentDescription = "Slot", modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = MenuSlot.fromInt(schedule.menuSlot)?.displayName ?: "N/A",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
                        )
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("Edit") }, onClick = { onEdit(); showMenu = false })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { onDelete(); showMenu = false })
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            FoodItemGrid(foodItems = foodItems, isExpanded = isExpanded, onToggleExpand = { isExpanded = !isExpanded })
        }
    }
}

@Composable
fun FoodItemGrid(foodItems: List<FoodMenu>, isExpanded: Boolean, onToggleExpand: () -> Unit) {
    BoxWithConstraints {
        val isTablet = maxWidth > 600.dp
        val columns = if (isTablet) 6 else 3
        val itemsToShow = if (isExpanded || foodItems.size <= columns) foodItems else foodItems.take(columns)

        val spacing = 8.dp
        val contentPadding = 4.dp

        val gridHeight = with(LocalDensity.current) {
            val maxWidthPx = maxWidth.toPx()
            val spacingPx = spacing.toPx()
            val contentPaddingPx = contentPadding.toPx()

            val itemWidthPx = (maxWidthPx - (spacingPx * (columns - 1)) - (contentPaddingPx * 2)) / columns
            val rowHeightPx = itemWidthPx

            if (itemsToShow.isNotEmpty()) {
                val rows = (itemsToShow.size - 1) / columns + 1
                val totalHeightPx = (rowHeightPx * rows) + (spacingPx * (rows - 1)) + (contentPaddingPx * 2)
                totalHeightPx.toDp()
            } else {
                0.dp
            }
        }

        Column {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalArrangement = Arrangement.spacedBy(spacing),
                modifier = Modifier.height(gridHeight),
                userScrollEnabled = false
            ) {
                items(itemsToShow) { foodItem ->
                    FoodItem(foodItem = foodItem)
                }
            }
            if (foodItems.size > columns) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    TextButton(onClick = onToggleExpand) {
                        Text(if (isExpanded) "Show Less" else "Show More")
                    }
                }
            }
        }
    }
}

@Composable
fun FoodItem(foodItem: FoodMenu) {
    val color = when (FoodType.fromInt(foodItem.foodType)) {
        FoodType.VEG -> Color(0xFF4CAF50) // Green
        FoodType.NON_VEG -> Color(0xFFF44336) // Red
        FoodType.SPECIAL -> Color(0xFF2196F3) // Blue
        else -> Color.Gray
    }

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .aspectRatio(1f) // Square shape
            .border(1.dp, color, RoundedCornerShape(8.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            Image(
                painter = rememberAsyncImagePainter(foodItem.photoUri),
                contentDescription = foodItem.menuName,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.7f), // Takes 70% of the vertical space
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.3f), // Takes 30% of the vertical space
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = foodItem.menuName,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
