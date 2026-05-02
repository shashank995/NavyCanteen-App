package com.navy.canteen.ui.slot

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.slot.SlotSettings
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.ValidationMessage
import com.navy.canteen.utils.DefaultSlots

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlotSettingsScreen(navController: NavController, viewModelFactory: ViewModelFactory) {
    val viewModel: SlotSettingsViewModel = viewModel(factory = viewModelFactory)
    val slotSettings by viewModel.slotSettings.collectAsState()
    val userContext by viewModel.userContext.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()

    var breakfastStartHour by remember { mutableStateOf(DefaultSlots.DefaultBreakfastStartHour.toString()) }
    var breakfastStartMinute by remember { mutableStateOf(DefaultSlots.DefaultBreakfastStartMin.toString()) }
    var breakfastEndHour by remember { mutableStateOf(DefaultSlots.DefaultBreakfastEndHour.toString()) }
    var breakfastEndMinute by remember { mutableStateOf(DefaultSlots.DefaultBreakfastEndMin.toString()) }

    var lunchStartHour by remember { mutableStateOf(DefaultSlots.DefaultLunchStartHour.toString()) }
    var lunchStartMinute by remember { mutableStateOf(DefaultSlots.DefaultLunchStartMin.toString()) }
    var lunchEndHour by remember { mutableStateOf(DefaultSlots.DefaultLunchEndHour.toString()) }
    var lunchEndMinute by remember { mutableStateOf(DefaultSlots.DefaultLunchEndMin.toString()) }

    var dinnerStartHour by remember { mutableStateOf(DefaultSlots.DefaultDinnerStartHour.toString()) }
    var dinnerStartMinute by remember { mutableStateOf(DefaultSlots.DefaultDinnerStartMin.toString()) }
    var dinnerEndHour by remember { mutableStateOf(DefaultSlots.DefaultDinnerEndHour.toString()) }
    var dinnerEndMinute by remember { mutableStateOf(DefaultSlots.DefaultDinnerEndMin.toString()) }

    var validationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(slotSettings) {
        if (slotSettings.isNotEmpty()) {
            slotSettings.find { it.menuSlot == MenuSlot.BREAKFAST.intValue }?.let {
                breakfastStartHour = it.startHour.toString()
                breakfastStartMinute = it.startMinute.toString()
                breakfastEndHour = it.endHour.toString()
                breakfastEndMinute = it.endMinute.toString()
            }
            slotSettings.find { it.menuSlot == MenuSlot.LUNCH.intValue }?.let {
                lunchStartHour = it.startHour.toString()
                lunchStartMinute = it.startMinute.toString()
                lunchEndHour = it.endHour.toString()
                lunchEndMinute = it.endMinute.toString()
            }
            slotSettings.find { it.menuSlot == MenuSlot.DINNER.intValue }?.let {
                dinnerStartHour = it.startHour.toString()
                dinnerStartMinute = it.startMinute.toString()
                dinnerEndHour = it.endHour.toString()
                dinnerEndMinute = it.endMinute.toString()
            }
        }
    }

    fun validateSlots(): Boolean {
        val breakfastStart = breakfastStartHour.toInt() * 60 + breakfastStartMinute.toInt()
        val breakfastEnd = breakfastEndHour.toInt() * 60 + breakfastEndMinute.toInt()
        val lunchStart = lunchStartHour.toInt() * 60 + lunchStartMinute.toInt()
        val lunchEnd = lunchEndHour.toInt() * 60 + lunchEndMinute.toInt()
        val dinnerStart = dinnerStartHour.toInt() * 60 + dinnerStartMinute.toInt()
        val dinnerEnd = dinnerEndHour.toInt() * 60 + dinnerEndMinute.toInt()

        // 1. Individual slot validation
        if (breakfastStart >= breakfastEnd) {
            validationMessage = "Breakfast 'From' time must be before 'To' time."
            return false
        }
        if (lunchStart >= lunchEnd) {
            validationMessage = "Lunch 'From' time must be before 'To' time."
            return false
        }

        // 2. Inter-slot validation for the same day
        if (breakfastEnd > lunchStart) {
            validationMessage = "Breakfast and Lunch slots cannot overlap."
            return false
        }
        if (lunchEnd > dinnerStart) {
            validationMessage = "Lunch and Dinner slots cannot overlap."
            return false
        }

        // 3. Dinner validation: can be same-day or overnight
        if (dinnerStart > dinnerEnd) { // Overnight dinner
            if (dinnerEnd > breakfastStart) {
                validationMessage = "Overnight dinner cannot overlap with next day's breakfast."
                return false
            }
        } else if (dinnerStart == dinnerEnd) { // Same start and end time
            validationMessage = "Dinner 'From' time cannot be the same as 'To' time."
            return false
        } else { // Same-day dinner (dinnerStart < dinnerEnd)
            // No additional validation needed here as lunch-dinner overlap is already checked.
        }


        validationMessage = null
        return true
    }

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "Slot Settings",
                userContext = userContext,
                onLogout = { viewModel.logout(navController) },
                pendingSyncCount = pendingSyncCount,
                showBackButton = true,
            )
        }
    ) { paddingValues ->
        if (slotSettings.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SlotEditor(
                        label = "Breakfast",
                        icon = Icons.Default.Coffee,
                        startHour = breakfastStartHour, onStartHourChange = { breakfastStartHour = it },
                        startMinute = breakfastStartMinute, onStartMinuteChange = { breakfastStartMinute = it },
                        endHour = breakfastEndHour, onEndHourChange = { breakfastEndHour = it },
                        endMinute = breakfastEndMinute, onEndMinuteChange = { breakfastEndMinute = it }
                    )
                }

                item {
                    SlotEditor(
                        label = "Lunch",
                        icon = Icons.Default.Fastfood,
                        startHour = lunchStartHour, onStartHourChange = { lunchStartHour = it },
                        startMinute = lunchStartMinute, onStartMinuteChange = { lunchStartMinute = it },
                        endHour = lunchEndHour, onEndHourChange = { lunchEndHour = it },
                        endMinute = lunchEndMinute, onEndMinuteChange = { lunchEndMinute = it }
                    )
                }

                item {
                    SlotEditor(
                        label = "Dinner",
                        icon = Icons.Default.Restaurant,
                        startHour = dinnerStartHour, onStartHourChange = { dinnerStartHour = it },
                        startMinute = dinnerStartMinute, onStartMinuteChange = { dinnerStartMinute = it },
                        endHour = dinnerEndHour, onEndHourChange = { dinnerEndHour = it },
                        endMinute = dinnerEndMinute, onEndMinuteChange = { dinnerEndMinute = it }
                    )
                }

                item {
                    validationMessage?.let {
                        ValidationMessage(message = it, onDismiss = { validationMessage = null })
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("Cancel")
                        }
                        Button(onClick = {
                            if (validateSlots()) {
                                val newSettings = listOf(
                                    SlotSettings(MenuSlot.BREAKFAST.intValue, breakfastStartHour.toInt(), breakfastStartMinute.toInt(), breakfastEndHour.toInt(), breakfastEndMinute.toInt()),
                                    SlotSettings(MenuSlot.LUNCH.intValue, lunchStartHour.toInt(), lunchStartMinute.toInt(), lunchEndHour.toInt(), lunchEndMinute.toInt()),
                                    SlotSettings(MenuSlot.DINNER.intValue, dinnerStartHour.toInt(), dinnerStartMinute.toInt(), dinnerEndHour.toInt(), dinnerEndMinute.toInt())
                                )
                                viewModel.saveSlotSettings(newSettings)
                                navController.popBackStack()
                            }
                        }) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlotEditor(
    label: String,
    icon: ImageVector,
    startHour: String, onStartHourChange: (String) -> Unit,
    startMinute: String, onStartMinuteChange: (String) -> Unit,
    endHour: String, onEndHourChange: (String) -> Unit,
    endMinute: String, onEndMinuteChange: (String) -> Unit
) {
    val hourOptions = (0..23).map { it.toString().padStart(2, '0') }
    val minuteOptions = listOf("00", "15", "30", "45")

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(label, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "From",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(0.5f)
                )
                Row(modifier = Modifier.weight(2f), verticalAlignment = Alignment.CenterVertically) {
                    DropdownSelector("Hour", hourOptions, startHour, onStartHourChange, Modifier.weight(1f))
                    Text(":", modifier = Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyLarge)
                    DropdownSelector("Min", minuteOptions, startMinute, onStartMinuteChange, Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "To",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(0.5f)
                )
                Row(modifier = Modifier.weight(2f), verticalAlignment = Alignment.CenterVertically) {
                    DropdownSelector("Hour", hourOptions, endHour, onEndHourChange, Modifier.weight(1f))
                    Text(":", modifier = Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyLarge)
                    DropdownSelector("Min", minuteOptions, endMinute, onEndMinuteChange, Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    label: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            readOnly = true,
            value = selectedOption,
            onValueChange = { },
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { selectionOption ->
                DropdownMenuItem(
                    text = { Text(selectionOption) },
                    onClick = {
                        onOptionSelected(selectionOption)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
