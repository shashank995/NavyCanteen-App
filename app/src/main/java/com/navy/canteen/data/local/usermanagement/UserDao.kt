package com.navy.canteen.data.local.usermanagement

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE isDeleted = 0 ORDER BY userName ASC")
    fun getUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id AND isDeleted = 0 LIMIT 1")
    fun getUserById(id: Int): Flow<User?>

    @Query("SELECT * FROM users WHERE rowGuid = :guid LIMIT 1")
    suspend fun getUserByGuid(guid: String): User?

    @Query("SELECT * FROM users WHERE loginId = :loginId AND isDeleted = 0 LIMIT 1")
    suspend fun getUserByLoginId(loginId: String): User?

    @Query("SELECT * FROM users WHERE LOWER(userName) = LOWER(:userName) AND isDeleted = 0 LIMIT 1")
    suspend fun getUserByUserName(userName: String): User?

    @Query("SELECT * FROM users WHERE userEmail = :email AND isDeleted = 0 LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE mobileNumber = :mobileNumber AND isDeleted = 0 LIMIT 1")
    suspend fun getUserByMobileNumber(mobileNumber: String): User?

    @Update
    suspend fun updateUser(user: User)

    @Query("UPDATE users SET isDeleted = 1 WHERE id = :userId")
    suspend fun deleteUser(userId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<User>)

    @Query("SELECT * FROM users WHERE role = :role AND isDeleted = 0")
    fun getUsersByRole(role: Int): Flow<List<User>>

    @Transaction
    suspend fun upsert(user: User) {
        val existingUser = getUserByGuid(user.rowGuid.toString())
        if (existingUser != null) {
            updateUser(user.copy(id = existingUser.id))
        } else {
            insertUser(user)
        }
    }
}
