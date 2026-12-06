package com.voltpoint.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

private fun monthQuery(): HistoryQuery {
    val today = LocalDate.now(Formatters.displayZone)
    return HistoryQuery(today.withDayOfMonth(1), today)
}

data class HistoryState(
    val loading: Boolean = true, val loadingMore: Boolean = false, val error: String? = null,
    val statistics: PersonalStatistics? = null, val statisticsError: String? = null,
    val items: List<ChargingSession> = emptyList(), val total: Int = 0, val page: Int = 0,
    val query: HistoryQuery = monthQuery(), val vehicles: List<Vehicle> = emptyList(), val vehiclesError: String? = null,
)

class HistoryViewModel(private val repository: HistoryRepository, private val vehicles: VehicleRepository) : ViewModel() {
    private val _state = MutableStateFlow(HistoryState())
    val state = _state.asStateFlow()
    private var request: Job? = null
    init { loadVehicles() }
    fun loadVehicles() {
        viewModelScope.launch {
            when (val r = vehicles.vehicles(includeInactive = true)) {
                is AppResult.Success -> _state.update { it.copy(vehicles = r.value, vehiclesError = null) }
                is AppResult.Failure -> _state.update { it.copy(vehiclesError = r.error.toUserMessage()) }
            }
        }
    }
    fun query(value: HistoryQuery) { _state.update { it.copy(query = value) }; load() }
    fun month() = query(monthQuery())
    fun load(more: Boolean = false) {
        if (more && (_state.value.loading || _state.value.loadingMore)) return
        request?.cancel()
        val q = _state.value.query
        if (q.dateFrom > q.dateTo) {
            _state.update { it.copy(loading = false, loadingMore = false, statistics = null, items = emptyList(), total = 0,
                error = "Дата початку має бути не пізнішою за дату кінця періоду", statisticsError = null) }
            return
        }
        val page = if (more) _state.value.page + 1 else 1
        _state.update { it.copy(loading = !more, loadingMore = more, error = null,
            statistics = if (more) it.statistics else null, statisticsError = if (more) it.statisticsError else null,
            items = if (more) it.items else emptyList()) }
        request = viewModelScope.launch {
            val statsRequest = if (!more) async { repository.statistics(q) } else null
            val result = repository.history(q, page)
            val stats = statsRequest?.await()
            _state.update { previous ->
                val updated = when (result) {
                    is AppResult.Success -> previous.copy(loading = false, loadingMore = false,
                        items = if (more) (previous.items + result.value.items).distinctBy { it.id } else result.value.items,
                        total = result.value.total, page = result.value.page)
                    is AppResult.Failure -> previous.copy(loading = false, loadingMore = false, error = result.error.toUserMessage())
                }
                when (stats) {
                    is AppResult.Success -> updated.copy(statistics = stats.value, statisticsError = null)
                    is AppResult.Failure -> updated.copy(statistics = null, statisticsError = stats.error.toUserMessage())
                    null -> updated
                }
            }
        }
    }
    companion object {
        fun factory(c: AppContainer) = viewModelFactory { initializer { HistoryViewModel(c.historyRepository, c.vehicleRepository) } }
    }
}

data class ReceiptState(val loading: Boolean = true, val error: String? = null,
    val receipt: ElectronicReceipt? = null, val retry: Int = 0)

class ReceiptViewModel(private val repository: HistoryRepository, private val sessionId: Long) : ViewModel() {
    private val _state = MutableStateFlow(ReceiptState())
    val state = _state.asStateFlow()
    suspend fun load() {
        _state.update { it.copy(loading = true, error = null) }
        when (val r = repository.receipt(sessionId)) {
            is AppResult.Success -> _state.update { it.copy(loading = false, receipt = r.value) }
            is AppResult.Failure -> _state.update { it.copy(loading = false, error = r.error.toUserMessage()) }
        }
    }
    fun retry() = _state.update { it.copy(retry = it.retry + 1) }
    companion object {
        fun factory(repository: HistoryRepository, id: Long) = viewModelFactory { initializer { ReceiptViewModel(repository, id) } }
    }
}
