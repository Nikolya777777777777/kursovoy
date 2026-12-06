package com.voltpoint.app.ui.admin.stations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.domain.model.Tariff
import com.voltpoint.app.domain.repository.AdminStationRepository
import com.voltpoint.app.ui.components.BadgeTone
import com.voltpoint.app.ui.components.EmptyState
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.StatusBadge
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TariffHistoryUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val tariffs: List<Tariff> = emptyList(),
)

class TariffHistoryViewModel(private val repository: AdminStationRepository, private val portId: Long) : ViewModel() {
    private val _state = MutableStateFlow(TariffHistoryUiState())
    val state: StateFlow<TariffHistoryUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.portTariffs(portId)) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, tariffs = result.value) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, errorMessage = result.error.toUserMessage()) }
            }
        }
    }

    companion object {
        fun factory(repository: AdminStationRepository, portId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { TariffHistoryViewModel(repository, portId) }
        }
    }
}

@Composable
fun TariffHistoryScreen(portId: Long, onBack: () -> Unit) {
    val repository = LocalAppContainer.current.adminStationRepository
    val vm: TariffHistoryViewModel = viewModel(factory = TariffHistoryViewModel.factory(repository, portId))
    val state by vm.state.collectAsStateWithLifecycle()

    VpScreen(title = "Історія тарифів", onBack = onBack) { padding ->
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            state.errorMessage != null -> ErrorState(
                title = "Не вдалося завантажити історію",
                message = state.errorMessage.orEmpty(),
                onRetry = vm::load,
                modifier = Modifier.padding(padding),
            )
            state.tariffs.isEmpty() -> EmptyState(
                icon = Icons.Outlined.History,
                title = "Тарифів немає",
                message = "Для цього порту ще не встановлено жодного тарифу.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
                items(state.tariffs, key = { it.id }) { tariff -> TariffRow(tariff) }
            }
        }
    }
}

@Composable
private fun TariffRow(tariff: Tariff) {
    VpCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Formatters.price(tariff.pricePerKwh),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            if (tariff.validTo == null) StatusBadge("Чинний", BadgeTone.Positive)
        }
        Text(
            "З ${Formatters.dateTime(tariff.validFrom)}" + (tariff.validTo?.let { " до ${Formatters.dateTime(it)}" } ?: ""),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
