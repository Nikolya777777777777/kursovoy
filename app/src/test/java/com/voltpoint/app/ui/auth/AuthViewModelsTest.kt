package com.voltpoint.app.ui.auth

import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.testutil.FakeAuthRepository
import com.voltpoint.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeAuthRepository()
    private lateinit var vm: LoginViewModel

    @Before
    fun createViewModel() {

        vm = LoginViewModel(repo)
    }

    @Test
    fun `empty fields show validation errors and no request is sent`() {
        vm.submit()
        assertEquals("Введіть email", vm.state.value.emailError)
        assertEquals("Введіть пароль", vm.state.value.passwordError)
        assertTrue(repo.loginCalls.isEmpty())
    }

    @Test
    fun `editing a field clears its error`() {
        vm.submit()
        vm.onEmailChange("a@example.com")
        assertNull(vm.state.value.emailError)
        assertEquals("Введіть пароль", vm.state.value.passwordError)
    }

    @Test
    fun `loading state blocks repeated submit`() {
        repo.gate = CompletableDeferred()
        vm.onEmailChange("olena@example.com")
        vm.onPasswordChange("password1")
        vm.submit()
        assertTrue(vm.state.value.isLoading)
        vm.submit()
        assertEquals(1, repo.loginCalls.size)

        repo.gate!!.complete(Unit)
        assertFalse(vm.state.value.isLoading)
        assertTrue(repo.state.value is AuthState.SignedIn)
        assertEquals("", vm.state.value.password)
    }

    @Test
    fun `server error is shown in Ukrainian`() {
        repo.loginResult = AppResult.Failure(AppError.Unauthorized("invalid_credentials"))
        vm.onEmailChange("olena@example.com")
        vm.onPasswordChange("wrong-pass")
        vm.submit()
        assertEquals("Неправильний email або пароль.", vm.state.value.errorMessage)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `blocked account message`() {
        repo.loginResult = AppResult.Failure(AppError.AccountBlocked)
        vm.onEmailChange("olena@example.com")
        vm.onPasswordChange("password1")
        vm.submit()
        assertEquals("Обліковий запис заблоковано. Зверніться до адміністратора.", vm.state.value.errorMessage)
    }

    @Test
    fun `password visibility toggles and state string hides password`() {
        vm.onPasswordChange("very-secret")
        vm.togglePasswordVisibility()
        assertTrue(vm.state.value.passwordVisible)
        assertFalse(vm.state.value.toString().contains("very-secret"))
    }
}

class RegisterViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeAuthRepository()
    private lateinit var vm: RegisterViewModel

    @Before
    fun createViewModel() {

        vm = RegisterViewModel(repo)
    }

    private fun fill(password: String = "password1", confirmation: String = password) {
        vm.onNameChange("Олена")
        vm.onEmailChange("Olena@Example.com")
        vm.onPasswordChange(password)
        vm.onConfirmationChange(confirmation)
    }

    @Test
    fun `all fields are validated`() {
        vm.submit()
        val s = vm.state.value
        assertEquals("Введіть ім'я", s.nameError)
        assertEquals("Введіть email", s.emailError)
        assertEquals("Введіть пароль", s.passwordError)
        assertEquals("Повторіть пароль", s.confirmationError)
        assertTrue(repo.registerCalls.isEmpty())
    }

    @Test
    fun `short password and mismatch are rejected`() {
        fill(password = "short", confirmation = "other")
        vm.submit()
        assertEquals("Пароль має містити щонайменше 8 символів", vm.state.value.passwordError)
        assertEquals("Паролі не збігаються", vm.state.value.confirmationError)
    }

    @Test
    fun `valid form registers without any role field`() {
        fill()
        vm.submit()
        assertEquals(listOf(Triple("Олена", "Olena@Example.com", "password1")), repo.registerCalls)
        assertTrue(repo.state.value is AuthState.SignedIn)
    }

    @Test
    fun `taken email is shown at email field`() {
        repo.registerResult = AppResult.Failure(AppError.Conflict("email_taken", null))
        fill()
        vm.submit()
        assertEquals("Користувач із таким email уже зареєстрований.", vm.state.value.emailError)
        assertNull(vm.state.value.errorMessage)
    }

    @Test
    fun `network problem is shown as general message`() {
        repo.registerResult = AppResult.Failure(AppError.NoConnection)
        fill()
        vm.submit()
        assertEquals(
            "Немає з'єднання з сервером. Перевірте підключення до мережі та спробуйте ще раз.",
            vm.state.value.errorMessage,
        )
    }
}
