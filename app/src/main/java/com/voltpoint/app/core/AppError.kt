package com.voltpoint.app.core

object ApiErrorCodes {
    const val INVALID_CREDENTIALS = "invalid_credentials"
    const val NOT_AUTHENTICATED = "not_authenticated"
    const val TOKEN_EXPIRED = "token_expired"
    const val TOKEN_REVOKED = "token_revoked"
    const val INVALID_TOKEN = "invalid_token"
    const val ACCOUNT_BLOCKED = "account_blocked"
    const val FORBIDDEN = "forbidden"
    const val EMAIL_TAKEN = "email_taken"
    const val INVALID_CURRENT_PASSWORD = "invalid_current_password"
    const val PASSWORD_UNCHANGED = "password_unchanged"
    const val VALIDATION_ERROR = "validation_error"
}

sealed interface AppError {

    data object NoConnection : AppError

    data object Timeout : AppError

    data class BadRequest(val code: String?, val serverMessage: String?) : AppError

    data class Unauthorized(val code: String?) : AppError

    data object AccountBlocked : AppError

    data class Forbidden(val code: String?) : AppError

    data object NotFound : AppError

    data class Conflict(val code: String?, val serverMessage: String?) : AppError

    data class Validation(val code: String?, val serverMessage: String?) : AppError

    data object ServiceUnavailable : AppError

    data class Server(val status: Int) : AppError

    data object UnexpectedResponse : AppError
}

val AppError.isTransient: Boolean
    get() = this is AppError.NoConnection || this is AppError.Timeout ||
        this is AppError.ServiceUnavailable || this is AppError.Server

fun AppError.toUserMessage(): String = when (this) {
    AppError.NoConnection -> "Немає з'єднання з сервером. Перевірте підключення до мережі та спробуйте ще раз."
    AppError.Timeout -> "Сервер не відповідає. Спробуйте ще раз."
    is AppError.BadRequest -> when (code) {
        ApiErrorCodes.INVALID_CURRENT_PASSWORD -> "Поточний пароль неправильний."
        else -> serverMessage.orFallback("Некоректний запит.")
    }
    is AppError.Unauthorized -> when (code) {
        ApiErrorCodes.INVALID_CREDENTIALS -> "Неправильний email або пароль."
        else -> "Сесія завершилась. Увійдіть знову."
    }
    AppError.AccountBlocked -> "Обліковий запис заблоковано. Зверніться до адміністратора."
    is AppError.Forbidden -> "Недостатньо прав для цієї операції."
    AppError.NotFound -> "Дані не знайдено."
    is AppError.Conflict -> when (code) {
        ApiErrorCodes.EMAIL_TAKEN -> "Користувач із таким email уже зареєстрований."
        else -> serverMessage.orFallback("Операцію не виконано через конфлікт даних. Оновіть дані та спробуйте ще раз.")
    }
    is AppError.Validation -> when (code) {
        ApiErrorCodes.PASSWORD_UNCHANGED -> "Новий пароль має відрізнятися від поточного."
        ApiErrorCodes.VALIDATION_ERROR, null -> "Перевірте правильність введених даних."
        else -> serverMessage.orFallback("Перевірте правильність введених даних.")
    }
    AppError.ServiceUnavailable -> "Сервіс тимчасово недоступний. Спробуйте пізніше."
    is AppError.Server -> "Помилка сервера. Спробуйте пізніше."
    AppError.UnexpectedResponse -> "Не вдалося обробити відповідь сервера."
}

private fun String?.orFallback(fallback: String): String =
    this?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
