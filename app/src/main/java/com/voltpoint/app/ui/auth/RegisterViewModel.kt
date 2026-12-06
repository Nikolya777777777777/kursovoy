package com.voltpoint.app.ui.auth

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

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val passwordVisible: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmationError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    override fun toString(): String =
        "RegisterUiState(name=$name, email=$email, password=***, isLoading=$isLoading, errorMessage=$errorMessage)"
}

class RegisterViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onNameChange(value: String) = _state.update { it.copy(name = value, nameError = null, errorMessage = null) }

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, emailError = null, errorMessage = null) }

    fun onPasswordChange(value: String) =
        _state.update { it.copy(password = value, passwordError = null, confirmationError = null, errorMessage = null) }

    fun onConfirmationChange(value: String) =
        _state.update { it.copy(confirmation = value, confirmationError = null, errorMessage = null) }

    fun togglePasswordVisibility() = _state.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        val errors = s.copy(
            nameError = AuthValidation.validateName(s.name),
            emailError = AuthValidation.validateEmail(s.email),
            passwordError = AuthValidation.validateNewPassword(s.password),
            confirmationError = AuthValidation.validatePasswordConfirmation(s.password, s.confirmation),
            errorMessage = null,
        )
        if (listOf(errors.nameError, errors.emailError, errors.passwordError, errors.confirmationError).any { it != null }) {
            _state.value = errors
            return
        }
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.register(s.name, s.email, s.password)) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, password = "", confirmation = "") }
                is AppResult.Failure -> _state.update {
                    val error = result.error

                    if (error is AppError.Conflict) {
                        it.copy(isLoading = false, emailError = error.toUserMessage())
                    } else {
                        it.copy(isLoading = false, errorMessage = error.toUserMessage())
                    }
                }
            }
        }
    }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { RegisterViewModel(repository) }
        }
    }
}
