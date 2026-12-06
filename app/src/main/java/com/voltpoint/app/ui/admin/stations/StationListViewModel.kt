package com.voltpoint.app.ui.admin.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.StationQuery
import com.voltpoint.app.domain.model.StationStatusFilter
import com.voltpoint.app.domain.model.StationSummary
import com.voltpoint.app.domain.repository.AdminStationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StationListUiState(
    val cities: List<City> = emptyList(),
    val query: StationQuery = StationQuery(),
    val items: List<StationSummary> = emptyList(),
    val total: Int = 0,
    val loadedPage: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,

    val errorMessage: String? = null,

    val loadMoreError: String? = null,
) {
    val canLoadMore: Boolean get() = items.size < total
}

class StationListViewModel(private val repository: AdminStationRepository) : ViewModel() {

    private val _state = MutableStateFlow(StationListUiState())
    val state: StateFlow<StationListUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun refresh() {
        if (_state.value.cities.isEmpty()) loadCities()
        reload(debounce = false)
    }

    fun onSearchChange(value: String) {
        _state.update { it.copy(query = it.query.copy(search = value)) }
        reload(debounce = true)
    }

    fun onCityChange(cityId: Long?) {
        _state.update { it.copy(query = it.query.copy(cityId = cityId)) }
        reload(debounce = false)
    }

    fun onStatusChange(status: StationStatusFilter) {
        _state.update { it.copy(query = it.query.copy(status = status)) }
        reload(debounce = false)
    }

    fun loadMore() {
        val s = _state.value
        if (s.isLoading || s.isLoadingMore || !s.canLoadMore) return
        _state.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        loadJob = viewModelScope.launch {
            when (val result = repository.stations(s.query, s.loadedPage + 1, PAGE_SIZE)) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        items = it.items + result.value.items,
                        total = result.value.total,
                        loadedPage = result.value.page,
                        isLoadingMore = false,
                    )
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoadingMore = false, loadMoreError = result.error.toUserMessage())
                }
            }
        }
    }

    private fun loadCities() {
        viewModelScope.launch {

            val result = repository.cities()
            if (result is AppResult.Success) _state.update { it.copy(cities = result.value) }
        }
    }

    private fun reload(debounce: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            val query = _state.value.query
            _state.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null, loadMoreError = null) }
            when (val result = repository.stations(query, 1, PAGE_SIZE)) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        items = result.value.items,
                        total = result.value.total,
                        loadedPage = result.value.page,
                        isLoading = false,
                    )
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoading = false, errorMessage = result.error.toUserMessage(), items = emptyList(), total = 0)
                }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 20
        private const val SEARCH_DEBOUNCE_MS = 400L

        fun factory(repository: AdminStationRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { StationListViewModel(repository) }
        }
    }
}
