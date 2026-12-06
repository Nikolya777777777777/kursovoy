package com.voltpoint.app.ui.admin.stations

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EvStation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.StationStatusFilter
import com.voltpoint.app.domain.model.StationSummary
import com.voltpoint.app.ui.components.BadgeTone
import com.voltpoint.app.ui.components.EmptyState
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.StatusBadge
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpDropdownField
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.components.VpSecondaryButton
import com.voltpoint.app.ui.components.VpTextField

@Composable
fun AdminStationListScreen(
    topActions: @Composable RowScope.() -> Unit,
    onOpenStation: (Long) -> Unit,
    onCreateStation: () -> Unit,
) {
    val repository = LocalAppContainer.current.adminStationRepository
    val vm: StationListViewModel = viewModel(factory = StationListViewModel.factory(repository))
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.refresh() }

    VpScreen(
        title = "Станції",
        actions = {
            IconButton(onClick = onCreateStation) {
                Icon(Icons.Outlined.Add, contentDescription = "Додати станцію")
            }
            topActions()
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Filters(
                state = state,
                onSearchChange = vm::onSearchChange,
                onCityChange = vm::onCityChange,
                onStatusChange = vm::onStatusChange,
            )
            when {
                state.isLoading && state.items.isEmpty() -> FullScreenLoading(label = "Завантаження станцій")
                state.errorMessage != null -> ErrorState(
                    title = "Не вдалося завантажити станції",
                    message = state.errorMessage.orEmpty(),
                    onRetry = vm::refresh,
                )
                state.items.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.EvStation,
                    title = "Станцій не знайдено",
                    message = "Змініть параметри пошуку або додайте нову станцію.",
                )
                else -> StationList(state, onOpenStation, vm::loadMore)
            }
        }
    }
}

@Composable
private fun Filters(
    state: StationListUiState,
    onSearchChange: (String) -> Unit,
    onCityChange: (Long?) -> Unit,
    onStatusChange: (StationStatusFilter) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
    ) {
        VpTextField(
            value = state.query.search,
            onValueChange = onSearchChange,
            label = "Пошук за назвою або адресою",
            imeAction = ImeAction.Search,
        )

        val cityOptions: List<City?> = listOf<City?>(null) + state.cities
        val selectedCity = state.cities.firstOrNull { it.id == state.query.cityId }
        VpDropdownField(
            label = "Місто",
            options = cityOptions,
            selected = selectedCity,
            optionLabel = { it?.name ?: "Усі міста" },
            onSelect = { onCityChange(it?.id) },
            enabled = state.cities.isNotEmpty(),
            selectedLabel = selectedCity?.name ?: "Усі міста",
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            StationStatusFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.query.status == filter,
                    onClick = { onStatusChange(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
    }
}

@Composable
private fun StationList(state: StationListUiState, onOpenStation: (Long) -> Unit, onLoadMore: () -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text(
                "Знайдено: ${state.total}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(state.items, key = { it.id }) { station -> StationCard(station) { onOpenStation(station.id) } }
        item {
            when {
                state.isLoadingMore -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                }
                state.loadMoreError != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MessageBanner(state.loadMoreError, MessageKind.Error)
                    VpSecondaryButton("Повторити", onLoadMore)
                }
                state.canLoadMore -> VpSecondaryButton("Показати ще", onLoadMore)
            }
        }
    }
}

@Composable
private fun StationCard(station: StationSummary, onClick: () -> Unit) {
    VpCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(station.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(
                    station.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StationStatusBadge(station.isActive)
        }
        Text(
            "${station.cityName} · ${Formatters.hours(station.hours)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Порти: ${station.portsTotal}, робочих: ${station.portsOperational} · " +
                Formatters.powerRange(station.minPowerKw, station.maxPowerKw),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun StationStatusBadge(isActive: Boolean) {
    if (isActive) StatusBadge("Активна", BadgeTone.Positive) else StatusBadge("Неактивна", BadgeTone.Neutral)
}
