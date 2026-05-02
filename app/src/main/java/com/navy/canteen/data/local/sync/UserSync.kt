package com.navy.canteen.data.local.sync

import java.util.Date

data class UserSync(
    val rowGuid: String,
    val loginId: String,
    val password: String,
    val userName: String?,
    val userEmail: String?,
    val mobileNumber: String?,
    val createdByLoginId: String, // User rowGuid
    val createdOn: Date?,
    val updatedByLoginId: String, // User rowGuid
    val updatedOn: Date? = null,
    val role: Int,
    val isSystemUser: Boolean = false,
    val isDeleted: Boolean = false
)
