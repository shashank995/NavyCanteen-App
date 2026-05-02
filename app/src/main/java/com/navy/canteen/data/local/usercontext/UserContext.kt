package com.navy.canteen.data.local.usercontext

import com.google.gson.annotations.SerializedName
import com.navy.canteen.data.local.usermanagement.Role

data class UserContext(
    @SerializedName("logged_in_user_id")
    val loggedInUserId: Int? = null,
    @SerializedName("role")
    val role: Int? = null,
    @SerializedName("logged_in_login_name")
    val loggedInLoginName: String? = null,
    @SerializedName("logged_in_user_name")
    val loggedInUserName: String? = null
)
