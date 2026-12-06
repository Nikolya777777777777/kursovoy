package com.voltpoint.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.VpPasswordField
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpTextButton
import com.voltpoint.app.ui.components.VpTextField
import com.voltpoint.app.ui.navigation.AuthRoutes
import com.voltpoint.app.ui.theme.VoltPointTheme

@Composable
fun AuthFlow(notice: String?) {
    val navController = rememberNavController()
    val repository = LocalAppContainer.current.authRepository
    NavHost(navController, startDestination = AuthRoutes.LOGIN) {
        composable(AuthRoutes.LOGIN) {
            val vm: LoginViewModel = viewModel(factory = LoginViewModel.factory(repository))
            val state by vm.state.collectAsStateWithLifecycle()
            LoginContent(
                state = state,
                notice = notice,
                onEmailChange = vm::onEmailChange,
                onPasswordChange = vm::onPasswordChange,
                onTogglePassword = vm::togglePasswordVisibility,
                onSubmit = vm::submit,
                onOpenRegister = { navController.navigate(AuthRoutes.REGISTER) { launchSingleTop = true } },
            )
        }
        composable(AuthRoutes.REGISTER) {
            val vm: RegisterViewModel = viewModel(factory = RegisterViewModel.factory(repository))
            val state by vm.state.collectAsStateWithLifecycle()
            RegisterContent(
                state = state,
                onNameChange = vm::onNameChange,
                onEmailChange = vm::onEmailChange,
                onPasswordChange = vm::onPasswordChange,
                onConfirmationChange = vm::onConfirmationChange,
                onTogglePassword = vm::togglePasswordVisibility,
                onSubmit = vm::submit,
                onOpenLogin = {
                    if (!navController.popBackStack(AuthRoutes.LOGIN, inclusive = false)) {
                        navController.navigate(AuthRoutes.LOGIN)
                    }
                },
            )
        }
    }
}

@Composable
fun LoginContent(
    state: LoginUiState,
    notice: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onOpenRegister: () -> Unit,
) {
    val focus = LocalFocusManager.current
    AuthLayout(subtitle = "Вхід до облікового запису") {
        if (notice != null && state.errorMessage == null) MessageBanner(notice, MessageKind.Warning)
        VpTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = "Email",
            error = state.emailError,
            enabled = !state.isLoading,
            keyboardType = KeyboardType.Email,
        )
        VpPasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = "Пароль",
            visible = state.passwordVisible,
            onToggleVisibility = onTogglePassword,
            error = state.passwordError,
            enabled = !state.isLoading,
            onImeAction = { focus.clearFocus(); onSubmit() },
        )
        state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
        VpPrimaryButton(text = "Увійти", onClick = { focus.clearFocus(); onSubmit() }, loading = state.isLoading)
        SwitchRow(question = "Немає облікового запису?", action = "Зареєструватися", onClick = onOpenRegister,
            enabled = !state.isLoading)
    }
}

@Composable
fun RegisterContent(
    state: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    val focus = LocalFocusManager.current
    AuthLayout(subtitle = "Створення облікового запису") {
        VpTextField(state.name, onNameChange, label = "Ім'я", error = state.nameError, enabled = !state.isLoading)
        VpTextField(
            state.email, onEmailChange, label = "Email", error = state.emailError, enabled = !state.isLoading,
            keyboardType = KeyboardType.Email,
        )
        VpPasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = "Пароль (щонайменше 8 символів)",
            visible = state.passwordVisible,
            onToggleVisibility = onTogglePassword,
            error = state.passwordError,
            enabled = !state.isLoading,
            imeAction = ImeAction.Next,
        )
        VpPasswordField(
            value = state.confirmation,
            onValueChange = onConfirmationChange,
            label = "Підтвердження пароля",
            visible = state.passwordVisible,
            onToggleVisibility = onTogglePassword,
            error = state.confirmationError,
            enabled = !state.isLoading,
            onImeAction = { focus.clearFocus(); onSubmit() },
        )
        state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
        VpPrimaryButton(text = "Зареєструватися", onClick = { focus.clearFocus(); onSubmit() }, loading = state.isLoading)
        SwitchRow(question = "Уже маєте обліковий запис?", action = "Увійти", onClick = onOpenLogin,
            enabled = !state.isLoading)
    }
}

@Composable
private fun AuthLayout(subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
            ) {
                Spacer(Modifier.height(24.dp))
                Text(
                    "VoltPoint",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(question: String, action: String, onClick: () -> Unit, enabled: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(question, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        VpTextButton(text = action, onClick = onClick, enabled = enabled)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun LoginPreview() {
    VoltPointTheme {
        LoginContent(
            state = LoginUiState(email = "olena@example.com", passwordError = "Введіть пароль"),
            notice = "Сесія завершилась. Увійдіть знову.",
            onEmailChange = {}, onPasswordChange = {}, onTogglePassword = {}, onSubmit = {}, onOpenRegister = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun RegisterPreview() {
    VoltPointTheme {
        RegisterContent(
            state = RegisterUiState(name = "Олена", confirmationError = "Паролі не збігаються"),
            onNameChange = {}, onEmailChange = {}, onPasswordChange = {}, onConfirmationChange = {},
            onTogglePassword = {}, onSubmit = {}, onOpenLogin = {},
        )
    }
}
