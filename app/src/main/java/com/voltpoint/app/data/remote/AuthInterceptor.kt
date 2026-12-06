package com.voltpoint.app.data.remote

import com.voltpoint.app.core.ApiErrorCodes
import com.voltpoint.app.data.local.SessionManager
import com.voltpoint.app.data.remote.api.PublicEndpoint
import com.voltpoint.app.domain.model.SignOutReason
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.Invocation

class AuthInterceptor(private val sessionManager: SessionManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val isPublic = request.tag(Invocation::class.java)?.method()
            ?.isAnnotationPresent(PublicEndpoint::class.java) == true
        val token = if (isPublic) null else sessionManager.currentToken()

        val response = chain.proceed(
            if (token != null) request.newBuilder().header(HEADER, "Bearer $token").build() else request
        )
        if (token == null) return response

        when (response.code) {
            401 -> sessionManager.invalidate(token, SignOutReason.SESSION_EXPIRED)
            403 -> if (errorCodeOf(response) == ApiErrorCodes.ACCOUNT_BLOCKED) {
                sessionManager.invalidate(token, SignOutReason.ACCOUNT_BLOCKED)
            }
        }
        return response
    }

    private fun errorCodeOf(response: Response): String? =
        parseErrorBody(response.peekBody(MAX_ERROR_BODY_BYTES).string())?.error?.code

    private companion object {
        const val HEADER = "Authorization"
        const val MAX_ERROR_BODY_BYTES = 16L * 1024
    }
}
