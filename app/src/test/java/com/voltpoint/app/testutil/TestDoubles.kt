package com.voltpoint.app.testutil

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.data.local.KeyValueStore
import com.voltpoint.app.data.local.TokenCipher
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.domain.repository.AuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import javax.crypto.AEADBadTagException

val TEST_USER = User(id = 7, name = "Олена", email = "olena@example.com", role = UserRole.USER, isActive = true)
val TEST_ADMIN = User(id = 1, name = "Адмін", email = "admin@example.com", role = UserRole.ADMIN, isActive = true)

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

class InMemoryKeyValueStore : KeyValueStore {
    val values = mutableMapOf<String, String>()
    override fun getString(key: String): String? = values[key]
    override fun putString(key: String, value: String) { values[key] = value }
    override fun remove(key: String) { values.remove(key) }
}

class FakeTokenCipher : TokenCipher {
    override fun encrypt(plain: ByteArray): ByteArray = MAGIC + plain.map { (it.toInt() xor 0x5A).toByte() }

    override fun decrypt(data: ByteArray): ByteArray {
        if (data.size < MAGIC.size || !data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) throw AEADBadTagException()
        return data.copyOfRange(MAGIC.size, data.size).map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
    }

    private companion object {
        val MAGIC = byteArrayOf(0x56, 0x50, 0x01)
    }
}

class FakeAuthRepository(initial: AuthState = AuthState.SignedOut()) : AuthRepository {
    val state = MutableStateFlow(initial)
    override val authState: StateFlow<AuthState> = state

    var loginResult: AppResult<User> = AppResult.Success(TEST_USER)
    var registerResult: AppResult<User> = AppResult.Success(TEST_USER)
    var updateNameResult: AppResult<User>? = null
    var changePasswordResult: AppResult<Unit> = AppResult.Success(Unit)
    var restoreState: AuthState = AuthState.SignedOut()

    var gate: CompletableDeferred<Unit>? = null

    val loginCalls = mutableListOf<Pair<String, String>>()
    val registerCalls = mutableListOf<Triple<String, String, String>>()
    val updateNameCalls = mutableListOf<String>()
    val changePasswordCalls = mutableListOf<Pair<String, String>>()
    var restoreCalls = 0
    var logoutCalls = 0

    override suspend fun restoreSession() {
        restoreCalls++
        gate?.await()
        state.value = restoreState
    }

    override suspend fun login(email: String, password: String): AppResult<User> {
        loginCalls += email to password
        gate?.await()
        return loginResult.also { if (it is AppResult.Success) state.value = AuthState.SignedIn(it.value) }
    }

    override suspend fun register(name: String, email: String, password: String): AppResult<User> {
        registerCalls += Triple(name, email, password)
        gate?.await()
        return registerResult.also { if (it is AppResult.Success) state.value = AuthState.SignedIn(it.value) }
    }

    override suspend fun updateName(name: String): AppResult<User> {
        updateNameCalls += name
        gate?.await()
        val result = updateNameResult ?: run {
            val current = (state.value as AuthState.SignedIn).user
            AppResult.Success(current.copy(name = name.trim()))
        }
        if (result is AppResult.Success) state.value = AuthState.SignedIn(result.value)
        return result
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> {
        changePasswordCalls += currentPassword to newPassword
        gate?.await()
        return changePasswordResult
    }

    override suspend fun logout() {
        logoutCalls++
        state.value = AuthState.SignedOut()
    }
}
