package com.voltpoint.app.ui.admin.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppError
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.core.validation.StationValidation
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.StationDraft
import com.voltpoint.app.domain.model.WorkingHours
import com.voltpoint.app.domain.repository.AdminStationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StationFormUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val cities: List<City> = emptyList(),
    val cityId: Long? = null,
    val name: String = "",
    val address: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val is24h: Boolean = true,
    val opening: String = "",
    val closing: String = "",
    val cityError: String? = null,
    val nameError: String? = null,
    val addressError: String? = null,
    val latitudeError: String? = null,
    val longitudeError: String? = null,
    val openingError: String? = null,
    val closingError: String? = null,
    val hoursError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,

    val savedStationId: Long? = null,

    val mapFocus: MapFocus? = null,
)

data class MapFocus(val latitude: Double, val longitude: Double, val zoom: Double, val version: Int)

class StationFormViewModel(
    private val repository: AdminStationRepository,
    private val stationId: Long?,
) : ViewModel() {

    private val _state = MutableStateFlow(StationFormUiState(isEdit = stationId != null))
    val state: StateFlow<StationFormUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            val cityList = when (val cities = repository.cities()) {
                is AppResult.Success -> cities.value
                is AppResult.Failure -> {
                    _state.update { it.copy(isLoading = false, loadError = cities.error.toUserMessage()) }
                    return@launch
                }
            }
            if (stationId == null) {
                _state.update { s ->
                    val firstCity = cityList.firstOrNull()
                    s.copy(
                        isLoading = false,
                        cities = cityList,
                        mapFocus = firstCity?.let { MapFocus(it.latitude.toDouble(), it.longitude.toDouble(), CITY_ZOOM, 1) },
                    )
                }
                return@launch
            }
            when (val station = repository.station(stationId)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, loadError = station.error.toUserMessage()) }
                is AppResult.Success -> {
                    val s = station.value.summary
                    _state.update {
                        it.copy(
                            isLoading = false,
                            cities = cityList,
                            cityId = s.cityId,
                            name = s.name,
                            address = s.address,
                            latitude = Formatters.editable(s.latitude),
                            longitude = Formatters.editable(s.longitude),
                            is24h = s.hours.is24h,
                            opening = s.hours.opening?.let(Formatters::time).orEmpty(),
                            closing = s.hours.closing?.let(Formatters::time).orEmpty(),
                            mapFocus = MapFocus(s.latitude.toDouble(), s.longitude.toDouble(), POINT_ZOOM, 1),
                        )
                    }
                }
            }
        }
    }

    fun onCityChange(id: Long) = _state.update { s ->
        val city = s.cities.firstOrNull { it.id == id }
        s.copy(
            cityId = id,
            cityError = null,
            errorMessage = null,
            mapFocus = city?.let {
                MapFocus(it.latitude.toDouble(), it.longitude.toDouble(), CITY_ZOOM, (s.mapFocus?.version ?: 0) + 1)
            } ?: s.mapFocus,
        )
    }

    fun onPickCoordinates(latitude: Double, longitude: Double) = _state.update {
        it.copy(
            latitude = java.math.BigDecimal(latitude).setScale(6, java.math.RoundingMode.HALF_UP).toPlainString(),
            longitude = java.math.BigDecimal(longitude).setScale(6, java.math.RoundingMode.HALF_UP).toPlainString(),
            latitudeError = null,
            longitudeError = null,
            errorMessage = null,
        )
    }
    fun onNameChange(v: String) = _state.update { it.copy(name = v, nameError = null, errorMessage = null) }
    fun onAddressChange(v: String) = _state.update { it.copy(address = v, addressError = null, errorMessage = null) }
    fun onLatitudeChange(v: String) = _state.update { it.copy(latitude = v, latitudeError = null, errorMessage = null) }
    fun onLongitudeChange(v: String) = _state.update { it.copy(longitude = v, longitudeError = null, errorMessage = null) }
    fun on24hChange(v: Boolean) = _state.update { it.copy(is24h = v, hoursError = null, openingError = null, closingError = null) }
    fun onOpeningChange(v: String) = _state.update { it.copy(opening = v, openingError = null, hoursError = null) }
    fun onClosingChange(v: String) = _state.update { it.copy(closing = v, closingError = null, hoursError = null) }

    fun save() {
        val s = _state.value
        if (s.isSaving || s.isLoading) return

        val lat = StationValidation.latitude(s.latitude)
        val lon = StationValidation.longitude(s.longitude)
        val opening = if (s.is24h) null else StationValidation.time(s.opening)
        val closing = if (s.is24h) null else StationValidation.time(s.closing)
        val hoursError = StationValidation.validateHours(s.is24h, opening?.value, closing?.value)
        val withErrors = s.copy(
            cityError = if (s.cityId == null) "Оберіть місто" else null,
            nameError = StationValidation.validateName(s.name),
            addressError = StationValidation.validateAddress(s.address),
            latitudeError = lat.error,
            longitudeError = lon.error,
            openingError = opening?.error,
            closingError = closing?.error,
            hoursError = hoursError,
            errorMessage = null,
        )
        val hasErrors = listOf(
            withErrors.cityError, withErrors.nameError, withErrors.addressError, withErrors.latitudeError,
            withErrors.longitudeError, withErrors.openingError, withErrors.closingError, withErrors.hoursError,
        ).any { it != null }
        if (hasErrors) {
            _state.value = withErrors
            return
        }

        val draft = StationDraft(
            cityId = s.cityId!!,
            name = StationValidation.cleanText(s.name),
            address = StationValidation.cleanText(s.address),
            latitude = lat.value!!,
            longitude = lon.value!!,
            hours = WorkingHours(s.is24h, opening?.value, closing?.value),
        )
        _state.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val result = if (stationId == null) repository.createStation(draft) else repository.updateStation(stationId, draft)
            when (result) {
                is AppResult.Success -> _state.update { it.copy(isSaving = false, savedStationId = result.value.summary.id) }
                is AppResult.Failure -> _state.update {
                    val error = result.error

                    if (error is AppError.Conflict && error.code == "station_name_taken") {
                        it.copy(isSaving = false, nameError = error.toUserMessage())
                    } else {
                        it.copy(isSaving = false, errorMessage = error.toUserMessage())
                    }
                }
            }
        }
    }

    fun consumeSaved() = _state.update { it.copy(savedStationId = null) }

    companion object {
        private const val CITY_ZOOM = 12.0
        private const val POINT_ZOOM = 15.0

        fun factory(repository: AdminStationRepository, stationId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer { StationFormViewModel(repository, stationId) }
        }
    }
}
