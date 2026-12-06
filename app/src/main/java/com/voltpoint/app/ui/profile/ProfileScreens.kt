package com.voltpoint.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.domain.model.displayName
import com.voltpoint.app.ui.components.ConfirmDialog
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.LabeledValue
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpPasswordField
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.components.VpSecondaryButton
import com.voltpoint.app.ui.components.VpTextButton
import com.voltpoint.app.ui.components.VpTextField
import com.voltpoint.app.ui.theme.VoltPointTheme

@Composable
fun ProfileScreen(
    onChangePassword: () -> Unit,
    onBack: (() -> Unit)? = null,

    onOpenVehicles: (() -> Unit)? = null,
) {
    val repository = LocalAppContainer.current.authRepository
    val vm: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(repository))
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    VpScreen(title = "Профіль", onBack = onBack, snackbarHostState = snackbar) { padding ->
        ProfileContent(
            state = state,
            modifier = Modifier.padding(padding),
            onStartEdit = vm::startEditName,
            onDraftChange = vm::onNameDraftChange,
            onSaveName = vm::saveName,
            onCancelEdit = vm::cancelEditName,
            onChangePassword = onChangePassword,
            onLogout = vm::requestLogout,
            onOpenVehicles = onOpenVehicles,
        )
    }

    if (state.showLogoutConfirmation) {
        ConfirmDialog(
            title = "Вийти з облікового запису?",
            message = "Для подальшої роботи потрібно буде увійти знову.",
            confirmLabel = "Вийти",
            onConfirm = vm::confirmLogout,
            onDismiss = vm::dismissLogout,
            destructive = true,
        )
    }
}

@Composable
fun ProfileContent(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    onStartEdit: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSaveName: () -> Unit,
    onCancelEdit: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    onOpenVehicles: (() -> Unit)? = null,
) {
    val user = state.user
    if (user == null) {
        FullScreenLoading(modifier)
        return
    }
    FormColumn(modifier) {
        VpCard {
            if (state.isEditingName) {
                VpTextField(
                    value = state.nameDraft,
                    onValueChange = onDraftChange,
                    label = "Ім'я",
                    error = state.nameError,
                    enabled = !state.isSavingName,
                    imeAction = ImeAction.Done,
                    onImeAction = onSaveName,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VpSecondaryButton("Скасувати", onCancelEdit, Modifier.weight(1f), enabled = !state.isSavingName)
                    VpPrimaryButton("Зберегти", onSaveName, Modifier.weight(1f), loading = state.isSavingName)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { LabeledValue("Ім'я", user.name) }
                    VpTextButton("Змінити", onStartEdit)
                }
            }
            LabeledValue("Email", user.email)
            LabeledValue("Роль", user.role.displayName)
        }
        state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
        onOpenVehicles?.let { VpSecondaryButton("Мої автомобілі", it) }
        VpSecondaryButton("Змінити пароль", onChangePassword)
        VpSecondaryButton("Вийти", onLogout, destructive = true)
    }
}

@Composable
fun ChangePasswordScreen(onBack: () -> Unit) {
    val repository = LocalAppContainer.current.authRepository
    val vm: ChangePasswordViewModel = viewModel(factory = ChangePasswordViewModel.factory(repository))
    val state by vm.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current

    VpScreen(title = "Зміна пароля", onBack = onBack) { padding ->
        FormColumn(Modifier.padding(padding)) {
            if (state.success) {
                MessageBanner("Пароль змінено. На інших пристроях потрібно буде увійти знову.", MessageKind.Info)
            }
            VpPasswordField(
                value = state.currentPassword, onValueChange = vm::onCurrentChange, label = "Поточний пароль",
                visible = state.passwordsVisible, onToggleVisibility = vm::toggleVisibility,
                error = state.currentError, enabled = !state.isLoading, imeAction = ImeAction.Next,
            )
            VpPasswordField(
                value = state.newPassword, onValueChange = vm::onNewChange, label = "Новий пароль (щонайменше 8 символів)",
                visible = state.passwordsVisible, onToggleVisibility = vm::toggleVisibility,
                error = state.newError, enabled = !state.isLoading, imeAction = ImeAction.Next,
            )
            VpPasswordField(
                value = state.confirmation, onValueChange = vm::onConfirmationChange, label = "Підтвердження нового пароля",
                visible = state.passwordsVisible, onToggleVisibility = vm::toggleVisibility,
                error = state.confirmationError, enabled = !state.isLoading,
                onImeAction = { focus.clearFocus(); vm.submit() },
            )
            state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
            VpPrimaryButton("Змінити пароль", { focus.clearFocus(); vm.submit() }, loading = state.isLoading)
        }
    }
}

@Composable
private fun FormColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp),
        ) { content() }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun ProfilePreview() {
    VoltPointTheme {
        ProfileContent(
            state = ProfileUiState(user = User(1, "Олена Коваль", "olena@example.com", UserRole.USER, true)),
            onStartEdit = {}, onDraftChange = {}, onSaveName = {}, onCancelEdit = {}, onChangePassword = {}, onLogout = {},
        )
    }
}
