package com.voltpoint.app.data.remote

import com.voltpoint.app.core.ApiErrorCodes
import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.data.remote.dto.ErrorEnvelopeDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

fun parseErrorBody(body: String?, json: Json = NetworkJson): ErrorEnvelopeDto? {
    if (body.isNullOrBlank()) return null
    return try {
        json.decodeFromString(ErrorEnvelopeDto.serializer(), body)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

fun mapHttpError(status: Int, body: String?): AppError {
    val error = parseErrorBody(body)?.error
    val code = error?.code
    val message = error?.message
    return when (status) {
        400 -> AppError.BadRequest(code, message)
        401 -> AppError.Unauthorized(code)
        403 -> if (code == ApiErrorCodes.ACCOUNT_BLOCKED) AppError.AccountBlocked else AppError.Forbidden(code)
        404 -> AppError.NotFound
        409 -> AppError.Conflict(code, message)
        422 -> AppError.Validation(code, message)
        503 -> AppError.ServiceUnavailable
        in 500..599 -> AppError.Server(status)
        else -> AppError.UnexpectedResponse
    }
}

fun mapThrowable(throwable: Throwable): AppError = when (throwable) {
    is HttpException -> mapHttpError(throwable.code(), throwable.response()?.errorBody()?.use { it.string() })
    is SocketTimeoutException -> AppError.Timeout
    is InterruptedIOException -> AppError.Timeout  
    is SerializationException -> AppError.UnexpectedResponse
    is IOException -> AppError.NoConnection  
    is IllegalArgumentException -> AppError.UnexpectedResponse
    else -> AppError.UnexpectedResponse
}

suspend fun <T> safeApiCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    AppResult.Failure(mapThrowable(e))
}
