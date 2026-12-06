package com.voltpoint.app.ui.reservations

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.ui.components.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal fun number(value: BigDecimal, scale: Int = 2): String =
    value.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
internal fun money(value: BigDecimal) = value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " грн"

@Composable
fun BookingStartScreen(userId: Long, stationId: Long, portId: Long, onBack: () -> Unit,
    onSaved: (Long) -> Unit, onVehicles: () -> Unit) {
    val c = LocalAppContainer.current
    val vm: BookingViewModel = viewModel(factory = BookingViewModel.factory(c, userId, stationId, portId))
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.savedId) {
        s.savedId?.let { vm.consumeSaved(); onSaved(it) }
    }
    VpScreen("Бронювання", onBack = onBack) { padding ->
        when {
            s.loading -> FullScreenLoading(Modifier.padding(padding))
            s.station == null -> ErrorState("Не вдалося відкрити бронювання", s.error.orEmpty(), vm::load, Modifier.padding(padding))
            else -> Column(Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                s.error?.let { MessageBanner(it, MessageKind.Error) }
                VpCard {
                    Text(s.station!!.station.name, style = MaterialTheme.typography.titleMedium)
                    Text(s.station!!.station.address)
                    LabeledValue("Графік", Formatters.hours(s.station!!.station.hours))
                }
                if (s.vehicles.isEmpty()) {
                    MessageBanner("Для бронювання додайте автомобіль у профілі.", MessageKind.Info)
                    VpPrimaryButton("Мої автомобілі", onVehicles)
                    VpSecondaryButton("Оновити автомобілі", vm::load)
                } else {
                    VpDropdownField("Автомобіль", s.vehicles, s.vehicle, { it.title }, vm::vehicle, enabled = !s.saving)
                    VpDropdownField("Сумісний порт", s.ports, s.port,
                        { "№${it.portNumber} · ${it.connectorType.displayName} · ${Formatters.power(it.powerKw)}" },
                        vm::port, enabled = !s.saving)
                    if (s.ports.isEmpty()) Text("Немає робочих сумісних портів із тарифом")
                    VpTextField(s.initialSoc, vm::initial, "Поточний заряд, %", enabled = !s.saving, keyboardType = KeyboardType.Decimal)
                    VpTextField(s.targetSoc, vm::target, "Бажаний заряд, %", enabled = !s.saving, keyboardType = KeyboardType.Decimal)
                    BookingDateField(s.date, vm::date, enabled = !s.saving, futureOnly = true)
                    Text("Дата й час — за Києвом", style = MaterialTheme.typography.bodySmall)
                    VpPrimaryButton("Розрахувати та показати час", vm::calculate,
                        enabled = s.port != null && !s.saving, loading = s.calculating)
                    s.availability?.let { availability ->
                        EstimateCard(availability.estimate)
                        if (availability.starts.isEmpty()) {
                            MessageBanner("Для цього заряду немає доступного часу на обрану дату. Оберіть іншу дату або порт.", MessageKind.Info)
                        } else {
                            VpDropdownField("Доступний час початку", availability.starts, s.start,
                                { Formatters.dateTime(it) }, vm::start, enabled = !s.saving)
                            s.start?.let { start ->
                                LabeledValue("Завершення бронювання", Formatters.dateTime(start.plusSeconds(availability.estimate.reservedMinutes * 60L)))
                            }
                            VpPrimaryButton("Підтвердити бронювання", vm::askConfirm,
                                enabled = s.start != null, loading = s.saving)
                        }
                    }
                }
            }
        }
    }
    if (s.confirm) {
        val estimate = s.availability?.estimate
        ConfirmDialog("Підтвердити бронювання?",
            "${s.vehicle?.title}\nПорт №${s.port?.portNumber}\n${s.start?.let(Formatters::dateTime)}\n" +
                "Орієнтовна вартість: ${estimate?.estimatedCost?.let(::money)}\nТариф при старті може змінитися.",
            "Забронювати", vm::save, vm::dismissConfirm)
    }
}

@Composable
internal fun EstimateCard(estimate: ChargingEstimate) {
    VpCard {
        Text("Розрахунок заряджання", style = MaterialTheme.typography.titleMedium)
        LabeledValue("Енергія для батареї", "${number(estimate.batteryEnergyKwh)} кВт·год")
        LabeledValue("Енергія від станції", "${number(estimate.stationEnergyKwh)} кВт·год")
        LabeledValue("Ефективна потужність", Formatters.power(estimate.effectivePowerKw))
        LabeledValue("ККД", "${number(estimate.efficiency * BigDecimal(100))}%")
        LabeledValue("Розрахункова тривалість", "${number(estimate.durationMinutes)} хв")
        LabeledValue("Інтервал бронювання", "${estimate.reservedMinutes} хв")
        LabeledValue("Тариф", Formatters.price(estimate.pricePerKwh))
        LabeledValue("Орієнтовна вартість", money(estimate.estimatedCost))
    }
}

@Composable
internal fun BookingDateField(value: LocalDate?, onChange: (LocalDate) -> Unit, enabled: Boolean = true, futureOnly: Boolean = false) {
    val context = LocalContext.current
    VpSecondaryButton(value?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: "Обрати дату", {
        val current = value ?: LocalDate.now(Formatters.displayZone)
        val dialog = DatePickerDialog(context, { _, year, month, day -> onChange(LocalDate.of(year, month + 1, day)) },
            current.year, current.monthValue - 1, current.dayOfMonth)
        if (futureOnly) {
            val today = LocalDate.now(Formatters.displayZone)
            dialog.datePicker.minDate = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            dialog.datePicker.maxDate = today.plusDays(90).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        dialog.show()
    }, enabled = enabled)
}
