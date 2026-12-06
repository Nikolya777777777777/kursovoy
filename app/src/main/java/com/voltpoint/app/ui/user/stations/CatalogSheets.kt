package com.voltpoint.app.ui.user.stations

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.Geo
import com.voltpoint.app.core.validation.StationValidation
import com.voltpoint.app.domain.model.CatalogFilters
import com.voltpoint.app.domain.model.CatalogSort
import com.voltpoint.app.domain.model.CatalogStation
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.ui.components.VpDropdownField
import com.voltpoint.app.ui.components.VpPrimaryButton
import com.voltpoint.app.ui.components.VpSecondaryButton
import com.voltpoint.app.ui.components.VpTextField
import java.math.BigDecimal

private val POWER_OPTIONS: List<BigDecimal?> = listOf(null, BigDecimal(22), BigDecimal(50), BigDecimal(100), BigDecimal(150))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersSheet(
    initialFilters: CatalogFilters,
    initialSort: CatalogSort,
    hasLocation: Boolean,
    primaryVehicle: Vehicle?,
    onApply: (CatalogFilters, CatalogSort) -> Unit,
    onDismiss: () -> Unit,
) {
    var connector by remember { mutableStateOf(initialFilters.connectorType) }
    var minPower by remember { mutableStateOf(initialFilters.minPowerKw) }
    var maxPriceText by remember { mutableStateOf(initialFilters.maxPrice?.let(Formatters::editable).orEmpty()) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var availableOnly by remember { mutableStateOf(initialFilters.availableOnly) }
    var compatibleOnly by remember { mutableStateOf(initialFilters.compatibleOnly && primaryVehicle != null) }
    var sort by remember { mutableStateOf(initialSort) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            Text("Фільтри та сортування", style = MaterialTheme.typography.titleMedium)

            val connectorOptions: List<ConnectorType?> = listOf<ConnectorType?>(null) + ConnectorType.entries
            VpDropdownField(
                label = "Тип роз'єму",
                options = connectorOptions,
                selected = connector,
                optionLabel = { it?.displayName ?: "Будь-який" },
                onSelect = { connector = it },
                selectedLabel = connector?.displayName ?: "Будь-який",
            )

            Text("Потужність порту", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                POWER_OPTIONS.forEach { option ->
                    SheetChip(
                        selected = minPower?.compareTo(option ?: BigDecimal.ZERO) == 0 || (minPower == null && option == null),
                        label = option?.let { "від ${it.toPlainString()} кВт" } ?: "Будь-яка",
                        onClick = { minPower = option },
                    )
                }
            }

            VpTextField(
                value = maxPriceText,
                onValueChange = { maxPriceText = it; priceError = null },
                label = "Тариф до, грн/кВт·год (необов'язково)",
                error = priceError,
                keyboardType = KeyboardType.Decimal,
            )

            SwitchRow("Лише з вільним портом зараз", availableOnly) { availableOnly = it }
            if (primaryVehicle != null) {
                SwitchRow("Сумісні з ${primaryVehicle.title} (${primaryVehicle.connectorType.displayName})", compatibleOnly) {
                    compatibleOnly = it
                }
            } else {
                Text(
                    "Додайте основний автомобіль у профілі, щоб шукати сумісні станції.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val sortOptions = CatalogSort.entries.filter { !it.needsLocation || hasLocation }
            VpDropdownField(
                label = "Сортування",
                options = sortOptions,
                selected = sort,
                optionLabel = { it.label },
                onSelect = { sort = it },
            )
            if (!hasLocation) {
                Text(
                    "Сортування за відстанню з'явиться після визначення місцезнаходження.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VpSecondaryButton(
                    text = "Скинути",
                    onClick = { onApply(CatalogFilters(), CatalogSort.NAME) },
                    modifier = Modifier.weight(1f),
                )
                VpPrimaryButton(
                    text = "Застосувати",
                    onClick = {
                        val parsedPrice = if (maxPriceText.isBlank()) null else StationValidation.price(maxPriceText)
                        if (parsedPrice?.error != null) {
                            priceError = parsedPrice.error
                        } else {
                            onApply(
                                CatalogFilters(
                                    connectorType = connector,
                                    minPowerKw = minPower,
                                    maxPrice = parsedPrice?.value,
                                    availableOnly = availableOnly,
                                    compatibleOnly = compatibleOnly,
                                ),
                                sort,
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SheetChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapStationSheet(
    station: CatalogStation,
    onDetails: () -> Unit,
    onRoute: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    station.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                AvailabilityBadge(station.availability)
            }
            Text(station.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                buildString {
                    append("Вільно ${station.portsFree} з ${station.portsTotal}")
                    station.distanceKm?.let { append(" · ").append(Geo.formatDistance(it)) }
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "${Formatters.connectors(station.connectorTypes)} · ${Formatters.powerRange(station.minPowerKw, station.maxPowerKw)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(Formatters.priceRange(station.minPrice, station.maxPrice), style = MaterialTheme.typography.bodyMedium)
            Text(
                (if (station.isOpenNow) "" else "Зачинено зараз · ") + Formatters.hours(station.hours),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                VpSecondaryButton("Маршрут", onRoute, Modifier.weight(1f))
                VpPrimaryButton("Детальніше", onDetails, Modifier.weight(1f))
            }
        }
    }
}
