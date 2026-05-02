package com.navy.canteen.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.navy.canteen.data.local.usercontext.UserContext
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.ui.navigation.Screen
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanteenTopAppBar(
    navController: NavController,
    title: String,
    userContext: UserContext,
    onLogout: () -> Unit,
    pendingSyncCount: Int = 0,
    showBackButton: Boolean = true,
    onToggleSearch: (() -> Unit)? = null,
    fromYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    onSync: (() -> Unit)? = null,
    syncEnabled: Boolean = true
) {
    var showMenu by remember { mutableStateOf(false) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var showAboutDialog by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(title) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        navigationIcon = {
            if (showBackButton && userContext.role != Role.DINER.intValue) { // Diners don't get a menu
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (userContext.role == Role.SYSTEM_ADMINISTRATOR.intValue) {
                            DropdownMenuItem(
                                text = { Text("User Management") },
                                onClick = {
                                    navController.navigate(Screen.UserList.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.ManageAccounts, contentDescription = "User Management")
                                }
                            )
                        }
                        if (userContext.role == Role.KITCHEN_ADMINISTRATOR.intValue || userContext.role == Role.SYSTEM_ADMINISTRATOR.intValue) {
                            DropdownMenuItem(
                                text = { Text("Food Menu Management") },
                                onClick = {
                                    navController.navigate(Screen.FoodMenuMasterList.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.RestaurantMenu, contentDescription = "Food Menu Management")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Food Menu Schedule") },
                                onClick = {
                                    navController.navigate(Screen.FoodMenuScheduleList.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.RestaurantMenu, contentDescription = "Food Menu Schedule")
                                }
                            )
                        }
                        if (userContext.role == Role.SYSTEM_ADMINISTRATOR.intValue) {
                            DropdownMenuItem(
                                text = { Text("Food Menu Schedule Upload") },
                                onClick = {
                                    navController.navigate(Screen.FoodMenuScheduleUpload.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.CloudUpload, contentDescription = "Food Menu Schedule Upload")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Data Management") },
                                onClick = {
                                    navController.navigate(Screen.DataManagement.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Storage, contentDescription = "Data Management")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reviews") },
                                onClick = {
                                    navController.navigate(Screen.ReviewsList.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.RateReview, contentDescription = "Reviews")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Analytics") },
                                onClick = {
                                    navController.navigate(Screen.Analytics.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Analytics, contentDescription = "Analytics")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Bluetooth Sync") },
                                onClick = {
                                    navController.navigate(Screen.BluetoothSync.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Sync, contentDescription = "Bluetooth Sync")
                                }
                            )
                        }
                        if (userContext.role == Role.KITCHEN_ADMINISTRATOR.intValue || userContext.role == Role.SYSTEM_ADMINISTRATOR.intValue) {
                            DropdownMenuItem(
                                text = { Text("Slot Settings") },
                                onClick = {
                                    navController.navigate(Screen.SlotSettings.route)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Settings, contentDescription = "Slot Settings")
                                }
                            )
                        }
                    }
                }
            } else if (!showBackButton) {
                 IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = {
            if (onToggleSearch != null) {
                IconButton(onClick = onToggleSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Search")
                }
            }
            if (currentRoute != Screen.BluetoothSync.route) {
                BadgedBox(
                    modifier = Modifier.padding(end = 8.dp),
                    badge = {
                        if (pendingSyncCount > 0) {
                            Badge(
                                containerColor = Color.Red,
                                contentColor = Color.White,
                                // Offset the badge slightly inwards so it doesn't get cut by the screen edge
                                modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                            ) {
                                Text(
                                    text = if (pendingSyncCount > 99) "99+" else pendingSyncCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                ) {
                    val isSyncIconEnabled = (onSync != null && syncEnabled) || (onSync == null && userContext.role == Role.SYSTEM_ADMINISTRATOR.intValue)
                    IconButton(
                        onClick = { 
                            if (onSync != null) {
                                onSync()
                            } else {
                                navController.navigate(Screen.BluetoothSync.route)
                            }
                        },
                        enabled = isSyncIconEnabled
                    ) {
                        Icon(
                            Icons.Default.Sync, 
                            contentDescription = "Bluetooth Sync",
                            tint = if (isSyncIconEnabled)
                                MaterialTheme.colorScheme.onPrimary 
                            else 
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.38f)
                        )
                    }
                }
            }

            var showUserMenu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { showUserMenu = true }) {
                    Icon(Icons.Default.AccountCircle, contentDescription = "User Menu")
                }
                DropdownMenu(expanded = showUserMenu, onDismissRequest = { showUserMenu = false }) {
                    userContext.loggedInUserName?.let {
                        DropdownMenuItem(
                            text = { Text(it) },
                            onClick = { },
                            enabled = false
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("About") },
                        onClick = {
                            showUserMenu = false
                            showAboutDialog = true
                        }
                    )
                    if (userContext.role != Role.DINER.intValue) {
                        DropdownMenuItem(
                            text = { Text("Logout") },
                            onClick = {
                                showUserMenu = false
                                onLogout()
                            }
                        )
                    }
                }
            }
        }
    )
    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Navy Canteen App") },
        text = { Text("Version: 1.0") },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}
