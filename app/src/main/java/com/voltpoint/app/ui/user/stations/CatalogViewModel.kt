package com.voltpoint.app.ui.user.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.Geo
import com.voltpoint.app.core.location.LocationProvider
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.domain.model.CatalogFilters
import com.voltpoint.app.domain.model.CatalogQuery
import com.voltpoint.app.domain.model.CatalogSort
import com.voltpoint.app.domain.model.CatalogStation
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.UserLocation
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.domain.repository.CatalogRepository
import com.voltpoint.app.domain.repository.UserPreferencesRepository
import com.voltpoint.app.domain.repository.VehicleRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CatalogMode { LIST, MAP }

enum class LocationState { IDLE, REQUESTING, AVAILABLE, DENIED, UNAVAILABLE }

data class CatalogUiState(
    val cities: List<City> = emptyList(),
    val citiesError: String? = null,
    val cityId: Long? = null,
    val search: String = "",
    val filters: CatalogFilters = CatalogFilters(),
    val sort: CatalogSort = CatalogSort.NAME,
    val mode: CatalogMode = CatalogMode.LIST,
    val primaryVehicle: Vehicle? = null,
    val location: UserLocation? = null,
    val locationState: LocationState = LocationState.IDLE,

    val nearestCity: Pair<City, Double>? = null,
    val items: List<CatalogStation> = emptyList(),
    val total: Int = 0,
    val loadedPage: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val loadMoreError: String? = null,
    val mapItems: List<CatalogStation> = emptyList(),
    val mapLoading: Boolean = false,
    val mapError: String? = null,
    val selectedMapStation: CatalogStation? = null,
    val showFilters: Boolean = false,
) {
    val selectedCity: City? get() = cities.firstOrNull { it.id == cityId }
    val canLoadMore: Boolean get() = items.size < total
}

class CatalogViewModel(
    private val catalog: CatalogRepository,
    private val vehicles: VehicleRepository,
    private val preferences: UserPreferencesRepository,
    private val locationProvider: LocationProvider,
    private val userId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    private var listJob: Job? = null
    private var mapJob: Job? = null

    fun refresh() {
        viewModelScope.launch {
            if (_state.value.cities.isEmpty() && !loadCities()) return@launch
            val storedCity = preferences.selectedCityId()
            if (_state.value.cities.any { it.id == storedCity }) {
                _state.update { it.copy(cityId = storedCity) }
            }
            loadPrimaryVehicle()
            reload(debounce = false)
        }
    }

    private suspend fun loadCities(): Boolean = when (val result = catalog.cities()) {
        is AppResult.Success -> {
            val cities = result.value
            val stored = preferences.selectedCityId()?.takeIf { id -> cities.any { it.id == id } }
            _state.update { it.copy(cities = cities, citiesError = null, cityId = stored ?: cities.firstOrNull()?.id) }
            true
        }
        is AppResult.Failure -> {
            _state.update { it.copy(citiesError = result.error.toUserMessage()) }
            false
        }
    }

    private suspend fun loadPrimaryVehicle() {
        val primaryId = preferences.primaryVehicleId(userId)
        if (primaryId == null) {
            _state.update { it.copy(primaryVehicle = null, filters = it.filters.copy(compatibleOnly = false)) }
            return
        }
        when (val result = vehicles.vehicles()) {
            is AppResult.Success -> {
                val vehicle = result.value.firstOrNull { it.id == primaryId }
                if (vehicle == null) preferences.setPrimaryVehicleId(userId, null)  
                _state.update {
                    it.copy(
                        primaryVehicle = vehicle,
                        filters = if (vehicle == null) it.filters.copy(compatibleOnly = false) else it.filters,
                    )
                }
            }
            is AppResult.Failure -> Unit  
        }
    }

    fun retryCities() = refresh()

    fun onCitySelected(id: Long) {
        preferences.setSelectedCityId(id)
        _state.update { it.copy(cityId = id, selectedMapStation = null, nearestCity = null) }
        reload(debounce = false)
    }

    fun onSearchChange(value: String) {
        _state.update { it.copy(search = value) }
        reload(debounce = true)
    }

    fun setMode(mode: CatalogMode) {
        _state.update { it.copy(mode = mode, selectedMapStation = null) }
        if (mode == CatalogMode.MAP) loadMap()
    }

    fun openFilters() = _state.update { it.copy(showFilters = true) }

    fun closeFilters() = _state.update { it.copy(showFilters = false) }

    fun applyFilters(filters: CatalogFilters, sort: CatalogSort) {
        val safeSort = if (sort.needsLocation && _state.value.location == null) CatalogSort.NAME else sort
        val safeFilters = if (_state.value.primaryVehicle == null) filters.copy(compatibleOnly = false) else filters
        _state.update { it.copy(filters = safeFilters, sort = safeSort, showFilters = false) }
        reload(debounce = false)
    }

    fun onMarkerClick(stationId: Long) =
        _state.update { s -> s.copy(selectedMapStation = s.mapItems.firstOrNull { it.id == stationId }) }

    fun dismissMapStation() = _state.update { it.copy(selectedMapStation = null) }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) requestLocation() else _state.update { it.copy(locationState = LocationState.DENIED) }
    }

    fun requestLocation() {
        if (_state.value.locationState == LocationState.REQUESTING) return
        _state.update { it.copy(locationState = LocationState.REQUESTING) }
        viewModelScope.launch {
            val location = locationProvider.currentLocation()
            if (location == null) {
                _state.update { it.copy(locationState = LocationState.UNAVAILABLE) }
                return@launch
            }
            val nearest = Geo.nearestCity(_state.value.cities, location)
            _state.update {
                it.copy(
                    location = location,
                    locationState = LocationState.AVAILABLE,
                    nearestCity = nearest?.takeIf { (city, _) -> city.id != it.cityId },
                )
            }
            reload(debounce = false)
        }
    }

    fun acceptNearestCity() {
        _state.value.nearestCity?.first?.let { onCitySelected(it.id) }
    }

    fun dismissNearestCity() = _state.update { it.copy(nearestCity = null) }

    fun dismissLocationMessage() = _state.update {
        if (it.locationState == LocationState.DENIED || it.locationState == LocationState.UNAVAILABLE) {
            it.copy(locationState = LocationState.IDLE)
        } else {
            it
        }
    }

    private fun query(): CatalogQuery {
        val s = _state.value
        return CatalogQuery(
            cityId = s.cityId,
            search = s.search,
            filters = s.filters,
            sort = s.sort,
            vehicleId = s.primaryVehicle?.id,
            location = s.location,
        )
    }

    private fun reload(debounce: Boolean) {
        listJob?.cancel()
        listJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            _state.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null, loadMoreError = null) }
            when (val result = catalog.stations(query(), 1, PAGE_SIZE)) {
                is AppResult.Success -> _state.update {
                    it.copy(items = result.value.items, total = result.value.total, loadedPage = 1, isLoading = false)
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoading = false, items = emptyList(), total = 0, errorMessage = result.error.toUserMessage())
                }
            }
        }
        if (_state.value.mode == CatalogMode.MAP) loadMap(debounce)
    }

    fun loadMore() {
        val s = _state.value
        if (s.isLoading || s.isLoadingMore || !s.canLoadMore) return
        _state.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        listJob = viewModelScope.launch {
            when (val result = catalog.stations(query(), s.loadedPage + 1, PAGE_SIZE)) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        items = it.items + result.value.items,
                        total = result.value.total,
                        loadedPage = result.value.page,
                        isLoadingMore = false,
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(isLoadingMore = false, loadMoreError = result.error.toUserMessage()) }
            }
        }
    }

    private fun loadMap(debounce: Boolean = false) {
        mapJob?.cancel()
        mapJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            _state.update { it.copy(mapLoading = true, mapError = null) }
            when (val result = catalog.stations(query(), 1, MAP_PAGE_SIZE)) {
                is AppResult.Success -> _state.update { s ->
                    s.copy(
                        mapItems = result.value.items,
                        mapLoading = false,
                        selectedMapStation = s.selectedMapStation?.let { sel -> result.value.items.firstOrNull { it.id == sel.id } },
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(mapLoading = false, mapError = result.error.toUserMessage()) }
            }
        }
    }

    fun retryMap() = loadMap()

    companion object {
        const val PAGE_SIZE = 20
        const val MAP_PAGE_SIZE = 200
        private const val SEARCH_DEBOUNCE_MS = 400L

        fun factory(
            catalog: CatalogRepository,
            vehicles: VehicleRepository,
            preferences: UserPreferencesRepository,
            locationProvider: LocationProvider,
            userId: Long,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CatalogViewModel(catalog, vehicles, preferences, locationProvider, userId) }
        }
    }
}
