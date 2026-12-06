package com.voltpoint.app.testutil

import com.voltpoint.app.data.local.SessionManager
import com.voltpoint.app.data.local.SessionStorage
import com.voltpoint.app.data.remote.HttpClientFactory
import com.voltpoint.app.data.remote.api.AuthApi
import com.voltpoint.app.data.repository.AuthRepositoryImpl
import kotlinx.coroutines.Dispatchers
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class ApiTestEnvironment {
    val server = MockWebServer().apply { start() }
    val store = InMemoryKeyValueStore()
    val storage = SessionStorage(store, FakeTokenCipher())
    val sessionManager = SessionManager(storage)
    private val client = HttpClientFactory.createOkHttpClient(
        sessionManager,
        enableRequestLog = false,
        connectTimeoutSeconds = 2,
        readTimeoutSeconds = 1,
    )
    val api: AuthApi = HttpClientFactory.createRetrofit(server.url("/").toString(), client).create(AuthApi::class.java)
    val repository = AuthRepositoryImpl(api, sessionManager, Dispatchers.IO)

    fun enqueue(code: Int, body: String) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    fun shutdown() = server.shutdown()

    companion object {
        fun userJson(id: Int = 7, name: String = "Олена", role: String = "USER") =
            """{"id":$id,"name":"$name","email":"olena@example.com","role":"$role","is_active":true,"created_at":"2026-11-26T12:00:00Z"}"""

        fun tokenJson(token: String = "token-1", role: String = "USER", name: String = "Олена") =
            """{"access_token":"$token","token_type":"bearer","expires_in":3600,"expires_at":"2026-11-26T13:00:00Z","user":${userJson(role = role, name = name)}}"""

        fun errorJson(code: String, message: String = "Повідомлення сервера") =
            """{"error":{"code":"$code","message":"$message"}}"""
    }
}
