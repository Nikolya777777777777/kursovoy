package com.voltpoint.app.ui.admin.stations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.core.validation.StationValidation
import com.voltpoint.app.ui.map.MapCenter
import com.voltpoint.app.ui.map.StationMap
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.FullScreenLoading
import com.voltpoint.app.ui.components.MessageBanner
import com.voltpoint.app.ui.components.MessageKind
import com.voltpoint.app.ui.components.VpCard
import com.voltpoint.app.ui.components.VpDropdownField
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.components.VpTextField

@Composable
fun StationFormScreen(stationId: Long?, onBack: () -> Unit, onSaved: (Long) -> Unit) {
    val repository = LocalAppContainer.current.adminStationRepository
    val vm: StationFormViewModel = viewModel(factory = StationFormViewModel.factory(repository, stationId))
    val state by vm.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current

    LaunchedEffect(state.savedStationId) {
        state.savedStationId?.let {
            vm.consumeSaved()
            onSaved(it)
        }
    }

    VpScreen(title = if (state.isEdit) "Редагування станції" else "Нова станція", onBack = onBack) { padding ->
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            state.loadError != null -> ErrorState(
                title = "Не вдалося завантажити дані",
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
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp),
                ) {
                    VpCard {
                        Text("Загальні дані", style = MaterialTheme.typography.titleSmall)
                        VpDropdownField(
                            label = "Місто",
                            options = state.cities,
                            selected = state.cities.firstOrNull { it.id == state.cityId },
                            optionLabel = { it.name },
                            onSelect = { vm.onCityChange(it.id) },
                            error = state.cityError,
                            enabled = !state.isSaving,
                        )
                        VpTextField(state.name, vm::onNameChange, "Назва", error = state.nameError, enabled = !state.isSaving)
                        VpTextField(state.address, vm::onAddressChange, "Адреса", error = state.addressError, enabled = !state.isSaving)
                    }
                    VpCard {
                        Text("Координати", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Натисніть на карту, щоб обрати точку, або введіть координати вручну.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val picked = remember(state.latitude, state.longitude) {
                            val lat = StationValidation.latitude(state.latitude).value
                            val lon = StationValidation.longitude(state.longitude).value
                            if (lat != null && lon != null) lat.toDouble() to lon.toDouble() else null
                        }
                        StationMap(
                            markers = emptyList(),
                            center = state.mapFocus?.let { MapCenter(it.latitude, it.longitude, it.zoom, key = it.version) },
                            pickedPoint = picked,
                            onMapTap = if (state.isSaving) null else vm::onPickCoordinates,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(MaterialTheme.shapes.medium),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            VpTextField(
                                state.latitude, vm::onLatitudeChange, "Широта", Modifier.weight(1f),
                                error = state.latitudeError, enabled = !state.isSaving, keyboardType = KeyboardType.Decimal,
                            )
                            VpTextField(
                                state.longitude, vm::onLongitudeChange, "Довгота", Modifier.weight(1f),
                                error = state.longitudeError, enabled = !state.isSaving, keyboardType = KeyboardType.Decimal,
                            )
                        }
                    }
                    VpCard {
                        Text("Графік роботи", style = MaterialTheme.typography.titleSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = state.is24h,
                                    enabled = !state.isSaving,
                                    role = Role.Switch,
                                    onValueChange = vm::on24hChange,
                                ),
                        ) {
                            Text("Цілодобово", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Switch(checked = state.is24h, onCheckedChange = null, enabled = !state.isSaving)
                        }
                        if (!state.is24h) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                VpTextField(
                                    state.opening, vm::onOpeningChange, "Відкриття (ГГ:ХХ)", Modifier.weight(1f),
                                    error = state.openingError, enabled = !state.isSaving, keyboardType = KeyboardType.Number,
                                )
                                VpTextField(
                                    state.closing, vm::onClosingChange, "Закриття (ГГ:ХХ)", Modifier.weight(1f),
                                    error = state.closingError, enabled = !state.isSaving, keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done, onImeAction = { focus.clearFocus() },
                                )
                            }
                            state.hoursError?.let { MessageBanner(it, MessageKind.Error) }
                        }
                    }
                    state.errorMessage?.let { MessageBanner(it, MessageKind.Error) }
                    VpPrimaryButton(
                        text = if (state.isEdit) "Зберегти зміни" else "Створити станцію",
                        onClick = { focus.clearFocus(); vm.save() },
                        loading = state.isSaving,
                    )
                }
            }
        }
    }
}
