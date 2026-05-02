package com.navy.canteen.ui.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.navy.canteen.data.local.dinerfeedback.AnalyticsSummary
import com.navy.canteen.data.local.dinerfeedback.FoodRating
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.RatingBar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    navController: NavController,
    viewModelFactory: ViewModelFactory
) {
    val viewModel: AnalyticsViewModel = viewModel(factory = viewModelFactory)
    val summary by viewModel.analyticsSummary.collectAsState()
    val topRatedFood by viewModel.topRatedFood.collectAsState()
    val lowestRatedFood by viewModel.lowestRatedFood.collectAsState()
    val bestRatedChef by viewModel.bestRatedChef.collectAsState()
    val chefs by viewModel.chefs.collectAsState()
    val userContext by viewModel.userContext.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()

    val fromDate by viewModel.fromDate.collectAsState()
    val toDate by viewModel.toDate.collectAsState()
    val selectedChef by viewModel.selectedChef.collectAsState()
    val selectedFoodType by viewModel.selectedFoodType.collectAsState()
    val selectedMenuSlot by viewModel.selectedMenuSlot.collectAsState()

    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(true) }


    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "Analytics",
                userContext = userContext,
                onLogout = { viewModel.logout(navController) },
                pendingSyncCount = pendingSyncCount,
                fromYear = Calendar.getInstance().get(Calendar.YEAR)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        ) {
            FilterHeader(showFilters = showFilters, onToggle = { showFilters = !showFilters })
            AnimatedVisibility(
                visible = showFilters,
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                SearchAndFilterSection(
                    fromDate = fromDate,
                    toDate = toDate,
                    onFromDateChange = viewModel::onFromDateChange,
                    onToDateChange = viewModel::onToDateChange,
                    chefs = chefs,
                    selectedChef = selectedChef,
                    onChefSelected = viewModel::onChefSelected,
                    foodTypes = FoodType.values(),
                    selectedFoodType = selectedFoodType,
                    onFoodTypeSelected = viewModel::onFoodTypeSelected,
                    menuSlots = MenuSlot.values(),
                    selectedMenuSlot = selectedMenuSlot,
                    onMenuSlotSelected = viewModel::onMenuSlotSelected,
                    onSearchClicked = { viewModel.fetchAnalytics() },
                    showFromDatePicker = { showFromDatePicker = true },
                    showToDatePicker = { showToDatePicker = true }
                )
            }
            if (summary == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                AnalyticsSummary(summary, bestRatedChef?.chefName)
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Top 5 Rated Food",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                        LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
                            items(topRatedFood) { item ->
                                FoodRatingItem(item,true)
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Lowest 5 Rated Food",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                        LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
                            items(lowestRatedFood) { item ->
                                FoodRatingItem(item, false)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFromDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = fromDate.time)
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            val timeZone = TimeZone.getDefault()
                            val offset = timeZone.getOffset(it)
                            viewModel.onFromDateChange(Date(it + offset))
                        }
                        showFromDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showFromDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showToDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = toDate.time)
        DatePickerDialog(
            onDismissRequest = { showToDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            val timeZone = TimeZone.getDefault()
                            val offset = timeZone.getOffset(it)
                            viewModel.onToDateChange(Date(it + offset))
                        }
                        showToDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showToDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun FilterHeader(showFilters: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Filters", style = MaterialTheme.typography.titleMedium)
        Icon(
            imageVector = if (showFilters) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = "Toggle Filters"
        )
    }
}


@Composable
private fun SearchAndFilterSection(
    fromDate: Date,
    toDate: Date,
    onFromDateChange: (Date) -> Unit,
    onToDateChange: (Date) -> Unit,
    chefs: List<User>,
    selectedChef: User?,
    onChefSelected: (User?) -> Unit,
    foodTypes: Array<FoodType>,
    selectedFoodType: FoodType?,
    onFoodTypeSelected: (FoodType?) -> Unit,
    menuSlots: Array<MenuSlot>,
    selectedMenuSlot: MenuSlot?,
    onMenuSlotSelected: (MenuSlot?) -> Unit,
    onSearchClicked: () -> Unit,
    showFromDatePicker: () -> Unit,
    showToDatePicker: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd/MM/yy", Locale.getDefault())
    var chefDropdownExpanded by remember { mutableStateOf(false) }
    var foodTypeDropdownExpanded by remember { mutableStateOf(false) }
    var menuSlotDropdownExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.padding(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.padding(16.dp)) {
            if (maxWidth > 600.dp) { // Wide screen layout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = dateFormat.format(fromDate),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("From") },
                        trailingIcon = { IconButton(onClick = showFromDatePicker) { Icon(Icons.Default.DateRange, "Select") } }
                    )
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = dateFormat.format(toDate),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To") },
                        trailingIcon = { IconButton(onClick = showToDatePicker) { Icon(Icons.Default.DateRange, "Select") } }
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = selectedChef?.userName ?: "Chefs",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Chef") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Dropdown", Modifier.clickable { chefDropdownExpanded = true }) }
                        )
                        DropdownMenu(expanded = chefDropdownExpanded, onDismissRequest = { chefDropdownExpanded = false }) {
                            DropdownMenuItem(text = { Text("All Chefs") }, onClick = { onChefSelected(null); chefDropdownExpanded = false })
                            chefs.forEach { chef ->
                                DropdownMenuItem(text = { Text(chef.userName ?: "") }, onClick = { onChefSelected(chef); chefDropdownExpanded = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = selectedFoodType?.displayName ?: "Types",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Type") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Dropdown", Modifier.clickable { foodTypeDropdownExpanded = true }) }
                        )
                        DropdownMenu(expanded = foodTypeDropdownExpanded, onDismissRequest = { foodTypeDropdownExpanded = false }) {
                            DropdownMenuItem(text = { Text("All Types") }, onClick = { onFoodTypeSelected(null); foodTypeDropdownExpanded = false })
                            foodTypes.forEach { type ->
                                DropdownMenuItem(text = { Text(type.displayName) }, onClick = { onFoodTypeSelected(type); foodTypeDropdownExpanded = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = selectedMenuSlot?.name ?: "Slots",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Slot") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Dropdown", Modifier.clickable { menuSlotDropdownExpanded = true }) }
                        )
                        DropdownMenu(expanded = menuSlotDropdownExpanded, onDismissRequest = { menuSlotDropdownExpanded = false }) {
                            DropdownMenuItem(text = { Text("All Slots") }, onClick = { onMenuSlotSelected(null); menuSlotDropdownExpanded = false })
                            menuSlots.forEach { slot ->
                                DropdownMenuItem(text = { Text(slot.name) }, onClick = { onMenuSlotSelected(slot); menuSlotDropdownExpanded = false })
                            }
                        }
                    }
                    Button(onClick = onSearchClicked) { Text("Search") }
                }
            } else { // Compact layout
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = dateFormat.format(fromDate),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("From") },
                            trailingIcon = { IconButton(onClick = showFromDatePicker) { Icon(Icons.Default.DateRange, "Select") } }
                        )
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = dateFormat.format(toDate),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("To") },
                            trailingIcon = { IconButton(onClick = showToDatePicker) { Icon(Icons.Default.DateRange, "Select") } }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = selectedChef?.userName ?: "All Chefs",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Chef") },
                                trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Dropdown", Modifier.clickable { chefDropdownExpanded = true }) }
                            )
                            DropdownMenu(expanded = chefDropdownExpanded, onDismissRequest = { chefDropdownExpanded = false }) {
                                DropdownMenuItem(text = { Text("All Chefs") }, onClick = { onChefSelected(null); chefDropdownExpanded = false })
                                chefs.forEach { chef ->
                                    DropdownMenuItem(text = { Text(chef.userName ?: "") }, onClick = { onChefSelected(chef); chefDropdownExpanded = false })
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = selectedFoodType?.displayName ?: "All Types",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Type") },
                                trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Dropdown", Modifier.clickable { foodTypeDropdownExpanded = true }) }
                            )
                            DropdownMenu(expanded = foodTypeDropdownExpanded, onDismissRequest = { foodTypeDropdownExpanded = false }) {
                                DropdownMenuItem(text = { Text("All Types") }, onClick = { onFoodTypeSelected(null); foodTypeDropdownExpanded = false })
                                foodTypes.forEach { type ->
                                    DropdownMenuItem(text = { Text(type.displayName) }, onClick = { onFoodTypeSelected(type); foodTypeDropdownExpanded = false })
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = selectedMenuSlot?.name ?: "All Slots",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Slot") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Dropdown", Modifier.clickable { menuSlotDropdownExpanded = true }) }
                        )
                        DropdownMenu(expanded = menuSlotDropdownExpanded, onDismissRequest = { menuSlotDropdownExpanded = false }) {
                            DropdownMenuItem(text = { Text("All Slots") }, onClick = { onMenuSlotSelected(null); menuSlotDropdownExpanded = false })
                            menuSlots.forEach { slot ->
                                DropdownMenuItem(text = { Text(slot.name) }, onClick = { onMenuSlotSelected(slot); menuSlotDropdownExpanded = false })
                            }
                        }
                    }
                    Button(onClick = onSearchClicked, modifier = Modifier.fillMaxWidth()) { Text("Search") }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsSummary(summary: AnalyticsSummary?, bestChef: String?) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        item {
            SummaryCard("Total Reviews", summary?.totalReviews?.toString() ?: "N/A")
        }
        item {
            summary?.averageRating?.let {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SummaryCard("Average Rating", "%.2f".format(it))
                    RatingBar(rating = it, starSize = 30.dp)
                }
            } ?: SummaryCard("Average Rating", "N/A")
        }
        item {
            SummaryCard("Best Rated Chef", bestChef ?: "N/A")
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String) {
    Card(
        modifier = Modifier
            .padding(8.dp)
            .width(150.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun FoodRatingItem(item: FoodRating, isTopRated: Boolean) {
    Card(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isTopRated) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(item.foodName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(item.foodType.displayName, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))
            RatingBar(rating = item.rating, starSize = 20.dp)
        }
    }
}
