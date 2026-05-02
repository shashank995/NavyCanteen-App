package com.navy.canteen.data.local.usermanagement

import kotlinx.coroutines.flow.Flow

class UserRepository(private val userDao: UserDao) {

    fun getUsers(): Flow<List<User>> = userDao.getUsers()

    fun getUserById(id: Int): Flow<User?> = userDao.getUserById(id)

    suspend fun getUserByLoginId(loginId: String): User? = userDao.getUserByLoginId(loginId)

    suspend fun getUserByUserName(userName: String): User? = userDao.getUserByUserName(userName)

    suspend fun getUserByEmail(email: String): User? = userDao.getUserByEmail(email)

    suspend fun getUserByMobileNumber(mobileNumber: String): User? = userDao.getUserByMobileNumber(mobileNumber)

    suspend fun insertUser(user: User) {
        userDao.insertUser(user)
    }

    suspend fun updateUser(user: User) {
        userDao.updateUser(user)
    }

    suspend fun deleteUser(userId: Int) {
        userDao.deleteUser(userId)
    }
}
