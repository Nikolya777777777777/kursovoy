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
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class BookingUiState(
    val loading: Boolean = true, val error: String? = null,
    val station: CatalogStationDetail? = null, val vehicles: List<Vehicle> = emptyList(),
    val vehicle: Vehicle? = null, val port: CatalogPort? = null,
    val initialSoc: String = "20", val targetSoc: String = "80",
    val date: LocalDate = LocalDate.now(Formatters.displayZone),
    val availability: BookingAvailability? = null, val start: Instant? = null,
    val calculating: Boolean = false, val saving: Boolean = false,
    val confirm: Boolean = false, val savedId: Long? = null,
) {
    val ports: List<CatalogPort> get() = station?.ports.orEmpty().filter {
        it.technicalStatus == PortTechnicalStatus.OPERATIONAL && it.pricePerKwh != null &&
            (vehicle == null || it.connectorType == vehicle.connectorType)
    }
}

class BookingViewModel(
    private val bookings: ReservationRepository, private val catalog: CatalogRepository,
    private val vehicles: VehicleRepository, private val preferences: UserPreferencesRepository,
    private val userId: Long, private val stationId: Long, private val initialPortId: Long,
) : ViewModel() {
    private val _state = MutableStateFlow(BookingUiState())
    val state = _state.asStateFlow()
    private var calculation: Job? = null

    init { load() }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val station = catalog.station(stationId, null, null)
            val cars = vehicles.vehicles()
            if (station is AppResult.Failure || cars is AppResult.Failure) {
                val error = (station as? AppResult.Failure)?.error ?: (cars as AppResult.Failure).error
                _state.update { it.copy(loading = false, error = error.toUserMessage()) }
                return@launch
            }
            station as AppResult.Success
            cars as AppResult.Success
            val primaryId = preferences.primaryVehicleId(userId)
            val vehicle = cars.value.firstOrNull { it.id == primaryId } ?: cars.value.firstOrNull()
            val port = station.value.ports.firstOrNull { it.id == initialPortId && it.connectorType == vehicle?.connectorType }
                ?: station.value.ports.firstOrNull { it.connectorType == vehicle?.connectorType && it.technicalStatus == PortTechnicalStatus.OPERATIONAL }
            _state.update { it.copy(loading = false, station = station.value, vehicles = cars.value, vehicle = vehicle, port = port,
                availability = null, start = null) }
        }
    }

    private fun change(transform: (BookingUiState) -> BookingUiState) {
        if (_state.value.saving) return
        calculation?.cancel()
        _state.update { transform(it).copy(availability = null, start = null, calculating = false, confirm = false, error = null) }
    }
    fun vehicle(value: Vehicle) = change { s -> s.copy(vehicle = value, port = s.station?.ports?.firstOrNull {
        it.connectorType == value.connectorType && it.technicalStatus == PortTechnicalStatus.OPERATIONAL && it.pricePerKwh != null
    }) }
    fun port(value: CatalogPort) = change { it.copy(port = value) }
    fun initial(value: String) = change { it.copy(initialSoc = value) }
    fun target(value: String) = change { it.copy(targetSoc = value) }
    fun date(value: LocalDate) = change { it.copy(date = value) }
    fun start(value: Instant) { if (!_state.value.saving) _state.update { it.copy(start = value) } }

    private fun input(): BookingInput? {
        val s = _state.value
        val initial = s.initialSoc.replace(',', '.').toBigDecimalOrNull()
        val target = s.targetSoc.replace(',', '.').toBigDecimalOrNull()
        if (s.vehicle == null || s.port == null || initial == null || target == null || initial < BigDecimal.ZERO ||
            target > BigDecimal(100) || target <= initial || initial.scale() > 2 || target.scale() > 2) {
            _state.update { it.copy(error = "Оберіть автомобіль і сумісний порт. Заряд: 0–100%, ціль більша за початковий, до двох знаків після коми") }
            return null
        }
        return BookingInput(s.vehicle.id, s.port.id, initial, target)
    }

    fun calculate() {
        if (_state.value.saving || _state.value.calculating) return
        val input = input() ?: return
        val date = _state.value.date
        _state.update { it.copy(calculating = true, availability = null, start = null, error = null) }
        calculation = viewModelScope.launch {
            when (val result = bookings.availability(input, date)) {
                is AppResult.Success -> _state.update { it.copy(calculating = false, availability = result.value) }
                is AppResult.Failure -> _state.update { it.copy(calculating = false, error = result.error.toUserMessage()) }
            }
        }
    }
    fun askConfirm() { if (_state.value.start != null && _state.value.availability != null) _state.update { it.copy(confirm = true) } }
    fun dismissConfirm() = _state.update { it.copy(confirm = false) }
    fun save() {
        val s = _state.value
        if (s.saving) return
        val input = input() ?: return
        val start = s.start ?: return
        val estimate = s.availability?.estimate ?: return
        _state.update { it.copy(saving = true, confirm = false, error = null) }
        viewModelScope.launch {
            when (val result = bookings.create(input, start, estimate.tariffId)) {
                is AppResult.Success -> _state.update { it.copy(saving = false, savedId = result.value.id) }
                is AppResult.Failure -> _state.update {

                    it.copy(saving = false, availability = null, start = null, error = result.error.toUserMessage())
                }
            }
        }
    }
    fun consumeSaved() = _state.update { it.copy(savedId = null) }

    companion object {
        fun factory(c: AppContainer, userId: Long, stationId: Long, portId: Long) = viewModelFactory {
            initializer { BookingViewModel(c.reservationRepository, c.catalogRepository, c.vehicleRepository, c.userPreferences,
                userId, stationId, portId) }
        }
    }
}
