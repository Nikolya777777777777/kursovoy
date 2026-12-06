package com.voltpoint.app.ui.charging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class ChargingDetailState(
    val loading: Boolean = true, val saving: Boolean = false, val error: String? = null,
    val session: ChargingSession? = null, val confirm: Boolean = false, val reason: String = "",
    val retry: Int = 0,
)

class ChargingDetailViewModel(private val repository: ChargingRepository, private val id: Long,
    private val admin: Boolean) : ViewModel() {
    private val _state = MutableStateFlow(ChargingDetailState())
    val state = _state.asStateFlow()
    private var revision = 0

    suspend fun observe() {
        while (currentCoroutineContext().isActive) {
            if (!_state.value.saving) {
                val before = revision
                when (val result = repository.session(id, admin)) {
                    is AppResult.Success -> if (before == revision) _state.update {
                        it.copy(loading = false, error = null, session = result.value)
                    }
                    is AppResult.Failure -> if (before == revision) _state.update {
                        it.copy(loading = false, error = result.error.toUserMessage())
                    }
                }
                if (_state.value.session?.isActive == false) return
            }
            delay(2500)
        }
    }
    fun retry() = _state.update { it.copy(retry = it.retry + 1) }
    fun askStop() { if (!_state.value.saving) _state.update { it.copy(confirm = true, reason = "") } }
    fun dismiss() = _state.update { it.copy(confirm = false) }
    fun reason(value: String) = _state.update { it.copy(reason = value.take(500)) }
    fun stop() {
        val s = _state.value
        if (s.saving || (admin && s.reason.isBlank())) return
        revision++
        _state.update { it.copy(saving = true, confirm = false, error = null) }
        viewModelScope.launch {
            val result = if (admin) repository.terminate(id, s.reason.trim()) else repository.stop(id)
            revision++
            when (result) {
                is AppResult.Success -> _state.update { it.copy(saving = false, session = result.value, loading = false) }
                is AppResult.Failure -> _state.update { it.copy(saving = false, error = result.error.toUserMessage()) }
            }
        }
    }
    companion object {
        fun factory(repository: ChargingRepository, id: Long, admin: Boolean) = viewModelFactory {
            initializer { ChargingDetailViewModel(repository, id, admin) }
        }
    }
}

data class ActiveChargingState(val loading: Boolean = true, val error: String? = null,
    val session: ChargingSession? = null, val retry: Int = 0)

class ActiveChargingViewModel(private val repository: ChargingRepository) : ViewModel() {
    private val _state = MutableStateFlow(ActiveChargingState())
    val state = _state.asStateFlow()
    suspend fun refresh() {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.active()) {
            is AppResult.Success -> _state.update { it.copy(loading = false, session = result.value) }
            is AppResult.Failure -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
        }
    }
    fun retry() = _state.update { it.copy(retry = it.retry + 1) }
    companion object {
        fun factory(repository: ChargingRepository) = viewModelFactory { initializer { ActiveChargingViewModel(repository) } }
    }
}

data class ChargingListState(
    val loading: Boolean = true, val loadingMore: Boolean = false, val error: String? = null,
    val items: List<ChargingSession> = emptyList(), val total: Int = 0, val page: Int = 0,
    val query: ChargingQuery = ChargingQuery(status = ChargingStatus.ACTIVE),
    val stations: List<StationSummary> = emptyList(), val stationError: String? = null,
)

class ChargingListViewModel(private val repository: ChargingRepository,
    private val stations: AdminStationRepository) : ViewModel() {
    private val _state = MutableStateFlow(ChargingListState())
    val state = _state.asStateFlow()
    private var request: Job? = null
    init { loadStations() }
    fun loadStations() {
        viewModelScope.launch {
            val all = mutableListOf<StationSummary>()
            var page = 1
            while (true) {
                when (val result = stations.stations(StationQuery(), page, 100)) {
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
    fun query(query: ChargingQuery) { _state.update { it.copy(query = query) }; load() }
    fun load(more: Boolean = false) {
        if (more && (_state.value.loading || _state.value.loadingMore)) return
        request?.cancel()
        val query = _state.value.query
        val page = if (more) _state.value.page + 1 else 1
        _state.update { it.copy(loading = !more, loadingMore = more, error = null) }
        request = viewModelScope.launch {
            when (val result = repository.sessions(query, page)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, loadingMore = false,
                    items = if (more) (it.items + result.value.items).distinctBy { row -> row.id } else result.value.items,
                    total = result.value.total, page = result.value.page) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, loadingMore = false, error = result.error.toUserMessage()) }
            }
        }
    }
    companion object {
        fun factory(c: AppContainer) = viewModelFactory { initializer { ChargingListViewModel(c.chargingRepository, c.adminStationRepository) } }
    }
}
