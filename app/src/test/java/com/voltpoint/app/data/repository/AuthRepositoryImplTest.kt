package com.voltpoint.app.data.repository

import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.testutil.ApiTestEnvironment
import com.voltpoint.app.testutil.ApiTestEnvironment.Companion.errorJson
import com.voltpoint.app.testutil.ApiTestEnvironment.Companion.tokenJson
import com.voltpoint.app.testutil.ApiTestEnvironment.Companion.userJson
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryImplTest {
    private val env = ApiTestEnvironment()
    private val repo = env.repository

    @After
    fun tearDown() = env.shutdown()

    @Test
    fun `login stores encrypted token and signs in with role from server`() = runTest {
        env.enqueue(200, tokenJson(token = "token-abc", role = "ADMIN"))
        val result = repo.login("  Admin@Example.com ", "password1")

        assertTrue(result is AppResult.Success)
        assertEquals(UserRole.ADMIN, (repo.authState.value as AuthState.SignedIn).user.role)
        assertEquals("token-abc", env.storage.readToken())
        assertFalse("токен не повинен зберігатися відкритим текстом", env.store.values.values.any { "token-abc" in it })
        assertEquals("""{"email":"admin@example.com","password":"password1"}""", env.server.takeRequest().body.readUtf8())
    }

    @Test
    fun `failed login keeps user signed out`() = runTest {
        env.sessionManager.setState(AuthState.SignedOut())
        env.enqueue(401, errorJson("invalid_credentials"))
        assertEquals(AppResult.Failure(AppError.Unauthorized("invalid_credentials")), repo.login("a@example.com", "x"))
        assertEquals(AuthState.SignedOut(), repo.authState.value)
        assertNull(env.storage.readToken())
    }

    @Test
    fun `register signs in new user`() = runTest {
        env.enqueue(201, tokenJson(token = "new-token", name = "Нова"))
        val result = repo.register("  Нова  ", "new@example.com", "password1")
        assertTrue(result is AppResult.Success)
        assertEquals("new-token", env.storage.readToken())
        assertEquals("""{"name":"Нова","email":"new@example.com","password":"password1"}""",
            env.server.takeRequest().body.readUtf8())
    }

    @Test
    fun `register with taken email returns conflict`() = runTest {
        env.enqueue(409, errorJson("email_taken"))
        assertEquals(
            AppResult.Failure(AppError.Conflict("email_taken", "Повідомлення сервера")),
            repo.register("Олена", "olena@example.com", "password1"),
        )
    }

    @Test
    fun `restore without stored token signs out`() = runTest {
        repo.restoreSession()
        assertEquals(AuthState.SignedOut(), repo.authState.value)
        assertEquals(0, env.server.requestCount)
    }

    @Test
    fun `restore with valid token checks me and signs in`() = runTest {
        env.storage.saveToken("stored-token")
        env.enqueue(200, userJson(role = "USER"))
        repo.restoreSession()
        assertEquals(UserRole.USER, (repo.authState.value as AuthState.SignedIn).user.role)
        val request = env.server.takeRequest()
        assertEquals("/api/auth/me", request.path)
        assertEquals("Bearer stored-token", request.getHeader("Authorization"))
    }

    @Test
    fun `restore with expired or revoked token clears session`() = runTest {
        env.storage.saveToken("stored-token")
        env.enqueue(401, errorJson("token_revoked"))
        repo.restoreSession()
        assertEquals(AuthState.SignedOut(SignOutReason.SESSION_EXPIRED), repo.authState.value)
        assertNull(env.storage.readToken())
    }

    @Test
    fun `restore of blocked account clears session with reason`() = runTest {
        env.storage.saveToken("stored-token")
        env.enqueue(403, errorJson("account_blocked"))
        repo.restoreSession()
        assertEquals(AuthState.SignedOut(SignOutReason.ACCOUNT_BLOCKED), repo.authState.value)
        assertNull(env.storage.readToken())
    }

    @Test
    fun `restore during 503 keeps token and allows retry`() = runTest {
        env.storage.saveToken("stored-token")
        env.enqueue(503, errorJson("service_unavailable"))
        repo.restoreSession()
        assertEquals(AuthState.Unreachable(AppError.ServiceUnavailable), repo.authState.value)
        assertEquals("stored-token", env.storage.readToken())

        env.enqueue(200, userJson())
        repo.restoreSession()  
        assertTrue(repo.authState.value is AuthState.SignedIn)
    }

    @Test
    fun `restore without network keeps token`() = runTest {
        env.storage.saveToken("stored-token")
        env.shutdown()
        repo.restoreSession()
        assertEquals(AuthState.Unreachable(AppError.NoConnection), repo.authState.value)
        assertEquals("stored-token", env.storage.readToken())
    }

    @Test
    fun `unknown role from server is not accepted`() = runTest {
        env.enqueue(200, tokenJson(role = "SUPERUSER"))
        assertEquals(AppResult.Failure(AppError.UnexpectedResponse), repo.login("a@example.com", "password1"))
        assertNull(env.storage.readToken())
    }

    @Test
    fun `update name refreshes signed in user`() = runTest {
        env.enqueue(200, tokenJson())
        repo.login("olena@example.com", "password1")
        env.server.takeRequest()
        env.enqueue(200, userJson(name = "Олена Коваль"))

        val result = repo.updateName("  Олена   Коваль ")
        assertEquals("Олена Коваль", (result as AppResult.Success).value.name)
        assertEquals("Олена Коваль", (repo.authState.value as AuthState.SignedIn).user.name)
        assertEquals("""{"name":"Олена Коваль"}""", env.server.takeRequest().body.readUtf8())
    }

    @Test
    fun `change password replaces stored token`() = runTest {
        env.enqueue(200, tokenJson(token = "old-token"))
        repo.login("olena@example.com", "password1")
        env.enqueue(200, tokenJson(token = "new-token"))

        assertEquals(AppResult.Success(Unit), repo.changePassword("password1", "password2"))
        assertEquals("new-token", env.storage.readToken())
        assertEquals("new-token", env.sessionManager.currentToken())
    }

    @Test
    fun `wrong current password keeps old token`() = runTest {
        env.enqueue(200, tokenJson(token = "old-token"))
        repo.login("olena@example.com", "password1")
        env.enqueue(400, errorJson("invalid_current_password"))

        val result = repo.changePassword("wrong", "password2")
        assertEquals(AppResult.Failure(AppError.BadRequest("invalid_current_password", "Повідомлення сервера")), result)
        assertEquals("old-token", env.storage.readToken())
    }

    @Test
    fun `logout clears local session`() = runTest {
        env.enqueue(200, tokenJson())
        repo.login("olena@example.com", "password1")
        repo.logout()
        assertEquals(AuthState.SignedOut(), repo.authState.value)
        assertNull(env.storage.readToken())
        assertNull(env.sessionManager.currentToken())
    }
}
