package com.navy.canteen.data.local.usermanagement

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rowGuid: String = UUID.randomUUID().toString(),
    val loginId: String,
    val password: String,
    val userName: String? = null,
    val userEmail: String? = null,
    val mobileNumber: String? = null,
    val createdBy: Int? = null,
    val createdOn: Date? = null,
    val updatedBy: Int? = null,
    val updatedOn: Date? = null,
    val role: Int, // Storing role as an Int
    val isSystemUser: Boolean = false,
    val isDeleted: Boolean = false
)
