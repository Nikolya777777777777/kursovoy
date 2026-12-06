package com.voltpoint.app.ui.user.vehicles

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.ui.components.BadgeTone
import com.voltpoint.app.ui.components.ConfirmDialog
import com.voltpoint.app.ui.components.EmptyState
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.StatusBadge
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpDropdownField
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.components.VpTextButton
import com.voltpoint.app.ui.components.VpTextField

@Composable
fun VehicleListScreen(userId: Long, onBack: () -> Unit, onAdd: () -> Unit, onEdit: (Long) -> Unit) {
    val c = LocalAppContainer.current
    val vm: VehicleListViewModel = viewModel(factory = VehicleListViewModel.factory(c.vehicleRepository, c.userPreferences, userId))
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
        title = "Мої автомобілі",
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = { IconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, contentDescription = "Додати автомобіль") } },
    ) { padding ->
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            state.errorMessage != null && state.vehicles.isEmpty() -> ErrorState(
                "Не вдалося завантажити автомобілі", state.errorMessage.orEmpty(), onRetry = vm::load,
                modifier = Modifier.padding(padding),
            )
            state.vehicles.isEmpty() -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
                EmptyState(
                    Icons.Outlined.DirectionsCar,
                    "Автомобілів ще немає",
                    "Додайте автомобіль, щоб бачити сумісні станції та розраховувати заряджання.",
                    Modifier.weight(1f),
                )
                VpPrimaryButton("Додати автомобіль", onAdd, Modifier.padding(16.dp))
            }
            else -> FormColumn(Modifier.padding(padding)) {
                state.actionError?.let { MessageBanner(it, MessageKind.Error) }
                state.vehicles.forEach { vehicle ->
                    VehicleCard(
                        vehicle = vehicle,
                        isPrimary = vehicle.id == state.primaryId,
                        busy = state.isBusy,
                        onSetPrimary = { vm.setPrimary(vehicle) },
                        onEdit = { onEdit(vehicle.id) },
                        onDelete = { vm.requestDeactivate(vehicle) },
                    )
                }
            }
        }
    }

    state.pendingDeactivation?.let { vehicle ->
        ConfirmDialog(
            title = "Видалити ${vehicle.title}?",
            message = "Автомобіль зникне зі списку. Історія бронювань і заряджань збережеться. " +
                "За наявності активних або майбутніх бронювань видалення неможливе.",
            confirmLabel = "Видалити",
            onConfirm = vm::confirmDeactivate,
            onDismiss = vm::dismissDeactivate,
            destructive = true,
        )
    }
}

@Composable
private fun VehicleCard(
    vehicle: Vehicle,
    isPrimary: Boolean,
    busy: Boolean,
    onSetPrimary: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    VpCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(vehicle.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (isPrimary) StatusBadge("Основний", BadgeTone.Positive)
        }
        Text(
            "${vehicle.connectorType.displayName} · до ${Formatters.power(vehicle.maxPowerKw)} · " +
                "акумулятор ${Formatters.editable(vehicle.batteryCapacityKwh).replace('.', ',')} кВт·год",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!isPrimary) VpTextButton("Зробити основним", onSetPrimary, enabled = !busy)
            VpTextButton("Змінити", onEdit, enabled = !busy)
            VpTextButton("Видалити", onDelete, enabled = !busy)
        }
    }
}

@Composable
fun VehicleFormScreen(vehicleId: Long?, onBack: () -> Unit, onSaved: () -> Unit) {
    val c = LocalAppContainer.current
    val vm: VehicleFormViewModel = viewModel(factory = VehicleFormViewModel.factory(c.vehicleRepository, vehicleId))
    val state by vm.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current

    LaunchedEffect(state.saved) {
        if (state.saved) {
            vm.consumeSaved()
            onSaved()
        }
    }

    VpScreen(title = if (state.isEdit) "Редагування автомобіля" else "Новий автомобіль", onBack = onBack) { padding ->
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            state.loadError != null -> ErrorState(
                "Не вдалося завантажити автомобіль", state.loadError.orEmpty(), onRetry = vm::load,
                modifier = Modifier.padding(padding),
            )
            else -> FormColumn(Modifier.padding(padding)) {
                VpCard {
                    VpTextField(state.brand, vm::onBrandChange, "Марка", error = state.brandError, enabled = !state.isSaving)
                    VpTextField(state.model, vm::onModelChange, "Модель", error = state.modelError, enabled = !state.isSaving)
                    VpTextField(
                        state.year, vm::onYearChange, "Рік випуску (необов'язково)", error = state.yearError,
                        enabled = !state.isSaving, keyboardType = KeyboardType.Number,
                    )
                }
                VpCard {
                    Text("Заряджання", style = MaterialTheme.typography.titleSmall)
                    VpTextField(
                        state.battery, vm::onBatteryChange, "Ємність акумулятора, кВт·год", error = state.batteryError,
                        enabled = !state.isSaving, keyboardType = KeyboardType.Decimal,
                    )
                    VpDropdownField(
                        label = "Тип роз'єму",
                        options = ConnectorType.entries,
                        selected = state.connector,
                        optionLabel = { it.displayName },
                        onSelect = vm::onConnectorChange,
                        error = state.connectorError,
                        enabled = !state.isSaving,
                    )
                    VpTextField(
                        state.maxPower, vm::onMaxPowerChange, "Максимальна потужність заряджання, кВт",
                        error = state.maxPowerError, enabled = !state.isSaving, keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done, onImeAction = { focus.clearFocus() },
                    )
                }
                state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
                VpPrimaryButton(
                    if (state.isEdit) "Зберегти зміни" else "Додати автомобіль",
                    { focus.clearFocus(); vm.save() },
                    loading = state.isSaving,
                )
            }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp),
        ) { content() }
    }
}
