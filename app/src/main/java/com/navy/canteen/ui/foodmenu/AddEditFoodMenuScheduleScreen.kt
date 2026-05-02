package com.navy.canteen.ui.foodmenu

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.OptionButtons
import com.navy.canteen.ui.components.SearchableDropdown
import com.navy.canteen.ui.components.ValidationMessage
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditFoodMenuScheduleScreen(
    navController: NavController,
    viewModelFactory: ViewModelFactory,
    scheduleId: Int? = null
) {
    val viewModel: AddEditFoodMenuScheduleViewModel = viewModel(factory = viewModelFactory)
    val chefs by viewModel.chefs.collectAsState()
    val foodMenus by viewModel.foodMenus.collectAsState()
    val selectedFoodType by viewModel.selectedFoodType.collectAsState()
    val chefSearchQuery by viewModel.chefSearchQuery.collectAsState()
    val schedule by viewModel.schedule.collectAsState()
    val scheduleItems by viewModel.scheduleItems.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val addMode = scheduleId == null || scheduleId == -1

    var selectedChef by remember { mutableStateOf<User?>(null) }
    var isChefError by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = if (addMode) {
            val localCalendar = Calendar.getInstance()
            val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCalendar.get(Calendar.YEAR),
                    localCalendar.get(Calendar.MONTH),
                    localCalendar.get(Calendar.DAY_OF_MONTH)
                )
            }
            utcCalendar.timeInMillis
        } else {
            null
        }
    )
    var isMenuDateError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedMenuSlot by remember { mutableStateOf<MenuSlot?>(null) }
    var isMenuSlotError by remember { mutableStateOf(false) }
    val selectedFoodMenuIds = remember { mutableStateOf(listOf<Int>()) }
    var isSchedulePanelExpanded by remember { mutableStateOf(true) }

    LaunchedEffect(scheduleId) {
        if (scheduleId != null && scheduleId != -1) {
            viewModel.loadSchedule(scheduleId)
        }
    }

    LaunchedEffect(viewModel.uiState) {
        viewModel.uiState.collectLatest {
            if (it is AddEditFoodMenuScheduleUiState.Success) {
                navController.popBackStack()
            }
        }
    }

    LaunchedEffect(datePickerState.selectedDateMillis) {
        viewModel.onDateSelected(datePickerState.selectedDateMillis?.let { Date(it) })
    }

    LaunchedEffect(schedule, chefs, scheduleItems) {
        schedule?.let { schedule ->
            val chef = chefs.find { it.id == schedule.chefId }
            if (chef != null) {
                selectedChef = chef
                viewModel.onChefQueryChange(chef.userName ?: "")
            }
            if (!addMode) {
                datePickerState.selectedDateMillis = schedule.menuDate.time
            }
            selectedMenuSlot = MenuSlot.fromInt(schedule.menuSlot)
        }
        selectedFoodMenuIds.value = scheduleItems.map { it.foodMenuId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (addMode) "Add Food Menu Schedule" else "Edit Food Menu Schedule") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ScheduleDetailsHeader(isSchedulePanelExpanded) { isSchedulePanelExpanded = !isSchedulePanelExpanded }
                AnimatedVisibility(visible = isSchedulePanelExpanded) {
                    Column(
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {

                        SearchableDropdown(
                            label = "Chef Name",
                            query = chefSearchQuery,
                            onQueryChange = viewModel::onChefQueryChange,
                            options = chefs,
                            onOptionSelected = {
                                selectedChef = it
                                viewModel.onChefQueryChange(it.userName ?: "")
                                isChefError = false
                            },
                            onLoadMore = { /* TODO: Handle pagination */ },
                            optionToString = { it.userName ?: "" },
                            isError = isChefError,
                            supportingText = { if (isChefError) Text("Chef is required", color = MaterialTheme.colorScheme.error) }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        Box {
                            OutlinedTextField(
                                value = datePickerState.selectedDateMillis?.let { formatter.format(Date(it)) } ?: "",
                                onValueChange = { },
                                label = { Text("Menu Date") },
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    Icon(Icons.Default.DateRange, "Select Date")
                                },
                                isError = isMenuDateError,
                                supportingText = { if (isMenuDateError) Text("Menu Date is required", color = MaterialTheme.colorScheme.error) }
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable(onClick = { 
                                        showDatePicker = true
                                        isMenuDateError = false
                                    })
                            )
                        }

                        if (showDatePicker) {
                            DatePickerDialog(
                                onDismissRequest = { showDatePicker = false },
                                confirmButton = {
                                    TextButton(onClick = { showDatePicker = false }) { Text("OK") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                                }
                            ) {
                                DatePicker(state = datePickerState)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OptionButtons(
                            label = "Menu Slot",
                            options = MenuSlot.values().toList(),
                            selectedOption = selectedMenuSlot,
                            onOptionSelected = {
                                selectedMenuSlot = it
                                isMenuSlotError = false
                            },
                            optionToString = { it.displayName },
                            isError = isMenuSlotError,
                            errorText = "Menu slot is required."
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                ) {

                    // Food Type Filter
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFoodType == null,
                            onClick = { viewModel.setFoodType(null) },
                            label = { Text("All") }
                        )
                        FoodType.values().forEach {
                            FilterChip(
                                selected = it == selectedFoodType,
                                onClick = { viewModel.setFoodType(it) },
                                label = { Text(it.displayName) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Food Menu Checkboxes
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .height(200.dp) // A fixed height is not ideal, but weight with scroll is tricky
                    ) {
                        items(foodMenus) { foodMenu ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        val currentList = selectedFoodMenuIds.value.toMutableList()
                                        if (selectedFoodMenuIds.value.contains(foodMenu.id)) {
                                            currentList.remove(foodMenu.id)
                                        } else {
                                            currentList.add(foodMenu.id)
                                        }
                                        selectedFoodMenuIds.value = currentList
                                    },
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                    Checkbox(
                                        checked = selectedFoodMenuIds.value.contains(foodMenu.id),
                                        onCheckedChange = { isChecked ->
                                            val currentList = selectedFoodMenuIds.value.toMutableList()
                                            if (isChecked) {
                                                currentList.add(foodMenu.id)
                                            } else {
                                                currentList.remove(foodMenu.id)
                                            }
                                            selectedFoodMenuIds.value = currentList
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (foodMenu.photoUri != null) {
                                        AsyncImage(
                                            model = Uri.parse(foodMenu.photoUri),
                                            contentDescription = "Food menu image",
                                            modifier = Modifier
                                                .size(80.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(80.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (foodMenu.menuName.isNotBlank()) {
                                                Text(
                                                    text = foodMenu.menuName.first().uppercase(),
                                                    color = MaterialTheme.colorScheme.onSecondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = foodMenu.menuName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            when (FoodType.fromInt(foodMenu.foodType)) {
                                                FoodType.VEG -> Box(modifier = Modifier
                                                    .size(12.dp)
                                                    .background(Color.Green, CircleShape))
                                                FoodType.NON_VEG -> Box(modifier = Modifier
                                                    .size(12.dp)
                                                    .background(Color.Red, CircleShape))
                                                FoodType.SPECIAL -> Icon(Icons.Default.Star, contentDescription = "Special", tint = Color(0xFFFFC107), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (!foodMenu.menuDesc.isNullOrBlank()) {
                                            Text(foodMenu.menuDesc, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { navController.popBackStack() }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                isMenuSlotError = selectedMenuSlot == null
                                isChefError = selectedChef == null
                                val date = datePickerState.selectedDateMillis?.let { Date(it) }
                                isMenuDateError = date == null
                                if (selectedChef != null && date != null && selectedMenuSlot != null) {
                                    viewModel.saveSchedule(
                                        selectedChef!!.id,
                                        date,
                                        selectedMenuSlot!!,
                                        selectedFoodMenuIds.value
                                    )
                                } else {
                                    //TODO: Show error messages
                                }
                            }
                        ) {
                            Text("Submit")
                        }
                    }
                }

            }
            (uiState as? AddEditFoodMenuScheduleUiState.Error)?.let {
                ValidationMessage(message = it.message, onDismiss = viewModel::resetUiState)
            }
        }
    }
}

@Composable
private fun ScheduleDetailsHeader(isSchedulePanelExpanded: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Schedule Details", style = MaterialTheme.typography.titleMedium)
        Icon(
            imageVector = if (isSchedulePanelExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = "Toggle Schedule Details"
        )
    }
}
