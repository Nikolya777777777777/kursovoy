package com.voltpoint.app.ui.history

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.ui.charging.duration
import com.voltpoint.app.ui.components.*
import com.voltpoint.app.ui.reservations.BookingDateField
import com.voltpoint.app.ui.reservations.money
import com.voltpoint.app.ui.reservations.number

@Composable
fun UserHistoryScreen(onSession: (Long) -> Unit, onReceipt: (Long) -> Unit) {
    val c = LocalAppContainer.current
    val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.factory(c))
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }
    VpScreen("Історія") { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Період за датою завершення (Київ)", style = MaterialTheme.typography.titleSmall)
                Text("Від", style = MaterialTheme.typography.bodySmall)
                BookingDateField(s.query.dateFrom, { vm.query(s.query.copy(dateFrom = it)) })
                Text("До, включно", style = MaterialTheme.typography.bodySmall)
                BookingDateField(s.query.dateTo, { vm.query(s.query.copy(dateTo = it)) })
                VpTextButton("Поточний місяць", vm::month)
            }
            item {
                VpDropdownField<Vehicle?>("Автомобіль", listOf(null) + s.vehicles,
                    s.vehicles.firstOrNull { it.id == s.query.vehicleId },
                    { it?.let { car -> car.title + if (car.isActive) "" else " · деактивовано" } ?: "Усі автомобілі" },
                    { vm.query(s.query.copy(vehicleId = it?.id)) }, selectedLabel = if (s.query.vehicleId == null) "Усі автомобілі" else null)
                s.vehiclesError?.let {
                    MessageBanner(it, MessageKind.Error)
                    VpSecondaryButton("Повторити завантаження авто", vm::loadVehicles)
                }
            }
            item {
                VpDropdownField<ChargingStatus?>("Статус", listOf(null, ChargingStatus.COMPLETED, ChargingStatus.TERMINATED), s.query.status,
                    { it?.label ?: "Завершені та перервані" }, { vm.query(s.query.copy(status = it)) },
                    selectedLabel = s.query.status?.label ?: "Завершені та перервані")
                VpSecondaryButton("Оновити", { vm.load() }, enabled = !s.loading && !s.loadingMore)
            }
            s.error?.let { item { MessageBanner(it, MessageKind.Error) } }
            s.statisticsError?.let { item { MessageBanner("Статистика: $it", MessageKind.Error) } }
            if (s.loading) item { FullScreenLoading(Modifier.height(100.dp)) }
            else {
                s.statistics?.let { stats -> item {
                    VpCard {
                        Text("За вибраними фільтрами", style = MaterialTheme.typography.titleMedium)
                        LabeledValue("Сеансів", stats.sessionCount.toString())
                        LabeledValue("Спожито від станцій", "${number(stats.totalEnergyKwh, 3)} кВт·год")
                        LabeledValue("Симульовані витрати", "${money(stats.totalCost)} (${stats.currency})")
                        LabeledValue("Середня змодельована тривалість", duration(stats.averageSimulatedSeconds))
                        LabeledValue("Середній фактичний час", duration(stats.averageRealSeconds))
                    }
                } }
                if (s.items.isEmpty() && s.error == null) item {
                    EmptyState(Icons.Outlined.History, "Історія за цей період порожня", "Оберіть інший період або фільтри. Активні сеанси сюди не входять.")
                }
                items(s.items, key = { it.id }) { session ->
                    VpCard {
                        Text(session.stationName, style = MaterialTheme.typography.titleMedium)
                        Text(session.vehicleName)
                        Text(session.statusLabel)
                        session.endedAt?.let { LabeledValue("Завершено", Formatters.dateTime(it)) }
                        LabeledValue("Заряд", "${number(session.initialSoc)}% → ${number(session.currentSoc)}%")
                        LabeledValue("Змодельована тривалість", duration(session.simulatedElapsedSeconds))
                        LabeledValue("Енергія", "${number(session.deliveredEnergyKwh, 3)} кВт·год")
                        LabeledValue("Підсумкова вартість", money(session.currentCost))
                        VpSecondaryButton("Деталі", { onSession(session.id) })
                        VpSecondaryButton("Електронна квитанція", { onReceipt(session.id) })
                    }
                }
                if (s.items.isNotEmpty() && s.items.size < s.total) item {
                    VpSecondaryButton("Завантажити ще", { vm.load(true) }, loading = s.loadingMore)
                }
            }
        }
    }
}

@Composable
internal fun PaymentCard(payment: SimulatedPayment) {
    VpCard {
        Text("Симульована оплата", style = MaterialTheme.typography.titleMedium)
        LabeledValue("Статус", payment.statusLabel)
        LabeledValue("Платіж", "№${payment.id}")
        LabeledValue("Сума", "${money(payment.amount)} (${payment.currency})")
        LabeledValue("Дата запису оплати", Formatters.dateTime(payment.simulatedAt))
        Text("Навчальна операція. Кошти не списуються.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ReceiptScreen(sessionId: Long, onBack: () -> Unit, onHistory: () -> Unit) {
    val repository = LocalAppContainer.current.historyRepository
    val vm: ReceiptViewModel = viewModel(factory = ReceiptViewModel.factory(repository, sessionId))
    val s by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    LaunchedEffect(lifecycle, s.retry) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.load() } }
    VpScreen("Електронна квитанція", onBack = onBack) { padding ->
        val receipt = s.receipt
        when {
            s.loading -> FullScreenLoading(Modifier.padding(padding))
            s.error != null || receipt == null -> ErrorState("Квитанція недоступна", s.error.orEmpty(), vm::retry, Modifier.padding(padding))
            else -> {
                val session = receipt.session
                LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { MessageBanner(receipt.notice, MessageKind.Info) }
                    item {
                        VpCard {
                            Text("VoltPoint · ${receipt.number}", style = MaterialTheme.typography.titleMedium)
                            LabeledValue("Сеанс", "№${session.id}")
                            LabeledValue("Користувач", session.userName)
                            LabeledValue("Станція", session.stationName)
                            LabeledValue("Адреса", session.stationAddress)
                            LabeledValue("Порт", "№${session.portNumber} · ${session.connectorType.displayName}")
                            LabeledValue("Автомобіль", session.vehicleName)
                            LabeledValue("Початок (Київ)", Formatters.dateTime(session.startedAt))
                            session.endedAt?.let { LabeledValue("Завершення (Київ)", Formatters.dateTime(it)) }
                            LabeledValue("Заряд", "${number(session.initialSoc)}% → ${number(session.currentSoc)}%")
                            LabeledValue("Енергія від станції", "${number(session.deliveredEnergyKwh, 4)} кВт·год")
                            LabeledValue("Історичний тариф", Formatters.price(session.tariffSnapshot))
                            LabeledValue("Змодельована тривалість", duration(session.simulatedElapsedSeconds))
                            LabeledValue("Фактичний час демонстрації", duration(session.realElapsedSeconds))
                            LabeledValue("Швидкість симуляції", "${session.simulationSpeed}×")
                            LabeledValue("Підсумкова вартість", money(session.currentCost))
                            LabeledValue("Причина завершення", session.reasonLabel)
                            session.endComment?.let { LabeledValue("Коментар", it) }
                        }
                    }
                    session.payment?.let { item { PaymentCard(it) } }
                    item {
                        VpPrimaryButton("Поділитися квитанцією", {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "VoltPoint · ${receipt.number}")
                                putExtra(Intent.EXTRA_TEXT, receipt.shareText())
                            }
                            try { context.startActivity(Intent.createChooser(send, "Поділитися квитанцією")) }
                            catch (_: ActivityNotFoundException) { Toast.makeText(context, "Немає застосунку для поширення тексту", Toast.LENGTH_SHORT).show() }
                        })
                        VpSecondaryButton("До історії", onHistory)
                    }
                }
            }
        }
    }
}

private fun ElectronicReceipt.shareText(): String = buildString {
    val s = session
    appendLine("VoltPoint · квитанція $number")
    appendLine(notice)
    appendLine("Сеанс №${s.id}; користувач: ${s.userName}")
    appendLine("Станція: ${s.stationName}; ${s.stationAddress}")
    appendLine("Порт №${s.portNumber}, ${s.connectorType.displayName}; авто: ${s.vehicleName}")
    appendLine("Початок (Київ): ${Formatters.dateTime(s.startedAt)}")
    s.endedAt?.let { appendLine("Завершення (Київ): ${Formatters.dateTime(it)}") }
    appendLine("Заряд: ${number(s.initialSoc)}% → ${number(s.currentSoc)}%")
    appendLine("Енергія від станції: ${number(s.deliveredEnergyKwh, 4)} кВт·год")
    appendLine("Тариф: ${Formatters.price(s.tariffSnapshot)}")
    appendLine("Змодельована тривалість: ${duration(s.simulatedElapsedSeconds)}")
    appendLine("Фактичний час демонстрації: ${duration(s.realElapsedSeconds)} (${s.simulationSpeed}×)")
    appendLine("Підсумкова вартість: ${money(s.currentCost)}")
    appendLine("Завершення: ${s.reasonLabel}")
    s.payment?.let {
        appendLine("Симульований платіж №${it.id}: ${it.statusLabel}, ${money(it.amount)} (${it.currency})")
        appendLine("Дата запису оплати (Київ): ${Formatters.dateTime(it.simulatedAt)}")
    }
}
