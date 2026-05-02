package com.navy.canteen.ui.datamanagement

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import java.util.Calendar

@Composable
fun DataManagementScreen(navController: NavController, viewModelFactory: ViewModelFactory) {
    val viewModel: DataManagementViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val context = LocalContext.current
    
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showArchiveConfirmDialog by remember { mutableStateOf(false) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.backupData(context, it) }
        }
    )

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri: Uri? ->
            uri?.let { 
                viewModel.restoreUri = it
                showRestoreDialog = true
            }
        }
    )

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = "Data Management",
                userContext = uiState.userContext,
                onLogout = { viewModel.logout(navController) },
                pendingSyncCount = pendingSyncCount,
                showBackButton = true
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Manage your application data. You can backup your current database, restore from a previous backup, or archive old records to free up space.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            DataManagementActionCard(
                title = "Backup Data",
                description = "Export all database tables and settings to a JSON file in your selected directory.",
                icon = Icons.Default.Backup,
                onClick = { backupLauncher.launch(null) }
            )

            DataManagementActionCard(
                title = "Restore Data",
                description = "Restore database from previous backups. This will clear existing data and replace it with backup content.",
                icon = Icons.Default.Restore,
                onClick = { restoreLauncher.launch(null) }
            )

            DataManagementActionCard(
                title = "Archive Data",
                description = "Remove data older than 6 months from the active database. Please ensure you have a backup.",
                icon = Icons.Default.Archive,
                onClick = { showArchiveConfirmDialog = true }
            )

            // Testing / Dummy Data generation
            DataManagementActionCard(
                title = "Generate Dummy Data (Test Only)",
                description = "Fill the database with 100 users, 150 menus, and historical schedules/feedback for testing.",
                icon = Icons.Default.Science,
                onClick = { viewModel.generateDummyData() }
            )

            if (uiState.isLoading) {
                Spacer(modifier = Modifier.height(16.dp))
                if (uiState.progress > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LinearProgressIndicator(
                            progress = { uiState.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "${(uiState.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                } else {
                    CircularProgressIndicator()
                }
            }

            if (uiState.status.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.status,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        RestoreOptionsDialog(
            onDismiss = { showRestoreDialog = false },
            onConfirm = { year, month ->
                showRestoreDialog = false
                viewModel.restoreUri?.let { uri ->
                    viewModel.restoreData(context, uri, year, month)
                }
            }
        )
    }

    if (showArchiveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirmDialog = false },
            title = { Text("Confirm Archive") },
            text = { Text("Have you taken backup of the data before archive? Please confirm to go ahead.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveConfirmDialog = false
                        viewModel.archiveData()
                    }
                ) {
                    Text("Yes, Proceed")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirmDialog = false }) {
                    Text("No, Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataManagementActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun RestoreOptionsDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var year by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var month by remember { mutableStateOf((Calendar.getInstance().get(Calendar.MONTH) + 1).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore Options") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Specify the starting date for the data you wish to restore.")
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it },
                    label = { Text("From Year") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = month,
                    onValueChange = { month = it },
                    label = { Text("From Month (1-12)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val y = year.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
                    val m = month.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
                    onConfirm(y, m)
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
