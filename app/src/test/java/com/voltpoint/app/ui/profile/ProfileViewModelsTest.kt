package com.voltpoint.app.ui.profile

import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.testutil.FakeAuthRepository
import com.voltpoint.app.testutil.MainDispatcherRule
import com.voltpoint.app.testutil.TEST_USER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeAuthRepository(AuthState.SignedIn(TEST_USER))
    private lateinit var vm: ProfileViewModel

    @Before
    fun createViewModel() {

        vm = ProfileViewModel(repo)
    }

    @Test
    fun `shows current user from session`() {
        assertEquals(TEST_USER, vm.state.value.user)
    }

    @Test
    fun `edit name validates input`() {
        vm.startEditName()
        assertEquals("Олена", vm.state.value.nameDraft)
        vm.onNameDraftChange("   ")
        vm.saveName()
        assertEquals("Введіть ім'я", vm.state.value.nameError)
        assertTrue(repo.updateNameCalls.isEmpty())
    }

    @Test
    fun `saving name updates profile and shows confirmation`() {
        vm.startEditName()
        vm.onNameDraftChange("Олена Коваль")
        vm.saveName()
        val s = vm.state.value
        assertEquals("Олена Коваль", s.user?.name)
        assertFalse(s.isEditingName)
        assertEquals("Ім'я збережено", s.message)
        vm.consumeMessage()
        assertNull(vm.state.value.message)
    }

    @Test
    fun `unchanged name does not call server`() {
        vm.startEditName()
        vm.onNameDraftChange("  Олена ")
        vm.saveName()
        assertTrue(repo.updateNameCalls.isEmpty())
        assertFalse(vm.state.value.isEditingName)
    }

    @Test
    fun `server error keeps editor open`() {
        repo.updateNameResult = AppResult.Failure(AppError.ServiceUnavailable)
        vm.startEditName()
        vm.onNameDraftChange("Інше ім'я")
        vm.saveName()
        assertEquals(listOf("Інше ім'я"), repo.updateNameCalls)
        assertFalse("запит має завершитися", vm.state.value.isSavingName)
        assertTrue(vm.state.value.isEditingName)
        assertEquals("Сервіс тимчасово недоступний. Спробуйте пізніше.", vm.state.value.errorMessage)
        assertEquals("Олена", vm.state.value.user?.name)
    }

    @Test
    fun `logout requires confirmation`() {
        vm.requestLogout()
        assertTrue(vm.state.value.showLogoutConfirmation)
        vm.dismissLogout()
        assertEquals(0, repo.logoutCalls)
        vm.requestLogout()
        vm.confirmLogout()
        assertEquals(1, repo.logoutCalls)
        assertEquals(AuthState.SignedOut(), repo.state.value)
    }
}

class ChangePasswordViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeAuthRepository(AuthState.SignedIn(TEST_USER))
    private lateinit var vm: ChangePasswordViewModel

    @Before
    fun createViewModel() {

        vm = ChangePasswordViewModel(repo)
    }

    private fun fill(current: String, new: String, confirmation: String = new) {
        vm.onCurrentChange(current)
        vm.onNewChange(new)
        vm.onConfirmationChange(confirmation)
    }

    @Test
    fun `validation before request`() {
        fill(current = "", new = "short", confirmation = "x")
        vm.submit()
        val s = vm.state.value
        assertEquals("Введіть поточний пароль", s.currentError)
        assertEquals("Пароль має містити щонайменше 8 символів", s.newError)
        assertEquals("Паролі не збігаються", s.confirmationError)
        assertTrue(repo.changePasswordCalls.isEmpty())
    }

    @Test
    fun `new password must differ from current`() {
        fill(current = "password1", new = "password1")
        vm.submit()
        assertEquals("Новий пароль має відрізнятися від поточного", vm.state.value.newError)
    }

    @Test
    fun `success clears fields`() {
        fill(current = "password1", new = "password2")
        vm.submit()
        assertEquals(listOf("password1" to "password2"), repo.changePasswordCalls)
        assertTrue(vm.state.value.success)
        assertEquals("", vm.state.value.currentPassword)
        assertEquals("", vm.state.value.newPassword)
    }

    @Test
    fun `wrong current password is shown at its field`() {
        repo.changePasswordResult = AppResult.Failure(AppError.BadRequest("invalid_current_password", null))
        fill(current = "wrong-pass", new = "password2")
        vm.submit()
        assertEquals("Поточний пароль неправильний.", vm.state.value.currentError)
        assertFalse(vm.state.value.success)
    }
}
