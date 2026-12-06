package com.voltpoint.app.ui.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ReservationListState(
    val loading: Boolean = true, val loadingMore: Boolean = false, val error: String? = null,
    val items: List<Reservation> = emptyList(), val total: Int = 0, val page: Int = 0,
    val query: ReservationQuery = ReservationQuery(),
    val stations: List<StationSummary> = emptyList(), val stationError: String? = null,
    val chargingTab: Boolean = false,
)

class ReservationListViewModel(private val repository: ReservationRepository,
    private val adminStations: AdminStationRepository, private val admin: Boolean) : ViewModel() {
    private val _state = MutableStateFlow(ReservationListState())
    val state = _state.asStateFlow()
    private var request: Job? = null

    init {
        if (admin) loadStations()
    }
    fun loadStations() {
        viewModelScope.launch {
            val all = mutableListOf<StationSummary>()
            var page = 1
            while (true) {
                when (val result = adminStations.stations(StationQuery(), page, 100)) {
                    is AppResult.Success -> {
                        all.addAll(result.value.items)
                        if (all.size >= result.value.total || result.value.items.isEmpty()) break
                        page++
                    }
                    is AppResult.Failure -> {
                        _state.update { it.copy(stationError = result.error.toUserMessage()) }
                        return@launch
                    }
                }
            }
            _state.update { it.copy(stations = all, stationError = null) }
        }
    }
    fun query(value: ReservationQuery) {
        _state.update { it.copy(query = value) }
        load()
    }
    fun chargingTab(value: Boolean) = _state.update { it.copy(chargingTab = value) }
    fun load(more: Boolean = false) {
        if (more && (_state.value.loading || _state.value.loadingMore)) return
        request?.cancel()
        val query = _state.value.query
        val page = if (more) _state.value.page + 1 else 1
        _state.update { it.copy(loading = !more, loadingMore = more, error = null) }
        request = viewModelScope.launch {
            when (val result = repository.reservations(admin, query, page)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, loadingMore = false,
                    items = if (more) (it.items + result.value.items).distinctBy { row -> row.id } else result.value.items,
                    total = result.value.total, page = result.value.page) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, loadingMore = false, error = result.error.toUserMessage()) }
            }
        }
    }
    companion object {
        fun factory(c: AppContainer, admin: Boolean) = viewModelFactory {
            initializer { ReservationListViewModel(c.reservationRepository, c.adminStationRepository, admin) }
        }
    }
}

data class ReservationDetailState(
    val loading: Boolean = true, val saving: Boolean = false, val error: String? = null,
    val reservation: Reservation? = null, val confirm: Boolean = false, val reason: String = "",
    val startPreview: StartPreview? = null, val openedSessionId: Long? = null,
)

class ReservationDetailViewModel(private val repository: ReservationRepository, private val id: Long,
    private val admin: Boolean, private val charging: ChargingRepository) : ViewModel() {
    private val _state = MutableStateFlow(ReservationDetailState())
    val state = _state.asStateFlow()
    fun load() {
        if (_state.value.saving) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.reservation(id, admin)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, reservation = result.value) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
            }
        }
    }
    fun askCancel() = _state.update { it.copy(confirm = true, reason = "", error = null) }
    fun dismissCancel() = _state.update { it.copy(confirm = false) }
    fun reason(value: String) = _state.update { it.copy(reason = value.take(500)) }
    fun askStart() {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true, error = null, startPreview = null) }
        viewModelScope.launch {
            when (val result = charging.preview(id)) {
                is AppResult.Success -> {
                    val preview = result.value
                    _state.update { it.copy(saving = false,
                        openedSessionId = preview.sessionId,
                        startPreview = preview.takeIf { p -> p.sessionId == null && p.startAllowed },
                        error = if (preview.sessionId == null && !preview.startAllowed) "Зараз початок недоступний. Оновіть стан бронювання та перевірте час старту" else null) }
                }
                is AppResult.Failure -> _state.update { it.copy(saving = false, error = result.error.toUserMessage()) }
            }
        }
    }
    fun dismissStart() = _state.update { it.copy(startPreview = null) }
    fun start() {
        val s = _state.value
        val preview = s.startPreview ?: return
        if (s.saving) return
        _state.update { it.copy(saving = true, startPreview = null, error = null) }
        viewModelScope.launch {
            when (val result = charging.start(id, preview.estimate.tariffId)) {
                is AppResult.Success -> _state.update { it.copy(saving = false, openedSessionId = result.value.id) }
                is AppResult.Failure -> {
                    val latest = repository.reservation(id, admin)
                    _state.update { it.copy(saving = false, error = result.error.toUserMessage(),
                        reservation = (latest as? AppResult.Success)?.value ?: it.reservation) }
                }
            }
        }
    }
    fun consumeSession() = _state.update { it.copy(openedSessionId = null) }
    fun cancel() {
        val s = _state.value
        if (s.saving || s.reason.isBlank()) return
        _state.update { it.copy(saving = true, confirm = false, error = null) }
        viewModelScope.launch {
            when (val result = repository.cancel(id, admin, s.reason.trim())) {
                is AppResult.Success -> _state.update { it.copy(saving = false, reservation = result.value) }
                is AppResult.Failure -> {

                    val latest = repository.reservation(id, admin)
                    _state.update { it.copy(saving = false, error = result.error.toUserMessage(),
                        reservation = (latest as? AppResult.Success)?.value ?: it.reservation) }
                }
            }
        }
    }
    companion object {
        fun factory(repository: ReservationRepository, id: Long, admin: Boolean, charging: ChargingRepository) = viewModelFactory {
            initializer { ReservationDetailViewModel(repository, id, admin, charging) }
        }
    }
}
