package com.navy.canteen.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContext
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.ui.navigation.Screen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

abstract class BaseViewModel(
    protected val userContextRepository: UserContextRepository,
    protected val syncRepository: SyncRepository? = null
) : ViewModel() {

    val userContext: StateFlow<UserContext> = userContextRepository.userContext
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserContext()
        )

    val pendingSyncCount: StateFlow<Int> = if (syncRepository != null) {
        syncRepository.getTotalPendingRequests()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0
            )
    } else {
        kotlinx.coroutines.flow.MutableStateFlow(0)
    }

    fun logout(navController: NavController) {
        viewModelScope.launch {
            userContextRepository.updateUserContext(UserContext())
            navController.navigate(Screen.RoleSelection.route) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = true
                }
            }
        }
    }
}