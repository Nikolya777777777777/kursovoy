package com.voltpoint.app.ui.user.stations

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EvStation
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.Geo
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.domain.model.CatalogStation
import com.voltpoint.app.domain.model.StationAvailability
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
import com.voltpoint.app.ui.components.VpTextButton
import com.voltpoint.app.ui.components.VpTextField
import com.voltpoint.app.ui.map.MapCenter
import com.voltpoint.app.ui.map.MapLegend
import com.voltpoint.app.ui.map.MapMarker
import com.voltpoint.app.ui.map.StationMap

@Composable
fun CatalogScreen(userId: Long, onOpenStation: (Long) -> Unit) {
    val container = LocalAppContainer.current
    val vm: CatalogViewModel = viewModel(
        factory = CatalogViewModel.factory(
            container.catalogRepository, container.vehicleRepository, container.userPreferences,
            container.locationProvider, userId,
        ),
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        vm.onLocationPermissionResult(result.values.any { it })
    }
    val onLocate = {
        if (container.locationProvider.hasPermission()) {
            vm.requestLocation()
        } else {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }

    LaunchedEffect(Unit) { vm.refresh() }

    VpScreen(
        title = "Станції",
        actions = {
            IconButton(onClick = onLocate) {
                if (state.locationState == LocationState.REQUESTING) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.MyLocation, contentDescription = "Визначити моє місцезнаходження")
                }
            }
            IconButton(onClick = vm::openFilters) {
                val count = state.filters.activeCount
                Icon(
                    Icons.Outlined.Tune,
                    contentDescription = if (count > 0) "Фільтри та сортування, активних фільтрів: $count" else "Фільтри та сортування",
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.cities.isEmpty()) {
                if (state.citiesError != null) {
                    ErrorState("Не вдалося завантажити міста", state.citiesError.orEmpty(), onRetry = vm::retryCities)
                } else {
                    FullScreenLoading(label = "Завантаження міст")
                }
                return@Column
            }
            Header(state, vm)
            Box(Modifier.weight(1f)) {
                when (state.mode) {
                    CatalogMode.LIST -> CatalogList(state, onOpenStation, vm::loadMore, vm::onSearchChange)
                    CatalogMode.MAP -> CatalogMap(state, vm)
                }
            }
        }
    }

    if (state.showFilters) {
        FiltersSheet(
            initialFilters = state.filters,
            initialSort = state.sort,
            hasLocation = state.location != null,
            primaryVehicle = state.primaryVehicle,
            onApply = vm::applyFilters,
            onDismiss = vm::closeFilters,
        )
    }
    state.selectedMapStation?.let { station ->
        MapStationSheet(
            station = station,
            onDetails = {
                vm.dismissMapStation()
                onOpenStation(station.id)
            },
            onRoute = { Geo.openRoute(context, station.latitude, station.longitude, station.name) },
            onDismiss = vm::dismissMapStation,
        )
    }
}

@Composable
private fun Header(state: CatalogUiState, vm: CatalogViewModel) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    ) {
        VpDropdownField(
            label = "Місто",
            options = state.cities,
            selected = state.selectedCity,
            optionLabel = { it.name },
            onSelect = { vm.onCitySelected(it.id) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CatalogMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.mode == mode,
                    onClick = { vm.setMode(mode) },
                    label = { Text(if (mode == CatalogMode.LIST) "Список" else "Карта") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
            if (state.filters.activeCount > 0) {
                Text(
                    "Фільтрів: ${state.filters.activeCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        state.nearestCity?.let { (city, km) ->
            MessageBanner("Найближче підтримуване місто — ${city.name} (${Geo.formatDistance(km)}).", MessageKind.Info)
            Row {
                VpTextButton("Обрати ${city.name}", vm::acceptNearestCity)
                VpTextButton("Не зараз", vm::dismissNearestCity)
            }
        }
        when (state.locationState) {
            LocationState.DENIED -> LocationNotice(
                "Доступ до геолокації не надано. Оберіть місто вручну — каталог працює повністю.", vm::dismissLocationMessage,
            )
            LocationState.UNAVAILABLE -> LocationNotice(
                "Не вдалося визначити місцезнаходження. Перевірте, чи ввімкнено геолокацію, або оберіть місто вручну.",
                vm::dismissLocationMessage,
            )
            else -> Unit
        }
        if (state.filters.compatibleOnly && state.primaryVehicle != null) {
            Text(
                "Лише сумісні з: ${state.primaryVehicle.title} (${state.primaryVehicle.connectorType.displayName})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LocationNotice(text: String, onDismiss: () -> Unit) {
    MessageBanner(text, MessageKind.Warning)
    VpTextButton("Зрозуміло", onDismiss)
}

@Composable
private fun CatalogList(
    state: CatalogUiState,
    onOpenStation: (Long) -> Unit,
    onLoadMore: () -> Unit,
    onSearchChange: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            VpTextField(state.search, onSearchChange, "Пошук за назвою або адресою", imeAction = ImeAction.Search)
        }
        when {
            state.isLoading && state.items.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            state.errorMessage != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MessageBanner(state.errorMessage, MessageKind.Error)
                }
            }
            state.items.isEmpty() -> item {
                EmptyState(
                    icon = Icons.Outlined.EvStation,
                    title = "Станцій не знайдено",
                    message = "Змініть місто, пошук або фільтри.",
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            else -> {
                item {
                    Text(
                        "Знайдено: ${state.total}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(state.items, key = { it.id }) { station ->
                    CatalogStationCard(station) { onOpenStation(station.id) }
                }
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
    }
}

@Composable
private fun CatalogMap(state: CatalogUiState, vm: CatalogViewModel) {
    val city = state.selectedCity
    Column(Modifier.fillMaxSize()) {
        MapLegend(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        state.mapError?.let {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MessageBanner("$it Список станцій залишається доступним.", MessageKind.Error)
                VpTextButton("Повторити", vm::retryMap)
            }
        }
        Box(Modifier.weight(1f)) {
            StationMap(
                markers = state.mapItems.map {
                    MapMarker(it.id, it.latitude.toDouble(), it.longitude.toDouble(), it.name, it.availability)
                },
                center = city?.let { MapCenter(it.latitude.toDouble(), it.longitude.toDouble(), zoom = 12.0, key = it.id) },
                onMarkerClick = vm::onMarkerClick,
                modifier = Modifier.fillMaxSize(),
            )
            if (state.mapLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.TopEnd).padding(12.dp).size(24.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
fun CatalogStationCard(station: CatalogStation, onClick: () -> Unit) {
    VpCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(station.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(station.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AvailabilityBadge(station.availability)
        }
        Text(
            buildString {
                append("Вільно ${station.portsFree} з ${station.portsTotal}")
                station.distanceKm?.let { append(" · ").append(Geo.formatDistance(it)) }
                station.compatiblePorts?.let { append(" · сумісних: ").append(it) }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "${Formatters.connectors(station.connectorTypes)} · ${Formatters.powerRange(station.minPowerKw, station.maxPowerKw)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            Formatters.priceRange(station.minPrice, station.maxPrice),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            (if (station.isOpenNow) "" else "Зачинено зараз · ") + Formatters.hours(station.hours),
            style = MaterialTheme.typography.bodyMedium,
            color = if (station.isOpenNow) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
fun AvailabilityBadge(availability: StationAvailability) {
    val tone = when (availability) {
        StationAvailability.AVAILABLE -> BadgeTone.Positive
        StationAvailability.BUSY -> BadgeTone.Warning
        StationAvailability.UNAVAILABLE -> BadgeTone.Negative
    }
    StatusBadge(availability.label, tone)
}
