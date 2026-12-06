package com.voltpoint.app.ui.navigation

import com.voltpoint.app.core.AppError
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.testutil.FakeAuthRepository
import com.voltpoint.app.testutil.MainDispatcherRule
import com.voltpoint.app.testutil.TEST_ADMIN
import com.voltpoint.app.testutil.TEST_USER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoleNavigationTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `destination is chosen by session state and server role`() {
        assertEquals(RootDestination.Loading, resolveRootDestination(AuthState.Restoring))
        assertEquals(RootDestination.Auth(null), resolveRootDestination(AuthState.SignedOut()))
        assertEquals(RootDestination.UserArea(TEST_USER), resolveRootDestination(AuthState.SignedIn(TEST_USER)))
        assertEquals(RootDestination.AdminArea(TEST_ADMIN), resolveRootDestination(AuthState.SignedIn(TEST_ADMIN)))
    }

    @Test
    fun `forced sign out shows reason on login screen`() {
        assertEquals(
            RootDestination.Auth("Сесія завершилась. Увійдіть знову."),
            resolveRootDestination(AuthState.SignedOut(SignOutReason.SESSION_EXPIRED)),
        )
        assertEquals(
            RootDestination.Auth("Обліковий запис заблоковано. Зверніться до адміністратора."),
            resolveRootDestination(AuthState.SignedOut(SignOutReason.ACCOUNT_BLOCKED)),
        )
    }

    @Test
    fun `unreachable server shows connection problem instead of login`() {
        val d = resolveRootDestination(AuthState.Unreachable(AppError.NoConnection))
        assertTrue(d is RootDestination.ConnectionProblem)
    }

    @Test
    fun `start routes per role`() {
        assertEquals(UserRoutes.HOME, startRouteFor(UserRole.USER))
        assertEquals(AdminRoutes.OVERVIEW, startRouteFor(UserRole.ADMIN))
    }

    @Test
    fun `user and admin graphs share no routes and have five tabs each`() {
        assertEquals(5, UserRoutes.tabRoutes.size)
        assertEquals(5, AdminRoutes.tabRoutes.size)
        assertTrue((UserRoutes.all intersect AdminRoutes.all).isEmpty())
        assertTrue(UserRoutes.all.all { it.startsWith("user/") })
        assertTrue(AdminRoutes.all.all { it.startsWith("admin/") })
        assertEquals(
            listOf(UserRoutes.HOME, UserRoutes.STATIONS, UserRoutes.BOOKINGS, UserRoutes.HISTORY, UserRoutes.PROFILE),
            UserRoutes.tabRoutes,
        )
        assertEquals(
            listOf(AdminRoutes.OVERVIEW, AdminRoutes.STATIONS, AdminRoutes.SESSIONS, AdminRoutes.CLIENTS, AdminRoutes.ANALYTICS),
            AdminRoutes.tabRoutes,
        )
    }

    @Test
    fun `session view model restores on start and follows repository state`() {
        val repo = FakeAuthRepository(AuthState.Restoring).apply { restoreState = AuthState.SignedIn(TEST_ADMIN) }
        val vm = SessionViewModel(repo)
        assertEquals(1, repo.restoreCalls)
        assertEquals(RootDestination.AdminArea(TEST_ADMIN), vm.destination.value)

        vm.logout()
        assertEquals(RootDestination.Auth(null), vm.destination.value)
    }

    @Test
    fun `retry repeats restore after connection problem`() {
        val repo = FakeAuthRepository(AuthState.Restoring).apply {
            restoreState = AuthState.Unreachable(AppError.ServiceUnavailable)
        }
        val vm = SessionViewModel(repo)
        assertTrue(vm.destination.value is RootDestination.ConnectionProblem)

        repo.restoreState = AuthState.SignedIn(TEST_USER)
        vm.retry()
        assertEquals(2, repo.restoreCalls)
        assertEquals(RootDestination.UserArea(TEST_USER), vm.destination.value)
    }
}
