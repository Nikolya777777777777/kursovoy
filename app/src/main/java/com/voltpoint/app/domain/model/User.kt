package com.voltpoint.app.domain.model

enum class UserRole {
    USER,
    ADMIN;

    companion object {

        fun fromApi(value: String): UserRole? = entries.firstOrNull { it.name == value }
    }
}

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: UserRole,
    val isActive: Boolean,
)

val UserRole.displayName: String
    get() = when (this) {
        UserRole.USER -> "Користувач"
        UserRole.ADMIN -> "Адміністратор"
    }
