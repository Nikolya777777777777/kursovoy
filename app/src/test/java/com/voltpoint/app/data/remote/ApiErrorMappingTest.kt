package com.voltpoint.app.data.remote

import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.isTransient
import com.voltpoint.app.core.toUserMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ApiErrorMappingTest {

    private fun body(code: String, message: String = "msg") = """{"error":{"code":"$code","message":"$message"}}"""

    @Test
    fun `401 codes are mapped and explained in Ukrainian`() {
        val invalid = mapHttpError(401, body("invalid_credentials"))
        assertEquals(AppError.Unauthorized("invalid_credentials"), invalid)
        assertEquals("Неправильний email або пароль.", invalid.toUserMessage())
        listOf("token_expired", "token_revoked", "invalid_token", "not_authenticated").forEach {
            assertEquals("Сесія завершилась. Увійдіть знову.", mapHttpError(401, body(it)).toUserMessage())
        }
    }

    @Test
    fun `403 distinguishes blocked account from missing permissions`() {
        assertEquals(AppError.AccountBlocked, mapHttpError(403, body("account_blocked")))
        assertEquals(AppError.Forbidden("forbidden"), mapHttpError(403, body("forbidden")))
        assertEquals("Недостатньо прав для цієї операції.", mapHttpError(403, body("forbidden")).toUserMessage())
    }

    @Test
    fun `409 422 400 and 503 are mapped`() {
        assertEquals(
            "Користувач із таким email уже зареєстрований.",
            mapHttpError(409, body("email_taken")).toUserMessage(),
        )
        assertEquals("Перевірте правильність введених даних.", mapHttpError(422, body("validation_error")).toUserMessage())
        assertEquals(
            "Новий пароль має відрізнятися від поточного.",
            mapHttpError(422, body("password_unchanged")).toUserMessage(),
        )
        assertEquals("Поточний пароль неправильний.", mapHttpError(400, body("invalid_current_password")).toUserMessage())
        assertEquals(AppError.ServiceUnavailable, mapHttpError(503, body("service_unavailable")))
        assertEquals("Сервіс тимчасово недоступний. Спробуйте пізніше.", AppError.ServiceUnavailable.toUserMessage())
        assertEquals(AppError.Server(500), mapHttpError(500, "Internal Server Error"))
    }

    @Test
    fun `unknown conflict code falls back to server message`() {
        assertEquals("Слот уже зайнятий", mapHttpError(409, body("slot_taken", "Слот уже зайнятий")).toUserMessage())
    }

    @Test
    fun `non JSON or empty error body does not crash`() {
        assertNull(parseErrorBody("<html>Bad Gateway</html>"))
        assertNull(parseErrorBody(""))
        assertEquals(AppError.Unauthorized(null), mapHttpError(401, null))
        assertEquals(AppError.Server(502), mapHttpError(502, "<html>Bad Gateway</html>"))
    }

    @Test
    fun `network exceptions are mapped`() {
        assertEquals(AppError.NoConnection, mapThrowable(ConnectException("refused")))
        assertEquals(AppError.NoConnection, mapThrowable(UnknownHostException("10.0.2.2")))
        assertEquals(AppError.Timeout, mapThrowable(SocketTimeoutException("timeout")))
    }

    @Test
    fun `transient errors keep the session`() {
        assertTrue(AppError.NoConnection.isTransient)
        assertTrue(AppError.Timeout.isTransient)
        assertTrue(AppError.ServiceUnavailable.isTransient)
        assertTrue(AppError.Server(500).isTransient)
        assertFalse(AppError.Unauthorized("token_expired").isTransient)
        assertFalse(AppError.AccountBlocked.isTransient)
    }
}
