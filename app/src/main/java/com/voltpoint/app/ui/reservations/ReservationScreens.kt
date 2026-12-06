package com.voltpoint.app.ui.reservations

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.ui.components.*

@Composable
fun ReservationListScreen(admin: Boolean, onOpen: (Long) -> Unit, actions: @Composable RowScope.() -> Unit = {},
    onOpenSession: (Long) -> Unit = {}) {
    val c = LocalAppContainer.current
    val vm: ReservationListViewModel = viewModel(factory = ReservationListViewModel.factory(c, admin))
    val s by vm.state.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf(s.query.search) }
    LaunchedEffect(Unit) { vm.load() }
    VpScreen(if (admin) "Сеанси" else "Бронювання", actions = actions) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (admin) {
                TabRow(selectedTabIndex = if (s.chargingTab) 1 else 0) {
                    Tab(selected = !s.chargingTab, onClick = { vm.chargingTab(false) }, text = { Text("Бронювання") })
                    Tab(selected = s.chargingTab, onClick = { vm.chargingTab(true) }, text = { Text("Заряджання") })
                }
            }
            if (s.chargingTab) {
                com.voltpoint.app.ui.charging.AdminChargingList(onOpen = onOpenSession)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(16.dp)) {
                    item {
                        VpDropdownField<ReservationStatus?>("Статус", listOf(null) + ReservationStatus.entries, s.query.status,
                            { it?.label ?: "Усі статуси" }, { vm.query(s.query.copy(status = it)) },
                            selectedLabel = s.query.status?.label ?: "Усі статуси")
                    }
                    if (admin) {
                        item {
                            VpDropdownField<StationSummary?>("Станція", listOf(null) + s.stations,
                                s.stations.firstOrNull { it.id == s.query.stationId },
                                { it?.let { station -> "${station.name} · ${station.cityName}" } ?: "Усі станції" },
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
                        }
                    }
                    item {
                        BookingDateField(s.query.date, { vm.query(s.query.copy(date = it)) })
                        s.query.date?.let { VpTextButton("Усі дати", { vm.query(s.query.copy(date = null)) }) }
                        VpSecondaryButton("Оновити", { vm.load() }, enabled = !s.loading && !s.loadingMore)
                    }
                    s.error?.let { message -> item { MessageBanner(message, MessageKind.Error) } }
                    if (s.loading) item { FullScreenLoading(Modifier.height(120.dp)) }
                    else {
                        if (s.items.isEmpty()) item {
                            EmptyState(Icons.AutoMirrored.Outlined.EventNote, "Бронювань не знайдено",
                                "Оберіть інші фільтри або забронюйте заряджання в каталозі станцій.")
                        }
                        items(s.items, key = { it.id }) { reservation ->
                            VpCard {
                                Text("Бронювання №${reservation.id}", style = MaterialTheme.typography.titleMedium)
                                ReservationBadge(reservation.status)
                                Text(reservation.stationName)
                                Text(reservation.vehicleName)
                                Text("${Formatters.dateTime(reservation.startAt)} — ${Formatters.dateTime(reservation.endAt)}")
                                LabeledValue("Орієнтовно", money(reservation.estimatedCost))
                                if (admin) Text("${reservation.userName} · ${reservation.userEmail}")
                                VpSecondaryButton("Деталі", { onOpen(reservation.id) })
                            }
                        }
                        if (s.items.size < s.total) item {
                            VpSecondaryButton("Завантажити ще", { vm.load(true) }, loading = s.loadingMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReservationDetailScreen(id: Long, admin: Boolean, onBack: () -> Unit, onSession: (Long) -> Unit) {
    val c = LocalAppContainer.current
    val vm: ReservationDetailViewModel = viewModel(factory = ReservationDetailViewModel.factory(c.reservationRepository, id, admin, c.chargingRepository))
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(s.openedSessionId) { s.openedSessionId?.let { vm.consumeSession(); onSession(it) } }
    VpScreen("Бронювання №$id", onBack = onBack) { padding ->
        val r = s.reservation
        when {
            s.loading -> FullScreenLoading(Modifier.padding(padding))
            r == null -> ErrorState("Не вдалося завантажити бронювання", s.error.orEmpty(), vm::load, Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                s.error?.let { item { MessageBanner(it, MessageKind.Error) } }
                item {
                    VpCard {
                        ReservationBadge(r.status)
                        LabeledValue("Станція", r.stationName)
                        LabeledValue("Адреса", r.stationAddress)
                        LabeledValue("Порт", "№${r.portNumber} · ${r.connectorType.displayName}")
                        LabeledValue("Автомобіль", r.vehicleName)
                        if (admin) {
                            LabeledValue("Клієнт", r.userName)
                            LabeledValue("Email", r.userEmail)
                        }
                        LabeledValue("Початок (Київ)", Formatters.dateTime(r.startAt))
                        LabeledValue("Кінець (Київ)", Formatters.dateTime(r.endAt))
                        LabeledValue("Заряд", "${number(r.initialSoc)}% → ${number(r.targetSoc)}%")
                        LabeledValue("Енергія від станції", "${number(r.estimatedEnergyKwh)} кВт·год")
                        r.durationMinutes?.let { LabeledValue("Розрахункова тривалість", "${number(it)} хв") }
                        r.batteryCapacityKwh?.let { LabeledValue("Ємність батареї", "${number(it)} кВт·год") }
                        r.effectivePowerKw?.let { LabeledValue("Ефективна потужність", Formatters.power(it)) }
                        r.efficiency?.let { LabeledValue("ККД", "${number(it * java.math.BigDecimal(100))}%") }
                        LabeledValue("Тариф бронювання", Formatters.price(r.pricePerKwh))
                        LabeledValue("Орієнтовна вартість", money(r.estimatedCost))
                        LabeledValue("Створено", Formatters.dateTime(r.createdAt))
                        r.cancelledAt?.let { LabeledValue("Скасовано", Formatters.dateTime(it)) }
                        r.cancellationReason?.let { LabeledValue("Причина", it) }
                        r.cancelledByUserId?.let { LabeledValue("Скасував користувач", "№$it") }
                    }
                }
                if (!admin && r.status == ReservationStatus.CONFIRMED) item {
                    VpPrimaryButton("Почати заряджання", vm::askStart, enabled = r.startWindowOpen, loading = s.saving)
                    Text("Старт: ${Formatters.dateTime(r.startAt)} — не пізніше 10 хвилин після початку та до кінця бронювання. Перед стартом перевірте актуальний стан.", style = MaterialTheme.typography.bodySmall)
                }
                r.sessionId?.let { sessionId -> item { VpPrimaryButton("Переглянути заряджання", { onSession(sessionId) }) } }
                if (r.canCancel) item {
                    VpSecondaryButton("Скасувати бронювання", vm::askCancel, destructive = true, loading = s.saving)
                }
                item { VpSecondaryButton("Оновити стан", vm::load, enabled = !s.saving) }
            }
        }
    }
    s.startPreview?.let { preview ->
        ConfirmDialog(
            title = if (preview.tariffChanged) "Тариф змінився" else "Почати заряджання?",
            message = "Актуальний тариф: ${Formatters.price(preview.estimate.pricePerKwh)}\n" +
                "Орієнтовна вартість до цілі: ${money(preview.estimate.estimatedCost)}\n" +
                "Сеанс завершиться не пізніше кінця бронювання. Підтверджуєте цей тариф?",
            confirmLabel = "Погоджуюсь, почати", onConfirm = vm::start, onDismiss = vm::dismissStart,
        )
    }
    if (s.confirm) {
        AlertDialog(
            onDismissRequest = vm::dismissCancel,
            title = { Text("Скасувати бронювання?") },
            text = { VpTextField(s.reason, vm::reason, "Причина скасування") },
            confirmButton = { TextButton(onClick = vm::cancel, enabled = s.reason.isNotBlank() && !s.saving) { Text("Скасувати бронювання") } },
            dismissButton = { TextButton(onClick = vm::dismissCancel) { Text("Залишити") } },
        )
    }
}

@Composable
private fun ReservationBadge(status: ReservationStatus) {
    val tone = when (status) {
        ReservationStatus.CONFIRMED -> BadgeTone.Neutral
        ReservationStatus.IN_PROGRESS -> BadgeTone.Positive
        ReservationStatus.COMPLETED -> BadgeTone.Positive
        ReservationStatus.CANCELLED -> BadgeTone.Negative
        ReservationStatus.EXPIRED -> BadgeTone.Warning
    }
    StatusBadge(if (status == ReservationStatus.CONFIRMED) "Підтверджено" else status.label, tone)
}
