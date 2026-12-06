package com.voltpoint.app.domain.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {

    val authState: StateFlow<AuthState>

    suspend fun restoreSession()

    suspend fun login(email: String, password: String): AppResult<User>

    suspend fun register(name: String, email: String, password: String): AppResult<User>

    suspend fun updateName(name: String): AppResult<User>

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit>

    suspend fun logout()
}
