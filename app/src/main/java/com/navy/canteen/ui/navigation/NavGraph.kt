package com.navy.canteen.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.gson.Gson
import com.navy.canteen.bluetoothsync.BluetoothSyncScreen
import com.navy.canteen.bluetoothsync.BluetoothSyncViewModel
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.analytics.AnalyticsScreen
import com.navy.canteen.ui.datamanagement.DataManagementScreen
import com.navy.canteen.ui.foodmenu.AddEditFoodMenuMasterScreen
import com.navy.canteen.ui.foodmenu.FoodMenuMasterListScreen
import com.navy.canteen.ui.foodmenu.FoodMenuScheduleListScreen
import com.navy.canteen.ui.foodmenu.FoodMenuScheduleUploadScreen
import com.navy.canteen.ui.foodmenu.AddEditFoodMenuScheduleScreen
import com.navy.canteen.ui.login.LoginScreen
import com.navy.canteen.ui.review.DinerReviewScreen
import com.navy.canteen.ui.role.RoleSelectionScreen
import com.navy.canteen.ui.slot.SlotSettingsScreen
import com.navy.canteen.ui.usermanagement.AddEditUserScreen
import com.navy.canteen.ui.usermanagement.UserScreen
import com.navy.canteen.ui.usermanagement.UserViewModel
import kotlinx.coroutines.flow.first

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object RoleSelection : Screen("roleSelection")
    object Login : Screen("login?role={role}") {
        fun createRoute(role: Role): String {
            return "login?role=${role.name}"
        }
    }
    object UserList : Screen("userList")
    object FoodMenuList : Screen("foodMenuList")
    object FoodMenuMasterList : Screen("foodMenuMasterList")
    object AddEditFoodMenuMaster : Screen("addEditFoodMenuMaster?foodMenu={foodMenu}") {
        fun createRoute(foodMenu: FoodMenu?): String {
            return if (foodMenu != null) {
                "addEditFoodMenuMaster?foodMenu=${Gson().toJson(foodMenu)}"
            } else {
                "addEditFoodMenuMaster"
            }
        }
    }
    object FoodMenuScheduleUpload : Screen("foodMenuScheduleUpload")
    object FoodMenuScheduleList : Screen("foodMenuScheduleList")
    object AddEditFoodMenuSchedule : Screen("addEditFoodMenuSchedule/{scheduleId}") {
        fun createRoute(scheduleId: Int?): String {
            return "addEditFoodMenuSchedule/${scheduleId ?: -1}"
        }
    }
    object DataManagement : Screen("dataManagement")
    object ReviewsList : Screen("reviewsList")
    object Analytics : Screen("analytics")
    object BluetoothSync : Screen("bluetoothSync")
    object AddEditUser : Screen("addEditUser?user={user}") {
        fun createRoute(user: User?): String {
            return if (user != null) {
                "addEditUser?user=${Gson().toJson(user)}"
            } else {
                "addEditUser"
            }
        }
    }
    object SlotSettings : Screen("slotSettings")
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Navy Canteen", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator()
        }
    }
}

@Composable
fun NavGraph(viewModelFactory: ViewModelFactory) {
    val navController = rememberNavController()
    val userViewModel: UserViewModel = viewModel(factory = viewModelFactory)
    val bluetoothSyncViewModel: BluetoothSyncViewModel = viewModel(factory = viewModelFactory)

    LaunchedEffect(key1 = Unit) {
        val userContext = userViewModel.userContext.first()
        val destination = when (userContext.role) {
            Role.KITCHEN_ADMINISTRATOR.intValue -> Screen.FoodMenuMasterList.route
            Role.SYSTEM_ADMINISTRATOR.intValue -> Screen.UserList.route
            Role.DINER.intValue -> Screen.ReviewsList.route
            else -> Screen.RoleSelection.route
        }
        navController.navigate(destination) {
            popUpTo(Screen.Splash.route) { inclusive = true }
        }
    }

    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen()
        }
        composable(Screen.RoleSelection.route) {
            RoleSelectionScreen(userViewModel = userViewModel) {
                when (it) {
                    Role.DINER -> navController.navigate(Screen.ReviewsList.route)
                    else -> navController.navigate(Screen.Login.createRoute(it))
                }
            }
        }
        composable(
            route = Screen.Login.route,
            arguments = listOf(navArgument("role") { type = NavType.StringType })
        ) { backStackEntry ->
            val roleName = backStackEntry.arguments?.getString("role")
            val role = Role.valueOf(roleName!!)
            LoginScreen(
                role = role,
                userViewModel = userViewModel,
                onLoginSuccess = {
                    val newStartDestination = when (role) {
                        Role.KITCHEN_ADMINISTRATOR -> Screen.FoodMenuMasterList.route
                        Role.SYSTEM_ADMINISTRATOR -> Screen.UserList.route
                        else -> Screen.RoleSelection.route
                    }
                    navController.navigate(newStartDestination) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Screen.UserList.route) {
            UserScreen(
                userViewModel = userViewModel,
                bluetoothSyncViewModel = bluetoothSyncViewModel,
                onAddUser = { navController.navigate(Screen.AddEditUser.createRoute(null)) },
                onEditUser = { user -> navController.navigate(Screen.AddEditUser.createRoute(user)) },
                navController = navController // Pass controller for navigation
            )
        }
        composable(
            route = Screen.AddEditUser.route,
            arguments = listOf(navArgument("user") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val userJson = backStackEntry.arguments?.getString("user")
            val user = Gson().fromJson(userJson, User::class.java)
            AddEditUserScreen(
                user = user,
                viewModel = userViewModel,
                onSave = {
                    if (user == null) {
                        userViewModel.addUser(it)
                    } else {
                        userViewModel.updateUser(it)
                    }
                    navController.popBackStack()
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Screen.FoodMenuScheduleList.route) {
            FoodMenuScheduleListScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(
            route = Screen.AddEditFoodMenuSchedule.route,
            arguments = listOf(navArgument("scheduleId") { type = NavType.IntType; defaultValue = -1 })
        ) { backStackEntry ->
            val scheduleId = backStackEntry.arguments?.getInt("scheduleId")
            AddEditFoodMenuScheduleScreen(navController = navController, viewModelFactory = viewModelFactory, scheduleId = scheduleId)
        }
        composable(Screen.FoodMenuMasterList.route) {
            FoodMenuMasterListScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(Screen.FoodMenuScheduleUpload.route) {
            FoodMenuScheduleUploadScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(Screen.DataManagement.route) {
            DataManagementScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(
            route = Screen.AddEditFoodMenuMaster.route,
            arguments = listOf(navArgument("foodMenu") { type = NavType.StringType; nullable = true })
        ) {
            AddEditFoodMenuMasterScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(Screen.ReviewsList.route) {
            DinerReviewScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(Screen.Analytics.route) {
            AnalyticsScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
        composable(Screen.BluetoothSync.route) {
            BluetoothSyncScreen(viewModel = bluetoothSyncViewModel, navController = navController)
        }
        composable(Screen.SlotSettings.route) {
            SlotSettingsScreen(navController = navController, viewModelFactory = viewModelFactory)
        }
    }
}
