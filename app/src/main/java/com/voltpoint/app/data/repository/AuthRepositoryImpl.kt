package com.voltpoint.app.data.repository

import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.validation.AuthValidation
import com.voltpoint.app.data.local.SessionManager
import com.voltpoint.app.data.remote.api.AuthApi
import com.voltpoint.app.data.remote.dto.ChangePasswordRequestDto
import com.voltpoint.app.data.remote.dto.LoginRequestDto
import com.voltpoint.app.data.remote.dto.ProfileUpdateDto
import com.voltpoint.app.data.remote.dto.RegisterRequestDto
import com.voltpoint.app.data.remote.dto.TokenResponseDto
import com.voltpoint.app.data.remote.dto.UserDto
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class AuthRepositoryImpl(
    private val api: AuthApi,
    private val sessionManager: SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AuthRepository {

    override val authState: StateFlow<AuthState> = sessionManager.state

    override suspend fun restoreSession() = withContext(ioDispatcher) {
        sessionManager.setState(AuthState.Restoring)
        if (sessionManager.loadStoredToken() == null) {
            sessionManager.setState(AuthState.SignedOut())
            return@withContext
        }
        when (val result = safeApiCall { api.me() }.toDomainUser()) {
            is AppResult.Success -> sessionManager.updateUserAfterRestore(result.value)
            is AppResult.Failure -> handleRestoreFailure(result.error)
        }
    }

    private fun handleRestoreFailure(error: AppError) {
        when (error) {
            is AppError.Unauthorized -> sessionManager.signOut(SignOutReason.SESSION_EXPIRED)
            AppError.AccountBlocked -> sessionManager.signOut(SignOutReason.ACCOUNT_BLOCKED)

             
            else -> sessionManager.setState(AuthState.Unreachable(error))
        }
    }

    override suspend fun login(email: String, password: String): AppResult<User> = withContext(ioDispatcher) {
        val body = LoginRequestDto(email = AuthValidation.normalizeEmail(email), password = password)
        safeApiCall { api.login(body) }.startSessionOnSuccess()
    }

    override suspend fun register(name: String, email: String, password: String): AppResult<User> =
        withContext(ioDispatcher) {
            val body = RegisterRequestDto(
                name = AuthValidation.cleanName(name),
                email = AuthValidation.normalizeEmail(email),
                password = password,
            )
            safeApiCall { api.register(body) }.startSessionOnSuccess()
        }

    override suspend fun updateName(name: String): AppResult<User> = withContext(ioDispatcher) {
        val result = safeApiCall { api.updateMe(ProfileUpdateDto(AuthValidation.cleanName(name))) }.toDomainUser()
        if (result is AppResult.Success) sessionManager.updateUser(result.value)
        result
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> =
        withContext(ioDispatcher) {
            val body = ChangePasswordRequestDto(currentPassword = currentPassword, newPassword = newPassword)
            when (val result = safeApiCall { api.changePassword(body) }) {
                is AppResult.Failure -> result
                is AppResult.Success -> {
                    val user = result.value.user.toDomain()
                        ?: return@withContext AppResult.Failure(AppError.UnexpectedResponse)

                    sessionManager.replaceToken(result.value.accessToken, user)
                    AppResult.Success(Unit)
                }
            }
        }

    override suspend fun logout() = withContext(ioDispatcher) {
        sessionManager.signOut()
    }

    private fun AppResult<TokenResponseDto>.startSessionOnSuccess(): AppResult<User> = when (this) {
        is AppResult.Failure -> this
        is AppResult.Success -> {
            val user = value.user.toDomain()
            if (user == null || value.accessToken.isBlank()) {
                AppResult.Failure(AppError.UnexpectedResponse)
            } else {
                sessionManager.startSession(value.accessToken, user)
                AppResult.Success(user)
            }
        }
    }

    private fun SessionManager.updateUserAfterRestore(user: User) = setState(AuthState.SignedIn(user))
}

internal fun UserDto.toDomain(): User? {
    val role = UserRole.fromApi(role) ?: return null
    return User(id = id, name = name, email = email, role = role, isActive = isActive)
}

internal fun AppResult<UserDto>.toDomainUser(): AppResult<User> = when (this) {
    is AppResult.Failure -> this
    is AppResult.Success -> value.toDomain()?.let { AppResult.Success(it) }
        ?: AppResult.Failure(AppError.UnexpectedResponse)
}
