package com.voltpoint.app.ui.navigation

import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.model.UserRole

sealed interface RootDestination {
    data object Loading : RootDestination
    data class Auth(val notice: String?) : RootDestination
    data class UserArea(val user: User) : RootDestination
    data class AdminArea(val user: User) : RootDestination
    data class ConnectionProblem(val message: String) : RootDestination
}

fun resolveRootDestination(state: AuthState): RootDestination = when (state) {
    AuthState.Restoring -> RootDestination.Loading
    is AuthState.SignedOut -> RootDestination.Auth(notice = state.reason?.notice())
    is AuthState.Unreachable -> RootDestination.ConnectionProblem(state.error.toUserMessage())
    is AuthState.SignedIn -> when (state.user.role) {
        UserRole.USER -> RootDestination.UserArea(state.user)
        UserRole.ADMIN -> RootDestination.AdminArea(state.user)
    }
}

fun startRouteFor(role: UserRole): String = when (role) {
    UserRole.USER -> UserRoutes.HOME
    UserRole.ADMIN -> AdminRoutes.OVERVIEW
}

fun SignOutReason.notice(): String = when (this) {
    SignOutReason.SESSION_EXPIRED -> "Сесія завершилась. Увійдіть знову."
    SignOutReason.ACCOUNT_BLOCKED -> "Обліковий запис заблоковано. Зверніться до адміністратора."
}
