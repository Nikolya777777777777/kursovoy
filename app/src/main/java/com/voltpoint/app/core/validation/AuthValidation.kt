package com.voltpoint.app.core.validation

object AuthValidation {
    const val EMAIL_MAX_LENGTH = 255
    const val NAME_MAX_LENGTH = 100
    const val PASSWORD_MIN_LENGTH = 8
    const val PASSWORD_MAX_LENGTH = 128

    private val emailRegex = Regex(
        """^[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$"""
    )

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun cleanName(raw: String): String = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    fun validateEmail(raw: String): String? {
        val email = normalizeEmail(raw)
        return when {
            email.isEmpty() -> "Введіть email"
            !email.all { it.code < 128 } -> "Email може містити лише латинські літери, цифри та символи"
            email.length > EMAIL_MAX_LENGTH || !emailRegex.matches(email) -> "Некоректний формат email"
            else -> null
        }
    }

    fun validateLoginEmail(raw: String): String? = if (raw.isBlank()) "Введіть email" else null

    fun validateLoginPassword(raw: String): String? = if (raw.isEmpty()) "Введіть пароль" else null

    fun validateNewPassword(raw: String): String? = when {
        raw.isEmpty() -> "Введіть пароль"
        raw.length < PASSWORD_MIN_LENGTH -> "Пароль має містити щонайменше $PASSWORD_MIN_LENGTH символів"
        raw.length > PASSWORD_MAX_LENGTH -> "Пароль не може бути довшим за $PASSWORD_MAX_LENGTH символів"
        raw.isBlank() -> "Пароль не може складатися лише з пробілів"
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? = when {
        confirmation.isEmpty() -> "Повторіть пароль"
        confirmation != password -> "Паролі не збігаються"
        else -> null
    }

    fun validateName(raw: String): String? {
        val name = cleanName(raw)
        return when {
            name.isEmpty() -> "Введіть ім'я"
            name.length > NAME_MAX_LENGTH -> "Ім'я не може бути довшим за $NAME_MAX_LENGTH символів"
            else -> null
        }
    }
}
