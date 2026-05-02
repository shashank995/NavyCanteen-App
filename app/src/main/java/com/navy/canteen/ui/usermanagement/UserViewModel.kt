package com.navy.canteen.ui.usermanagement

import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.sync.SyncEvent
import com.navy.canteen.data.local.sync.SyncEventBus
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContext
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.BaseViewModel
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

class UserViewModel(
    private val userRepository: UserRepository,
    private val foodMenuScheduleRepository: FoodMenuScheduleRepository,
    userContextRepository: UserContextRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedRoles = MutableStateFlow<Set<Role>>(emptySet())
    val selectedRoles = _selectedRoles.asStateFlow()

    private val _users = userRepository.getUsers()

    private val _deleteResultMessage = MutableSharedFlow<String>()
    val deleteResultMessage = _deleteResultMessage.asSharedFlow()

    val users: StateFlow<List<User>> = combine(_users, _searchQuery, _selectedRoles) { users, query, roles ->
        val trimmedQuery = query.trim()
        users.filter { user ->
            val roleMatches = roles.isEmpty() || roles.contains(Role.fromInt(user.role))
            val queryMatches = if (trimmedQuery.isBlank()) {
                true
            } else {
                user.loginId.contains(trimmedQuery, ignoreCase = true) ||
                        (user.userName?.contains(trimmedQuery, ignoreCase = true) ?: false)
            }
            roleMatches && queryMatches
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onRoleSelected(role: Role, isSelected: Boolean) {
        val currentRoles = _selectedRoles.value.toMutableSet()
        if (isSelected) {
            currentRoles.add(role)
        } else {
            currentRoles.remove(role)
        }
        _selectedRoles.value = currentRoles
    }

    fun setRole(role: Role) {
        viewModelScope.launch {
            super.userContextRepository.updateUserContext(
                UserContext(
                    loggedInUserId = null, // No user is logged in for dinner review
                    role = role.intValue,
                    loggedInLoginName = null,
                    loggedInUserName = null
                )
            )
        }
    }

    suspend fun login(loginId: String, password: String, role: Role): Boolean {
        val user = userRepository.getUserByLoginId(loginId)
        val isValid = user != null && user.password == password && Role.fromInt(user.role) == role
        if (isValid) {
            super.userContextRepository.updateUserContext(
                UserContext(
                    loggedInUserId = user!!.id,
                    role = user.role,
                    loggedInLoginName = user.loginId,
                    loggedInUserName = user.userName
                )
            )
        }
        return isValid
    }

    suspend fun isLoginIdDuplicate(loginId: String, userId: Int?): Boolean {
        val existingUser = userRepository.getUserByLoginId(loginId)
        return existingUser != null && existingUser.id != userId
    }

    suspend fun isEmailDuplicate(email: String, userId: Int?): Boolean {
        val existingUser = userRepository.getUserByEmail(email)
        return existingUser != null && existingUser.id != userId
    }

    suspend fun isMobileNumberDuplicate(mobileNumber: String, userId: Int?): Boolean {
        val existingUser = userRepository.getUserByMobileNumber(mobileNumber)
        return existingUser != null && existingUser.id != userId
    }

    fun addUser(user: User) {
        viewModelScope.launch {
            userRepository.insertUser(user)
            SyncEventBus.postEvent(SyncEvent.UserUpserted(user))
        }
    }

    fun updateUser(user: User) {
        viewModelScope.launch {
            userRepository.updateUser(user)
            SyncEventBus.postEvent(SyncEvent.UserUpserted(user))
        }
    }

    fun deleteUser(user: User) {
        viewModelScope.launch {
            if (user.isSystemUser) {
                val roleName = Role.fromInt(user.role).displayName
                _deleteResultMessage.emit("$roleName system login cannot be deleted.")
                return@launch
            }

            // Check if user is a chef and has scheduled menus
            if (Role.fromInt(user.role) == Role.CHEF) {
                val toDate = Calendar.getInstance().apply { add(Calendar.YEAR, 100) }.time.withoutTimeUTC()
                val fromDate = Calendar.getInstance().apply { add(Calendar.YEAR, -100) }.time.withoutTimeUTC()
                val schedules = foodMenuScheduleRepository.getSchedules(fromDate = fromDate, toDate = toDate, chefId = user.id, menuSlot = null)
                if (schedules.isNotEmpty()) {
                    _deleteResultMessage.emit("This chef is assigned to a food menu schedule and cannot be deleted.")
                    return@launch
                }
            }

            val deletedUser = user.copy(isDeleted = true)
            userRepository.updateUser(deletedUser)
            SyncEventBus.postEvent(SyncEvent.UserUpserted(deletedUser))
            _deleteResultMessage.emit("User deleted successfully.")
        }
    }
}
