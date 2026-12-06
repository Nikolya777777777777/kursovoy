package com.voltpoint.app.ui.charging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.ui.components.*
import com.voltpoint.app.ui.reservations.BookingDateField
import com.voltpoint.app.ui.reservations.money
import com.voltpoint.app.ui.reservations.number
import java.math.BigDecimal

internal fun duration(seconds: BigDecimal): String {
    val total = seconds.toLong().coerceAtLeast(0)
    return "%d:%02d:%02d".format(total / 3600, total % 3600 / 60, total % 60)
}

@Composable
fun ChargingDetailScreen(id: Long, admin: Boolean, onBack: () -> Unit,
    onReceipt: (Long) -> Unit = {}, onHistory: () -> Unit = {}) {
    val repository = LocalAppContainer.current.chargingRepository
    val vm: ChargingDetailViewModel = viewModel(factory = ChargingDetailViewModel.factory(repository, id, admin))
    val s by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, s.retry) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.observe() }
    }
    VpScreen("Заряджання №$id", onBack = onBack) { padding ->
        val session = s.session
        when {
            s.loading -> FullScreenLoading(Modifier.padding(padding))
            session == null -> ErrorState("Не вдалося завантажити сеанс", s.error.orEmpty(), vm::retry, Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                s.error?.let { message -> item {
                    MessageBanner("$message Показано останні отримані дані.", MessageKind.Error)
                } }
                item {
                    VpCard {
                        Text(session.statusLabel, style = MaterialTheme.typography.titleMedium)
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { (session.currentSoc.toFloat() / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.size(164.dp), strokeWidth = 10.dp,
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${number(session.currentSoc, 1)}%", style = MaterialTheme.typography.headlineMedium)
                                Text("Ціль ${number(session.targetSoc)}%")
                            }
                        }
                        LabeledValue("Потужність сеансу", Formatters.power(session.effectivePowerKw))
                        LabeledValue("Енергія від станції", "${number(session.deliveredEnergyKwh, 3)} кВт·год")
                        LabeledValue(if (session.isActive) "Поточна вартість" else "Підсумкова вартість", money(session.currentCost))
                        LabeledValue("Змодельована тривалість", duration(session.simulatedElapsedSeconds))
                        LabeledValue("Фактичний час демонстрації", duration(session.realElapsedSeconds))
                        if (session.isActive) {
                            LabeledValue("Залишок у демонстрації", duration(session.remainingRealSeconds))
                            LabeledValue("Залишок змодельованого часу", duration(session.remainingSimulatedSeconds))
                            LabeledValue("Очікуване завершення", Formatters.dateTime(session.expectedEndAt))
                        } else {
                            LabeledValue("Причина завершення", session.reasonLabel)
                            session.endComment?.let { LabeledValue("Коментар", it) }
                        }
                        Text("Серверна симуляція ${session.simulationSpeed}×", style = MaterialTheme.typography.bodySmall)
                        Text("Стан на ${Formatters.dateTime(session.serverNow)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    VpCard {
                        LabeledValue("Автомобіль", session.vehicleName)
                        LabeledValue("Станція", session.stationName)
                        LabeledValue("Адреса", session.stationAddress)
                        LabeledValue("Порт", "№${session.portNumber} · ${session.connectorType.displayName}")
                        if (admin) {
                            LabeledValue("Клієнт", "${session.userName} (№${session.userId})")
                            LabeledValue("Email", session.userEmail)
                        }
                        LabeledValue("Бронювання", "№${session.reservationId}")
                        LabeledValue("Початковий заряд", "${number(session.initialSoc)}%")
                        LabeledValue("Ємність батареї", "${number(session.batteryCapacityKwh)} кВт·год")
                        LabeledValue("ККД", "${number(session.efficiency * BigDecimal(100))}%")
                        LabeledValue("Зафіксований тариф", Formatters.price(session.tariffSnapshot))
                        LabeledValue("Початок", Formatters.dateTime(session.startedAt))
                        session.endedAt?.let { LabeledValue("Завершення", Formatters.dateTime(it)) }
                        LabeledValue("Кінець бронювання", Formatters.dateTime(session.reservationEndAt))
                    }
                }
                if (session.isActive) item {
                    VpSecondaryButton(if (admin) "Примусово завершити" else "Завершити заряджання", vm::askStop,
                        destructive = true, loading = s.saving)
                }
                if (!session.isActive) {
                    session.payment?.let { payment -> item { com.voltpoint.app.ui.history.PaymentCard(payment) } }
                    if (session.payment == null) item { MessageBanner("Інформація про симульовану оплату ще недоступна. Оновіть стан.", MessageKind.Info) }
                    if (!admin) item {
                        VpPrimaryButton("Електронна квитанція", { onReceipt(session.id) }, enabled = session.payment != null)
                        VpSecondaryButton("До історії", onHistory)
                    }
                }
                item { VpSecondaryButton("Оновити стан", vm::retry, enabled = !s.saving) }
            }
        }
    }
    if (s.confirm) {
        if (admin) {
            AlertDialog(onDismissRequest = vm::dismiss, title = { Text("Примусово завершити сеанс?") },
                text = { VpTextField(s.reason, vm::reason, "Причина завершення") },
                confirmButton = { TextButton(onClick = vm::stop, enabled = s.reason.isNotBlank() && !s.saving) { Text("Завершити") } },
                dismissButton = { TextButton(onClick = vm::dismiss) { Text("Залишити") } })
        } else ConfirmDialog("Завершити заряджання?", "Сервер збереже фактично отриману енергію, заряд та вартість.",
            "Завершити", vm::stop, vm::dismiss, destructive = true)
    }
}

@Composable
fun ActiveChargingBlock(onOpen: (Long) -> Unit) {
    val repository = LocalAppContainer.current.chargingRepository
    val vm: ActiveChargingViewModel = viewModel(factory = ActiveChargingViewModel.factory(repository))
    val s by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, s.retry) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.refresh() }
    }
    when {
        s.loading -> FullScreenLoading(Modifier.height(100.dp))
        s.error != null -> {
            MessageBanner(s.error.orEmpty(), MessageKind.Error)
            VpSecondaryButton("Повторити", vm::retry)
        }
        else -> {
            val session = s.session
            VpCard {
                Text("Активне заряджання", style = MaterialTheme.typography.titleMedium)
                if (session != null) {
                    Text(session.stationName)
                    Text(session.vehicleName)
                    LabeledValue("Заряд", "${number(session.currentSoc, 1)}% → ${number(session.targetSoc)}%")
                    LabeledValue("Вартість", money(session.currentCost))
                    VpPrimaryButton("Перейти до сеансу", { onOpen(session.id) })
                } else Text("Зараз активного сеансу немає")
                VpSecondaryButton("Оновити", vm::retry)
            }
        }
    }
}

@Composable
fun AdminChargingList(onOpen: (Long) -> Unit) {
    val c = LocalAppContainer.current
    val vm: ChargingListViewModel = viewModel(factory = ChargingListViewModel.factory(c))
    val s by vm.state.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf(s.query.search) }
    LaunchedEffect(Unit) { vm.load() }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(16.dp)) {
        item {
            VpDropdownField<ChargingStatus?>("Статус", listOf(null) + ChargingStatus.entries, s.query.status,
                { it?.label ?: "Усі сеанси" }, { vm.query(s.query.copy(status = it)) },
                selectedLabel = s.query.status?.label ?: "Усі сеанси")
        }
        item {
            VpDropdownField<StationSummary?>("Станція", listOf(null) + s.stations,
                s.stations.firstOrNull { it.id == s.query.stationId },
                { it?.let { row -> "${row.name} · ${row.cityName}" } ?: "Усі станції" },
                { vm.query(s.query.copy(stationId = it?.id)) },
                selectedLabel = if (s.query.stationId == null) "Усі станції" else null)
            s.stationError?.let {
                MessageBanner(it, MessageKind.Error)
                VpSecondaryButton("Повторити завантаження станцій", vm::loadStations)
            }
        }
        item {
            VpTextField(search, { search = it }, "Пошук: клієнт, автомобіль, станція")
            VpSecondaryButton("Знайти", { vm.query(s.query.copy(search = search)) })
            BookingDateField(s.query.date, { vm.query(s.query.copy(date = it)) })
            s.query.date?.let { VpTextButton("Усі дати", { vm.query(s.query.copy(date = null)) }) }
            VpSecondaryButton("Оновити", { vm.load() }, enabled = !s.loading && !s.loadingMore)
        }
        s.error?.let { item { MessageBanner(it, MessageKind.Error) } }
        if (s.loading) item { FullScreenLoading(Modifier.height(100.dp)) }
        else {
            if (s.items.isEmpty()) item { EmptyState(Icons.Outlined.ElectricBolt, "Сеансів не знайдено", "Оберіть інші фільтри або оновіть дані.") }
            items(s.items, key = { it.id }) { session ->
                VpCard {
                    Text("Сеанс №${session.id} · ${session.statusLabel}", style = MaterialTheme.typography.titleMedium)
                    Text(session.stationName)
                    Text("${session.userName} · ${session.vehicleName}")
                    Text(Formatters.dateTime(session.startedAt))
                    LabeledValue("Заряд", "${number(session.currentSoc, 1)}%")
                    LabeledValue("Енергія", "${number(session.deliveredEnergyKwh)} кВт·год")
                    LabeledValue("Вартість", money(session.currentCost))
                    VpSecondaryButton("Деталі", { onOpen(session.id) })
                }
            }
            if (s.items.size < s.total) item { VpSecondaryButton("Завантажити ще", { vm.load(true) }, loading = s.loadingMore) }
        }
    }
}
