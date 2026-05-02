package com.navy.canteen.ui.usermanagement

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.components.ValidationMessage
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditUserScreen(
    user: User?,
    viewModel: UserViewModel,
    onSave: (User) -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val userContext by viewModel.userContext.collectAsState()
    val isEditMode = user != null
    var loginId by remember { mutableStateOf(user?.loginId ?: "") }
    var isLoginIdError by remember { mutableStateOf(false) }
    var loginIdErrorText by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf(user?.password ?: "") }
    var isPasswordError by remember { mutableStateOf(false) }
    var passwordErrorText by remember { mutableStateOf<String?>(null) }
    var validationMessage by remember { mutableStateOf("") }

    var passwordVisible by remember { mutableStateOf(false) }
    var userName by remember { mutableStateOf(user?.userName ?: "") }
    var isUserNameError by remember { mutableStateOf(false) }
    var userEmail by remember { mutableStateOf(user?.userEmail ?: "") }
    var isEmailError by remember { mutableStateOf(false) }
    var userEmailErrorText by remember { mutableStateOf<String?>(null) }
    var mobileNumber by remember { mutableStateOf(user?.mobileNumber ?: "") }
    var isMobileNumberError by remember { mutableStateOf(false) }
    var mobileNumberErrorText by remember { mutableStateOf<String?>(null) }
    var role by remember { mutableStateOf(user?.role?.let { Role.fromInt(it) } ?: Role.CHEF) }

    fun validate(): Boolean {
        val isEmailValid = userEmail.isBlank() || Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()
        isEmailError = !isEmailValid
        userEmailErrorText = if (!isEmailValid) "Invalid email address." else null
        
        val isMobileValid = mobileNumber.isBlank() || Patterns.PHONE.matcher(mobileNumber).matches()
        isMobileNumberError = !isMobileValid
        mobileNumberErrorText = if (!isMobileValid) "Invalid mobile number." else null

        if (role == Role.CHEF) {
            isUserNameError = userName.isBlank()
            isLoginIdError = false
            isPasswordError = false
            return !isUserNameError && !isEmailError && !isMobileNumberError
        } else {

            isUserNameError = false
            isLoginIdError = loginId.isBlank()
            if (isLoginIdError) {
                loginIdErrorText = "Login ID is required."
            }

            when {
                password.isBlank() -> {
                    isPasswordError = true
                    passwordErrorText = "Password is required."
                }
                password.length < 8 -> {
                    isPasswordError = true
                    passwordErrorText = "Password must be at least 8 characters."
                }
                !password.any { it.isDigit() } -> {
                    isPasswordError = true
                    passwordErrorText = "Password must contain a digit."
                }
                !password.any { it.isLowerCase() } -> {
                    isPasswordError = true
                    passwordErrorText = "Password must contain a lowercase letter."
                }
                !password.any { it.isUpperCase() } -> {
                    isPasswordError = true
                    passwordErrorText = "Password must contain an uppercase letter."
                }
                !password.any { !it.isLetterOrDigit() } -> {
                    isPasswordError = true
                    passwordErrorText = "Password must contain a special character."
                }
                else -> {
                    isPasswordError = false
                    passwordErrorText = null
                }
            }
            return !isLoginIdError && !isPasswordError && !isEmailError && !isMobileNumberError
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (user == null) "Add User" else "Edit User") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                RoleDropdown(
                    selectedRole = role, 
                    onRoleSelected = { role = it },
                    isSystemUser = user?.isSystemUser == true
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (role != Role.CHEF) {
                    OutlinedTextField(
                        value = loginId,
                        onValueChange = {
                            loginId = it
                            isLoginIdError = false
                        },
                        label = { Text("Login ID") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = isLoginIdError,
                        supportingText = { if (isLoginIdError && loginIdErrorText != null) Text(loginIdErrorText ?: "", color = MaterialTheme.colorScheme.error) },
                        shape = RoundedCornerShape(12.dp),
                        readOnly = isEditMode, // Make read-only in edit mode
                        enabled = !isEditMode // Disable in edit mode
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            isPasswordError = false
                        },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            val image = if (passwordVisible)
                                Icons.Filled.Visibility
                            else Icons.Filled.VisibilityOff

                            val description = if (passwordVisible) "Hide password" else "Show password"

                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = image, contentDescription = description)
                            }
                        },
                        isError = isPasswordError,
                        supportingText = { if (isPasswordError) Text(passwordErrorText ?: "", color = MaterialTheme.colorScheme.error) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                OutlinedTextField(
                    value = userName,
                    onValueChange = {
                        userName = it
                        if (role == Role.CHEF) isUserNameError = false
                    },
                    label = { Text(if (role == Role.CHEF) "Chef Name" else "User Name") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = isUserNameError,
                    supportingText = { if (isUserNameError) Text("Chef Name is required.", color = MaterialTheme.colorScheme.error) },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = userEmail,
                    onValueChange = { 
                        userEmail = it
                        isEmailError = false
                        userEmailErrorText = null
                    },
                    label = { Text("User Email") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = isEmailError,
                    supportingText = { if (isEmailError && userEmailErrorText != null) Text(userEmailErrorText ?: "", color = MaterialTheme.colorScheme.error) },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { 
                        mobileNumber = it 
                        isMobileNumberError = false
                        mobileNumberErrorText = null
                    },
                    label = { Text("Mobile Number") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = isMobileNumberError,
                    supportingText = { if (isMobileNumberError && mobileNumberErrorText != null) Text(mobileNumberErrorText ?: "", color = MaterialTheme.colorScheme.error) },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onCancel) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        if (validate()) {
                            scope.launch {
                                val isLoginDuplicate = role != Role.CHEF && viewModel.isLoginIdDuplicate(loginId, user?.id)
                                val isEmailDuplicate = userEmail.isNotBlank() && viewModel.isEmailDuplicate(userEmail, user?.id)
                                val isMobileDuplicate = mobileNumber.isNotBlank() && viewModel.isMobileNumberDuplicate(mobileNumber, user?.id)

                                when {
                                    isLoginDuplicate -> {
                                        isLoginIdError = true
                                        loginIdErrorText = "Login ID already exists."
                                        validationMessage = "Login ID already exists."
                                    }
                                    isEmailDuplicate -> {
                                        isEmailError = true
                                        userEmailErrorText = "Email already exists."
                                        validationMessage = "Email already exists."
                                    }
                                    isMobileDuplicate -> {
                                        isMobileNumberError = true
                                        mobileNumberErrorText = "Mobile number already exists."
                                        validationMessage = "Mobile number already exists."
                                    }
                                    else -> {
                                        val rowGuid = user?.rowGuid ?: UUID.randomUUID().toString()
                                        val finalLoginId = if (role == Role.CHEF) "" else loginId
                                        val finalPassword = if (role == Role.CHEF) userName else password
                                        if (role != Role.CHEF && userName.isBlank()) {
                                            userName = loginId
                                        }

                                        val newUser = user?.copy(
                                            loginId = finalLoginId,
                                            password = finalPassword,
                                            userName = userName,
                                            userEmail = userEmail,
                                            mobileNumber = mobileNumber,
                                            role = role.intValue,
                                            updatedBy = userContext.loggedInUserId,
                                            updatedOn = Date()
                                        ) ?: User(
                                            rowGuid = rowGuid,
                                            loginId = finalLoginId,
                                            password = finalPassword,
                                            userName = userName,
                                            userEmail = userEmail,
                                            mobileNumber = mobileNumber,
                                            createdBy = userContext.loggedInUserId,
                                            createdOn = Date(),
                                            updatedBy = userContext.loggedInUserId,
                                            updatedOn = Date(),
                                            role = role.intValue
                                        )
                                        onSave(newUser)
                                    }
                                }
                            }
                        }
                    }) {
                        Text("Submit")
                    }
                }
            }
            ValidationMessage(message = validationMessage, onDismiss = { validationMessage = "" })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleDropdown(selectedRole: Role, onRoleSelected: (Role) -> Unit, isSystemUser: Boolean) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = if (isSystemUser) false else !expanded },
    ) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            readOnly = true,
            value = selectedRole.displayName,
            onValueChange = {},
            label = { Text("Role") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            enabled = !isSystemUser
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Role.values().filter { it != Role.DINER }.forEach { role ->
                DropdownMenuItem(
                    text = { Text(role.displayName) },
                    onClick = {
                        onRoleSelected(role)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
