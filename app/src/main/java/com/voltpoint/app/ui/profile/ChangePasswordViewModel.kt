package com.voltpoint.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.core.validation.AuthValidation
import com.voltpoint.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmation: String = "",
    val passwordsVisible: Boolean = false,
    val currentError: String? = null,
    val newError: String? = null,
    val confirmationError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val success: Boolean = false,
) {
    override fun toString(): String = "ChangePasswordUiState(isLoading=$isLoading, success=$success, errorMessage=$errorMessage)"
}

class ChangePasswordViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state: StateFlow<ChangePasswordUiState> = _state.asStateFlow()

    fun onCurrentChange(value: String) =
        _state.update { it.copy(currentPassword = value, currentError = null, errorMessage = null, success = false) }

    fun onNewChange(value: String) =
        _state.update { it.copy(newPassword = value, newError = null, confirmationError = null, errorMessage = null, success = false) }

    fun onConfirmationChange(value: String) =
        _state.update { it.copy(confirmation = value, confirmationError = null, errorMessage = null, success = false) }

    fun toggleVisibility() = _state.update { it.copy(passwordsVisible = !it.passwordsVisible) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        val currentError = if (s.currentPassword.isEmpty()) "Введіть поточний пароль" else null
        val newError = AuthValidation.validateNewPassword(s.newPassword)
            ?: if (s.newPassword == s.currentPassword) "Новий пароль має відрізнятися від поточного" else null
        val confirmationError = AuthValidation.validatePasswordConfirmation(s.newPassword, s.confirmation)
        if (currentError != null || newError != null || confirmationError != null) {
            _state.update {
                it.copy(currentError = currentError, newError = newError, confirmationError = confirmationError)
            }
            return
        }
        _state.update { it.copy(isLoading = true, errorMessage = null, success = false) }
        viewModelScope.launch {
            when (val result = repository.changePassword(s.currentPassword, s.newPassword)) {
                is AppResult.Success -> _state.value = ChangePasswordUiState(success = true)
                is AppResult.Failure -> _state.update {
                    val error = result.error
                    if (error is AppError.BadRequest) {
                        it.copy(isLoading = false, currentError = error.toUserMessage())
                    } else {
                        it.copy(isLoading = false, errorMessage = error.toUserMessage())
                    }
                }
            }
        }
    }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChangePasswordViewModel(repository) }
        }
    }
}
