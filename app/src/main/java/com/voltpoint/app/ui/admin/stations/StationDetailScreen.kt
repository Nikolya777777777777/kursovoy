package com.voltpoint.app.ui.admin.stations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.domain.model.ChargingPort
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.PortTechnicalStatus
import com.voltpoint.app.domain.model.StationDetail
import com.voltpoint.app.ui.components.BadgeTone
import com.voltpoint.app.ui.components.ConfirmDialog
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.LabeledValue
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.StatusBadge
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpDropdownField
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.components.VpSecondaryButton
import com.voltpoint.app.ui.components.VpTextButton
import com.voltpoint.app.ui.components.VpTextField

@Composable
fun StationDetailScreen(
    stationId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenTariffHistory: (portId: Long) -> Unit,
) {
    val repository = LocalAppContainer.current.adminStationRepository
    val vm: StationDetailViewModel = viewModel(factory = StationDetailViewModel.factory(repository, stationId))
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    VpScreen(
        title = state.station?.let { it.summary.name } ?: "Станція",
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = {
            if (state.station != null) {
                IconButton(onClick = { onEdit(stationId) }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Редагувати станцію")
                }
            }
        },
    ) { padding ->
        val station = state.station
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            station == null -> ErrorState(
                title = "Не вдалося завантажити станцію",
                message = state.loadError.orEmpty(),
                onRetry = vm::load,
                modifier = Modifier.padding(padding),
            )
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(16.dp),
                ) {
                    state.actionError?.let { MessageBanner(it, MessageKind.Error) }
                    StationInfoCard(station, state.isBusy, vm::activateStation, vm::requestDeactivateStation)
                    PortsSection(
                        station = station,
                        busy = state.isBusy,
                        onAddPort = vm::openCreatePort,
                        onStationTariff = vm::openStationTariff,
                        onEditPort = vm::openEditPort,
                        onPortTariff = vm::openPortTariff,
                        onTariffHistory = { onOpenTariffHistory(it.id) },
                        onTogglePort = vm::requestTogglePort,
                    )
                }
            }
        }
    }

    when (val c = state.confirmation) {
        PendingConfirmation.DeactivateStation -> ConfirmDialog(
            title = "Деактивувати станцію?",
            message = "Станція зникне з каталогу та карти для користувачів. Історія бронювань і заряджань збережеться. " +
                "За наявності активних або майбутніх бронювань деактивація неможлива.",
            confirmLabel = "Деактивувати",
            onConfirm = vm::confirm,
            onDismiss = vm::dismissConfirmation,
            destructive = true,
        )
        is PendingConfirmation.DeactivatePort -> ConfirmDialog(
            title = "Деактивувати порт №${c.port.portNumber}?",
            message = "Порт стане недоступним для бронювання. Історія та тарифи збережуться.",
            confirmLabel = "Деактивувати",
            onConfirm = vm::confirm,
            onDismiss = vm::dismissConfirmation,
            destructive = true,
        )
        null -> Unit
    }

    state.portForm?.let { form ->
        PortFormDialog(
            form = form,
            onNumberChange = vm::onPortNumberChange,
            onConnectorChange = vm::onConnectorChange,
            onPowerChange = vm::onPowerChange,
            onStatusChange = vm::onTechnicalStatusChange,
            onPriceChange = vm::onInitialPriceChange,
            onSave = vm::savePort,
            onDismiss = vm::closePortForm,
        )
    }
    state.tariffForm?.let { form ->
        TariffFormDialog(form = form, onPriceChange = vm::onTariffPriceChange, onSave = vm::saveTariff, onDismiss = vm::closeTariffForm)
    }
}

@Composable
private fun StationInfoCard(station: StationDetail, busy: Boolean, onActivate: () -> Unit, onDeactivate: () -> Unit) {
    val s = station.summary
    VpCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Дані станції", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            StationStatusBadge(s.isActive)
        }
        LabeledValue("Місто", s.cityName)
        LabeledValue("Адреса", s.address)
        LabeledValue("Координати", Formatters.coordinates(s.latitude, s.longitude))
        LabeledValue("Графік роботи", Formatters.hours(s.hours))
        if (s.isActive) {
            VpSecondaryButton("Деактивувати станцію", onDeactivate, enabled = !busy, loading = busy, destructive = true)
        } else {
            VpPrimaryButton("Активувати станцію", onActivate, loading = busy)
        }
    }
}

@Composable
private fun PortsSection(
    station: StationDetail,
    busy: Boolean,
    onAddPort: () -> Unit,
    onStationTariff: () -> Unit,
    onEditPort: (ChargingPort) -> Unit,
    onPortTariff: (ChargingPort) -> Unit,
    onTariffHistory: (ChargingPort) -> Unit,
    onTogglePort: (ChargingPort) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Порти (${station.ports.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            VpTextButton("Додати порт", onAddPort, enabled = !busy)
        }
        if (station.ports.isEmpty()) {
            VpCard {
                EmptyStateInline("Портів ще немає. Додайте перший порт, щоб станцію можна було бронювати.")
            }
        } else {
            if (station.ports.any { it.isActive }) {
                VpSecondaryButton("Встановити тариф для всіх портів", onStationTariff, enabled = !busy)
            }
            station.ports.forEach { port ->
                PortCard(
                    port = port,
                    busy = busy,
                    onEdit = { onEditPort(port) },
                    onTariff = { onPortTariff(port) },
                    onHistory = { onTariffHistory(port) },
                    onToggle = { onTogglePort(port) },
                )
            }
        }
    }
}

@Composable
private fun EmptyStateInline(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PortCard(
    port: ChargingPort,
    busy: Boolean,
    onEdit: () -> Unit,
    onTariff: () -> Unit,
    onHistory: () -> Unit,
    onToggle: () -> Unit,
) {
    VpCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Порт №${port.portNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            PortStatusBadge(port)
        }
        Text(
            "${port.connectorType.displayName} · ${Formatters.power(port.powerKw)}",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            port.currentTariff?.let { "Тариф: ${Formatters.price(it.pricePerKwh)}" } ?: "Чинного тарифу немає — бронювання неможливе",
            style = MaterialTheme.typography.bodyMedium,
            color = if (port.currentTariff == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            VpTextButton("Змінити", onEdit, enabled = !busy)
            VpTextButton("Тариф", onTariff, enabled = !busy && port.isActive)
            VpTextButton("Історія тарифів", onHistory)
            VpTextButton(if (port.isActive) "Деактивувати" else "Активувати", onToggle, enabled = !busy)
        }
    }
}

@Composable
private fun PortStatusBadge(port: ChargingPort) {
    when {
        !port.isActive -> StatusBadge("Неактивний", BadgeTone.Neutral)
        port.technicalStatus == PortTechnicalStatus.OPERATIONAL -> StatusBadge(port.technicalStatus.displayName, BadgeTone.Positive)
        port.technicalStatus == PortTechnicalStatus.MAINTENANCE -> StatusBadge(port.technicalStatus.displayName, BadgeTone.Warning)
        else -> StatusBadge(port.technicalStatus.displayName, BadgeTone.Negative)
    }
}

@Composable
private fun PortFormDialog(
    form: PortFormState,
    onNumberChange: (String) -> Unit,
    onConnectorChange: (ConnectorType) -> Unit,
    onPowerChange: (String) -> Unit,
    onStatusChange: (PortTechnicalStatus) -> Unit,
    onPriceChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (form.isCreate) "Новий порт" else "Редагування порту", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                VpTextField(
                    form.portNumber, onNumberChange,
                    if (form.isCreate) "Номер порту (необов'язково)" else "Номер порту",
                    error = form.numberError, enabled = !form.isSaving, keyboardType = KeyboardType.Number,
                )
                VpDropdownField(
                    label = "Тип роз'єму",
                    options = ConnectorType.entries,
                    selected = form.connectorType,
                    optionLabel = { it.displayName },
                    onSelect = onConnectorChange,
                    error = form.connectorError,
                    enabled = !form.isSaving,
                )
                VpTextField(
                    form.power, onPowerChange, "Потужність, кВт",
                    error = form.powerError, enabled = !form.isSaving, keyboardType = KeyboardType.Decimal,
                )
                VpDropdownField(
                    label = "Технічний стан",
                    options = PortTechnicalStatus.entries,
                    selected = form.technicalStatus,
                    optionLabel = { it.displayName },
                    onSelect = onStatusChange,
                    enabled = !form.isSaving,
                )
                if (form.isCreate) {
                    VpTextField(
                        form.initialPrice, onPriceChange, "Тариф, грн/кВт·год",
                        error = form.priceError, enabled = !form.isSaving, keyboardType = KeyboardType.Decimal,
                    )
                }
                form.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !form.isSaving) { Text(if (form.isSaving) "Збереження…" else "Зберегти") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !form.isSaving) { Text("Скасувати") } },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = Dp(0f),
    )
}

@Composable
private fun TariffFormDialog(
    form: TariffFormState,
    onPriceChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(form.title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    form.currentPrice?.let { "Чинний тариф: ${Formatters.price(it)}" }
                        ?: "Новий тариф застосовується з моменту збереження.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                VpTextField(
                    form.price, onPriceChange, "Новий тариф, грн/кВт·год",
                    error = form.priceError, enabled = !form.isSaving, keyboardType = KeyboardType.Decimal,
                )
                form.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !form.isSaving) { Text(if (form.isSaving) "Збереження…" else "Зберегти") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !form.isSaving) { Text("Скасувати") } },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = Dp(0f),
    )
}

