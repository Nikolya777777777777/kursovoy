package com.voltpoint.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.core.validation.AuthValidation
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val isEditingName: Boolean = false,
    val nameDraft: String = "",
    val nameError: String? = null,
    val isSavingName: Boolean = false,
    val errorMessage: String? = null,

    val message: String? = null,
    val showLogoutConfirmation: Boolean = false,
)

class ProfileViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {

        viewModelScope.launch {
            repository.authState.collect { auth ->
                if (auth is AuthState.SignedIn) _state.update { it.copy(user = auth.user) }
            }
        }
    }

    fun startEditName() = _state.update {
        it.copy(isEditingName = true, nameDraft = it.user?.name.orEmpty(), nameError = null, errorMessage = null)
    }

    fun onNameDraftChange(value: String) = _state.update { it.copy(nameDraft = value, nameError = null) }

    fun cancelEditName() = _state.update { it.copy(isEditingName = false, nameError = null, errorMessage = null) }

    fun saveName() {
        val s = _state.value
        if (s.isSavingName) return
        AuthValidation.validateName(s.nameDraft)?.let { error ->
            _state.update { it.copy(nameError = error) }
            return
        }
        if (AuthValidation.cleanName(s.nameDraft) == s.user?.name) {
            _state.update { it.copy(isEditingName = false) }
            return
        }
        _state.update { it.copy(isSavingName = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.updateName(s.nameDraft)) {
                is AppResult.Success -> _state.update {
                    it.copy(user = result.value, isSavingName = false, isEditingName = false, message = "Ім'я збережено")
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isSavingName = false, errorMessage = result.error.toUserMessage())
                }
            }
        }
    }

    fun requestLogout() = _state.update { it.copy(showLogoutConfirmation = true) }

    fun dismissLogout() = _state.update { it.copy(showLogoutConfirmation = false) }

    fun confirmLogout() {
        _state.update { it.copy(showLogoutConfirmation = false) }
        viewModelScope.launch { repository.logout() }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProfileViewModel(repository) }
        }
    }
}
