package com.navy.canteen.data.local.usercontext

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_context")

class UserContextRepository(private val context: Context) {

    private val USER_CONTEXT_KEY = stringPreferencesKey("user_context")

    val userContext: Flow<UserContext> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map {
            val json = it[USER_CONTEXT_KEY]
            if (json != null) {
                try {
                    Gson().fromJson(json, UserContext::class.java)
                } catch (e: JsonSyntaxException) {
                    UserContext()
                }
            } else {
                UserContext()
            }
        }

    suspend fun updateUserContext(userContext: UserContext) {
        context.dataStore.edit {
            val json = Gson().toJson(userContext)
            it[USER_CONTEXT_KEY] = json
        }
    }
}