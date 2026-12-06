package com.voltpoint.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(private val repository: AuthRepository) : ViewModel() {

    val destination: StateFlow<RootDestination> = repository.authState
        .map(::resolveRootDestination)
        .stateIn(viewModelScope, SharingStarted.Eagerly, resolveRootDestination(repository.authState.value))

    init {
        if (repository.authState.value == AuthState.Restoring) restore()
    }

    fun retry() = restore()

    fun logout() {
        viewModelScope.launch { repository.logout() }
    }

    private fun restore() {
        viewModelScope.launch { repository.restoreSession() }
    }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SessionViewModel(repository) }
        }
    }
}
