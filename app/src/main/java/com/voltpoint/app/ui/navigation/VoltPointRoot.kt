package com.voltpoint.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.ui.admin.AdminShell
import com.voltpoint.app.ui.auth.AuthFlow
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.user.UserShell

@Composable
fun VoltPointRoot() {
    val repository = LocalAppContainer.current.authRepository
    val sessionVm: SessionViewModel = viewModel(factory = SessionViewModel.factory(repository))
    val destination by sessionVm.destination.collectAsStateWithLifecycle()

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        when (val d = destination) {
            RootDestination.Loading -> FullScreenLoading(label = "Перевірка сесії")
            is RootDestination.Auth -> AuthFlow(notice = d.notice)
            is RootDestination.UserArea -> key(d.user.id) { UserShell(d.user) }
            is RootDestination.AdminArea -> key(d.user.id) { AdminShell(d.user, onLogout = sessionVm::logout) }
            is RootDestination.ConnectionProblem -> ErrorState(
                title = "Не вдалося перевірити сесію",
                message = d.message,
                onRetry = sessionVm::retry,
                secondaryActionLabel = "Вийти",
                onSecondaryAction = sessionVm::logout,
                modifier = Modifier.safeDrawingPadding(),
            )
        }
    }
}
