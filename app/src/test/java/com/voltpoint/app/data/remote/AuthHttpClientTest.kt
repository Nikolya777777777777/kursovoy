package com.voltpoint.app.data.remote

import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.testutil.ApiTestEnvironment
import com.voltpoint.app.testutil.ApiTestEnvironment.Companion.errorJson
import com.voltpoint.app.testutil.ApiTestEnvironment.Companion.tokenJson
import com.voltpoint.app.testutil.ApiTestEnvironment.Companion.userJson
import com.voltpoint.app.testutil.TEST_USER
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthHttpClientTest {
    private val env = ApiTestEnvironment()

    @After
    fun tearDown() = env.shutdown()

    private fun signIn(token: String = "token-1") = env.sessionManager.startSession(token, TEST_USER)

    @Test
    fun `protected request carries bearer token and public request does not`() = runTest {
        signIn("secret-token")
        env.enqueue(200, userJson())
        safeApiCall { env.api.me() }
        assertEquals("Bearer secret-token", env.server.takeRequest().getHeader("Authorization"))

        env.enqueue(200, tokenJson())
        safeApiCall { env.api.login(com.voltpoint.app.data.remote.dto.LoginRequestDto("a@example.com", "password1")) }
        assertNull(env.server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `request body uses backend field names`() = runTest {
        signIn()
        env.enqueue(200, tokenJson())
        safeApiCall {
            env.api.changePassword(com.voltpoint.app.data.remote.dto.ChangePasswordRequestDto("old-pass-1", "new-pass-1"))
        }
        val request = env.server.takeRequest()
        assertEquals("/api/auth/change-password", request.path)
        assertEquals("""{"current_password":"old-pass-1","new_password":"new-pass-1"}""", request.body.readUtf8())
    }

    @Test
    fun `401 on protected request ends session`() = runTest {
        signIn()
        env.enqueue(401, errorJson("token_expired"))
        val result = safeApiCall { env.api.me() }
        assertEquals(AppResult.Failure(AppError.Unauthorized("token_expired")), result)
        assertEquals(AuthState.SignedOut(SignOutReason.SESSION_EXPIRED), env.sessionManager.state.value)
        assertNull(env.storage.readToken())
    }

    @Test
    fun `403 account_blocked on protected request ends session with reason`() = runTest {
        signIn()
        env.enqueue(403, errorJson("account_blocked"))
        assertEquals(AppResult.Failure(AppError.AccountBlocked), safeApiCall { env.api.me() })
        assertEquals(AuthState.SignedOut(SignOutReason.ACCOUNT_BLOCKED), env.sessionManager.state.value)
    }

    @Test
    fun `403 forbidden does not end session`() = runTest {
        signIn()
        env.enqueue(403, errorJson("forbidden"))
        assertEquals(AppResult.Failure(AppError.Forbidden("forbidden")), safeApiCall { env.api.me() })
        assertTrue(env.sessionManager.state.value is AuthState.SignedIn)
    }

    @Test
    fun `401 on login does not touch existing session`() = runTest {
        signIn("current-token")
        env.enqueue(401, errorJson("invalid_credentials"))
        val result = safeApiCall { env.api.login(com.voltpoint.app.data.remote.dto.LoginRequestDto("a@example.com", "bad-pass")) }
        assertEquals(AppResult.Failure(AppError.Unauthorized("invalid_credentials")), result)
        assertEquals("current-token", env.sessionManager.currentToken())
    }

    @Test
    fun `503 keeps session`() = runTest {
        signIn()
        env.enqueue(503, errorJson("service_unavailable"))
        assertEquals(AppResult.Failure(AppError.ServiceUnavailable), safeApiCall { env.api.me() })
        assertEquals("token-1", env.storage.readToken())
    }

    @Test
    fun `server not answering in time maps to Timeout`() = runTest {
        signIn()
        env.server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertEquals(AppResult.Failure(AppError.Timeout), safeApiCall { env.api.me() })
        assertEquals("token-1", env.storage.readToken())
    }

    @Test
    fun `unreachable server maps to NoConnection`() = runTest {
        signIn()
        env.shutdown()
        assertEquals(AppResult.Failure(AppError.NoConnection), safeApiCall { env.api.me() })
        assertEquals("token-1", env.storage.readToken())
    }

    @Test
    fun `unexpected json maps to UnexpectedResponse`() = runTest {
        signIn()
        env.enqueue(200, """{"unexpected":true}""")
        assertEquals(AppResult.Failure(AppError.UnexpectedResponse), safeApiCall { env.api.me() })
    }
}
