package com.navy.canteen.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.flow.filter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SearchableDropdown(
    label: String,
    query: String,
    onQueryChange: (String) -> Unit,
    options: List<T>,
    onOptionSelected: (T) -> Unit,
    onLoadMore: () -> Unit,
    optionToString: (T) -> String = { it.toString() },
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var textFieldSize by remember { mutableStateOf(Size.Zero) }
    val listState = rememberLazyListState()
    val itemHeight = 50.dp // Standard height for a DropdownMenuItem

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    textFieldSize = coordinates.size.toSize()
                }
                .onFocusChanged {
                    expanded = it.isFocused
                },
            value = query,
            onValueChange = {
                onQueryChange(it)
                expanded = true
            },
            label = { Text(label) },
            isError = isError,
            supportingText = supportingText
        )

        if (expanded) {
            Popup(
                offset = IntOffset(0, textFieldSize.height.roundToInt()),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = false)
            ) {
                Surface(
                    modifier = Modifier.width(with(LocalDensity.current) { textFieldSize.width.toDp() }),
                    shadowElevation = 8.dp,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    // This Box provides a container for the LazyColumn and the LaunchedEffect
                    Box {
                        LazyColumn(
                            state = listState,
                            // This is the critical fix: Apply a fixed height directly to the LazyColumn.
                            // This will display 5 items and enable scrolling for any additional items.
                            modifier = Modifier.height(itemHeight * 5)
                        ) {
                            items(options) { option ->
                                DropdownMenuItem(
                                    text = { Text(optionToString(option)) },
                                    onClick = {
                                        onOptionSelected(option)
                                        expanded = false
                                    }
                                )
                            }
                        }

                        // This LaunchedEffect is for pagination and is safe here.
                        LaunchedEffect(listState) {
                            snapshotFlow { listState.layoutInfo.visibleItemsInfo }
                                .filter { it.isNotEmpty() && listState.layoutInfo.totalItemsCount > 0 }
                                .collect { visibleItems ->
                                    if (visibleItems.last().index >= options.size - 1) {
                                        onLoadMore()
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}