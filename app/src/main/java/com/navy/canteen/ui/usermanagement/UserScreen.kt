package com.navy.canteen.ui.usermanagement

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.navy.canteen.bluetoothsync.BluetoothSyncViewModel
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.ValidationMessage
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserScreen(
    userViewModel: UserViewModel,
    bluetoothSyncViewModel: BluetoothSyncViewModel,
    onAddUser: () -> Unit,
    onEditUser: (User) -> Unit,
    navController: NavController
) {
    val users by userViewModel.users.collectAsState()
    val searchQuery by userViewModel.searchQuery.collectAsState()
    val selectedRoles by userViewModel.selectedRoles.collectAsState()
    val userContext by userViewModel.userContext.collectAsState()
    val pendingSyncCount by userViewModel.pendingSyncCount.collectAsState()
    val connectionState by bluetoothSyncViewModel.connectionState.collectAsState()
    var userToDelete by remember { mutableStateOf<User?>(null) }
    var validationMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var showSearchPanel by remember { mutableStateOf(true) }

    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        userViewModel.deleteResultMessage.collect { message ->
            validationMessage = message
        }
    }

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "User Management",
                userContext = userContext,
                onLogout = { userViewModel.logout(navController) },
                pendingSyncCount = pendingSyncCount,
                onToggleSearch = { showSearchPanel = !showSearchPanel }
            )
        },
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            ) {
                FloatingActionButton(
                    onClick = onAddUser,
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
                    Icon(Icons.Default.Add, contentDescription = "Add User", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                AnimatedVisibility(visible = showSearchPanel) {
                    UserSearchAndFilter(
                        searchQuery,
                        selectedRoles,
                        userViewModel::onSearchQueryChange,
                        userViewModel::onRoleSelected
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(users) { user ->
                        UserListItem(user = user, onEdit = onEditUser, onDelete = { userToDelete = it })
                    }
                }
            }
            ValidationMessage(message = validationMessage, onDismiss = { validationMessage = "" })
        }
    }

    userToDelete?.let { user ->
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Delete User") },
            text = { Text("Are you sure you want to delete ${user.userName}?") },
            confirmButton = {
                Button(onClick = {
                    userViewModel.deleteUser(user)
                    userToDelete = null
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(onClick = { userToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSearchAndFilter(
    searchQuery: String,
    selectedRoles: Set<Role>,
    onQueryChange: (String) -> Unit,
    onRoleChange: (Role, Boolean) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        val useColumn = maxWidth < 600.dp
        if (useColumn) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    label = { Text("Search") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Role.values().filter { it != Role.DINER }.forEach { role ->
                        FilterChip(
                            selected = selectedRoles.contains(role),
                            onClick = { onRoleChange(role, !selectedRoles.contains(role)) },
                            label = { Text(role.displayName) }
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    label = { Text("Search") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Role.values().filter { it != Role.DINER }.forEach { role ->
                        FilterChip(
                            selected = selectedRoles.contains(role),
                            onClick = { onRoleChange(role, !selectedRoles.contains(role)) },
                            label = { Text(role.displayName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserListItem(user: User, onEdit: (User) -> Unit, onDelete: (User) -> Unit) {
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
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.userName?.first()?.uppercase() ?: "U",
                    color = MaterialTheme.colorScheme.onSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.userName ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(text = user.loginId, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                Text(
                    text = Role.fromInt(user.role).displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Edit") }, onClick = { onEdit(user); showMenu = false })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { onDelete(user); showMenu = false })
                }
            }
        }
    }
}
