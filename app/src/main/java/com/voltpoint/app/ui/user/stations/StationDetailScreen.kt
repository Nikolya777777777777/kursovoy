package com.voltpoint.app.ui.user.stations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EvStation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.Geo
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.domain.model.CatalogPort
import com.voltpoint.app.domain.model.CatalogStationDetail
import com.voltpoint.app.domain.model.PortAvailability
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.ui.components.BadgeTone
import com.voltpoint.app.ui.components.EmptyState
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.LabeledValue
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.StatusBadge
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.components.VpSecondaryButton

@Composable
private fun stationDetailViewModel(userId: Long, stationId: Long): CatalogStationDetailViewModel {
    val c = LocalAppContainer.current
    return viewModel(
        factory = CatalogStationDetailViewModel.factory(c.catalogRepository, c.vehicleRepository, c.userPreferences, userId, stationId),
    )
}


@Composable
fun UserStationDetailScreen(
    userId: Long,
    stationId: Long,
    onBack: () -> Unit,
    onBook: (stationId: Long, portId: Long) -> Unit,
) {
    val vm = stationDetailViewModel(userId, stationId)
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.load() }

    VpScreen(title = state.detail?.station?.name ?: "Станція", onBack = onBack) { padding ->
        val detail = state.detail
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            detail == null -> ErrorState(
                "Не вдалося завантажити станцію", state.errorMessage.orEmpty(), onRetry = vm::load,
                modifier = Modifier.padding(padding),
            )
            else -> FormColumn(Modifier.padding(padding)) {
                state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
                StationInfo(detail) { Geo.openRoute(context, detail.station.latitude, detail.station.longitude, detail.station.name) }
                VehicleNote(state.vehicle)
                Text("Порти", style = MaterialTheme.typography.titleMedium)
                if (detail.ports.isEmpty()) {
                    EmptyState(Icons.Outlined.EvStation, "Портів немає", "На цій станції зараз немає активних портів.")
                }
                detail.ports.forEach { port ->
                    PortCard(port, onBook = { onBook(stationId, port.id) })
                }
            }
        }
    }
}

@Composable
private fun StationInfo(detail: CatalogStationDetail, onRoute: () -> Unit) {
    val s = detail.station
    VpCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Станція", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            AvailabilityBadge(s.availability)
        }
        LabeledValue("Адреса", "${s.address}, ${s.cityName}")
        LabeledValue(
            "Графік роботи",
            Formatters.hours(s.hours) + if (s.isOpenNow) " · відкрито" else " · зачинено зараз",
        )
        LabeledValue("Порти", "Вільно ${s.portsFree}, робочих ${s.portsWorking}, усього ${s.portsTotal}")
        LabeledValue("Тарифи", Formatters.priceRange(s.minPrice, s.maxPrice))
        VpSecondaryButton("Прокласти маршрут", onRoute)
    }
}

@Composable
private fun VehicleNote(vehicle: Vehicle?) {
    val text = if (vehicle != null) {
        "Сумісність перевірено для: ${vehicle.title} (${vehicle.connectorType.displayName}, до ${Formatters.power(vehicle.maxPowerKw)})"
    } else {
        "Оберіть основний автомобіль у профілі, щоб бачити сумісні порти."
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PortCard(port: CatalogPort, onBook: () -> Unit) {
    VpCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Порт №${port.portNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            PortAvailabilityBadge(port.availability)
        }
        Text("${port.connectorType.displayName} · ${Formatters.power(port.powerKw)}", style = MaterialTheme.typography.bodyLarge)
        Text(
            port.pricePerKwh?.let { Formatters.price(it) } ?: "Тариф не встановлено",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (port.compatible) {
            true -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge("Сумісний", BadgeTone.Positive)
                port.effectivePowerKw?.let {
                    Text("Потужність для авто: ${Formatters.power(it)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
            false -> StatusBadge("Несумісний роз'єм", BadgeTone.Negative)
            null -> Unit
        }
        VpPrimaryButton("Забронювати", onBook, enabled = port.isBookable())
    }
}

@Composable
fun PortAvailabilityBadge(availability: PortAvailability) {
    val tone = when (availability) {
        PortAvailability.FREE -> BadgeTone.Positive
        PortAvailability.BUSY -> BadgeTone.Warning
        PortAvailability.UNAVAILABLE -> BadgeTone.Negative
    }
    StatusBadge(availability.label, tone)
}

@Composable
private fun FormColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(16.dp),
        ) { content() }
    }
}
