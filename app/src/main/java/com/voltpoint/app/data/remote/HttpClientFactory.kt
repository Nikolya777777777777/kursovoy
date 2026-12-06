package com.voltpoint.app.data.remote

import android.util.Log
import com.voltpoint.app.core.AppConfig
import com.voltpoint.app.data.local.SessionManager
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import java.io.IOException

object HttpClientFactory {

    fun createOkHttpClient(
        sessionManager: SessionManager,
        enableRequestLog: Boolean = AppConfig.isDebug,
        connectTimeoutSeconds: Long = AppConfig.CONNECT_TIMEOUT_SECONDS,
        readTimeoutSeconds: Long = AppConfig.READ_TIMEOUT_SECONDS,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
        .writeTimeout(AppConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(sessionManager))
        .apply { if (enableRequestLog) addInterceptor(SafeRequestLogger()) }
        .build()

    fun createRetrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
        .build()
}

private class SafeRequestLogger : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        val started = System.nanoTime()
        try {
            val response = chain.proceed(request)
            val ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
            Log.d(TAG, "${request.method} ${request.url.encodedPath} -> ${response.code} (${ms} ms)")
            return response
        } catch (error: IOException) {
            val ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)

            Log.w(TAG, "${request.method} ${request.url.encodedPath} -> ${error.javaClass.simpleName} (${ms} ms)")
            throw error
        }
    }

    private companion object {
        const val TAG = "VoltPointHttp"
    }
}
