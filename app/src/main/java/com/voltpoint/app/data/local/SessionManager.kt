package com.voltpoint.app.data.local

import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.domain.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.GeneralSecurityException
import java.security.ProviderException

class SessionManager(private val storage: SessionStorage) {

    private val lock = Any()
    @Volatile private var token: String? = null

    private val _state = MutableStateFlow<AuthState>(AuthState.Restoring)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    fun currentToken(): String? = token

    fun loadStoredToken(): String? = synchronized(lock) {
        storage.readToken().also { token = it }
    }

    fun startSession(newToken: String, user: User) = synchronized(lock) {
        try {
            storage.saveToken(newToken)
        } catch (_: GeneralSecurityException) {

            storage.clear()
        } catch (_: ProviderException) {
            storage.clear()
        }
        token = newToken
        _state.value = AuthState.SignedIn(user)
    }

    fun replaceToken(newToken: String, user: User) = startSession(newToken, user)

    fun updateUser(user: User) = synchronized(lock) {
        if (_state.value is AuthState.SignedIn) _state.value = AuthState.SignedIn(user)
    }

    fun setState(state: AuthState) {
        _state.value = state
    }

    fun invalidate(rejectedToken: String, reason: SignOutReason): Boolean = synchronized(lock) {
        if (token == null || token != rejectedToken) return false
        storage.clear()
        token = null
        _state.value = AuthState.SignedOut(reason)
        true
    }

    fun signOut(reason: SignOutReason? = null) = synchronized(lock) {
        storage.clear()
        token = null
        _state.value = AuthState.SignedOut(reason)
    }
}
