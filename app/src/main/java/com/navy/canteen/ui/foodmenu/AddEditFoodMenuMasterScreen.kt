package com.navy.canteen.ui.foodmenu

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.navy.canteen.bluetoothsync.BluetoothSyncViewModel
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodType
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.components.CanteenTopAppBar
import com.navy.canteen.ui.components.OptionButtons
import com.navy.canteen.ui.components.ValidationMessage
import com.navy.canteen.utils.FileUtils
import java.util.Date
import java.util.UUID

// it will do adde edit
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditFoodMenuMasterScreen(
    navController: NavController,
    viewModelFactory: ViewModelFactory,
) {
    val viewModel: FoodMenuMasterViewModel = viewModel(factory = viewModelFactory)
    val userContext by viewModel.userContext.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()

    val foodMenuJson = navController.currentBackStackEntry?.arguments?.getString("foodMenu")
    val foodMenu = remember { if (foodMenuJson != null) Gson().fromJson(foodMenuJson, FoodMenu::class.java) else null }

    var menuName by remember { mutableStateOf("") }
    var isMenuNameError by remember { mutableStateOf(false) }
    var menuDescription by remember { mutableStateOf("") }
    var foodType by remember { mutableStateOf<FoodType?>(null) }
    var isFoodTypeError by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            try {
                context.contentResolver.openFileDescriptor(sourceUri, "r").use { pfd ->
                    val fileSize = pfd?.statSize ?: 0
                    if (fileSize > 250 * 1024) {
                        validationMessage = "Image size cannot exceed 250KB"
                    } else {
                        photoUri = FileUtils.saveImageFromUri(context, sourceUri)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                validationMessage = "Error reading image file"
            }
        }
    }

    LaunchedEffect(foodMenu) {
        foodMenu?.let {
            menuName = it.menuName
            menuDescription = it.menuDesc ?: ""
            foodType = FoodType.fromInt(it.foodType)
            if (it.photoUri != null) {
                photoUri = Uri.parse(it.photoUri)
            }
        }
    }

    Scaffold(
        topBar = {
            CanteenTopAppBar(
                navController = navController,
                title = if (foodMenu == null) "Add Food Menu Item" else "Edit Food Menu Item",
                userContext = userContext,
                onLogout = { viewModel.logout(navController) },
                pendingSyncCount = pendingSyncCount,
                showBackButton = true
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = menuName,
                        onValueChange = {
                            menuName = it
                            isMenuNameError = false
                        },
                        label = { Text("Menu Name") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = isMenuNameError,
                        supportingText = {
                            if (isMenuNameError) {
                                Text("Menu Name is required.", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = menuDescription,
                        onValueChange = {
                            if (it.length <= 2500) {
                                menuDescription = it
                            }
                        },
                        label = { Text("Menu Description") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OptionButtons(
                        label = "Food Type",
                        options = FoodType.values().toList(),
                        selectedOption = foodType,
                        onOptionSelected = {
                            foodType = it
                            isFoodTypeError = false
                        },
                        optionToString = { it.displayName },
                        isError = isFoodTypeError,
                        errorText = "Food type is required."
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (photoUri != null) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Food menu image",
                            modifier = Modifier
                                .size(256.dp)
                                .aspectRatio(1f),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Button(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (photoUri == null) "Add Photo" else "Change Photo")
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = { navController.popBackStack() }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            isMenuNameError = menuName.isBlank()
                            isFoodTypeError = foodType == null
                            if (!isMenuNameError && !isFoodTypeError) {
                                val trimmedMenuName = menuName.trim()
                                val trimmedMenuDescription = menuDescription.trim()

                                if (foodMenu != null) {
                                    val updatedFoodMenu = foodMenu.copy(
                                        menuName = trimmedMenuName,
                                        menuDesc = trimmedMenuDescription,
                                        foodType = foodType!!.intValue,
                                        updatedBy = userContext.loggedInUserId,
                                        updatedOn = Date(),
                                        photoUri = photoUri?.toString()
                                    )
                                    viewModel.updateFoodMenu(updatedFoodMenu) { isSuccess ->
                                        if (isSuccess) {
                                            navController.popBackStack()
                                        } else {
                                            validationMessage = "Menu name already exists"
                                        }
                                    }
                                } else {
                                    val newFoodMenu = FoodMenu(
                                        id = 0, // Auto-generated by Room
                                        menuName = trimmedMenuName,
                                        menuDesc = trimmedMenuDescription,
                                        foodType = foodType!!.intValue,
                                        rowGuid = UUID.randomUUID().toString(),
                                        createdBy = userContext.loggedInUserId,
                                        createdOn = Date(),
                                        updatedBy = userContext.loggedInUserId,
                                        updatedOn = Date(),
                                        photoUri = photoUri?.toString()
                                    )
                                    viewModel.addFoodMenu(newFoodMenu) { isSuccess ->
                                        if (isSuccess) {
                                            navController.popBackStack()
                                        } else {
                                            validationMessage = "Menu name already exists"
                                        }
                                    }
                                }

                            }
                        }) {
                            Text("Submit")
                        }
                    }
                }
            }
            ValidationMessage(message = validationMessage, onDismiss = { validationMessage = "" })
        }
    }
}
