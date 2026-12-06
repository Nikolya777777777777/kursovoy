package com.voltpoint.app.domain.model

import com.voltpoint.app.core.AppError

enum class SignOutReason {

    SESSION_EXPIRED,

    ACCOUNT_BLOCKED,
}

sealed interface AuthState {

    data object Restoring : AuthState

    data class SignedOut(val reason: SignOutReason? = null) : AuthState

    data class SignedIn(val user: User) : AuthState

    data class Unreachable(val error: AppError) : AuthState
}
