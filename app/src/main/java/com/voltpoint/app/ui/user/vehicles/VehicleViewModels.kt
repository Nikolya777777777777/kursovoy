package com.voltpoint.app.ui.user.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.Formatters
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.core.validation.VehicleValidation
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.domain.model.VehicleDraft
import com.voltpoint.app.domain.repository.UserPreferencesRepository
import com.voltpoint.app.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleListUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val vehicles: List<Vehicle> = emptyList(),
    val primaryId: Long? = null,
    val pendingDeactivation: Vehicle? = null,
    val isBusy: Boolean = false,
    val actionError: String? = null,
    val message: String? = null,
)

class VehicleListViewModel(
    private val repository: VehicleRepository,
    private val preferences: UserPreferencesRepository,
    private val userId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(VehicleListUiState())
    val state: StateFlow<VehicleListUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = it.vehicles.isEmpty(), errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.vehicles()) {
                is AppResult.Success -> {
                    val list = result.value
                    var primary = preferences.primaryVehicleId(userId)?.takeIf { id -> list.any { it.id == id } }

                    if (primary == null && list.size == 1) primary = list.first().id
                    preferences.setPrimaryVehicleId(userId, primary)
                    _state.update { it.copy(isLoading = false, vehicles = list, primaryId = primary) }
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, errorMessage = result.error.toUserMessage()) }
            }
        }
    }

    fun setPrimary(vehicle: Vehicle) {
        preferences.setPrimaryVehicleId(userId, vehicle.id)
        _state.update { it.copy(primaryId = vehicle.id, message = "Основний автомобіль: ${vehicle.title}") }
    }

    fun requestDeactivate(vehicle: Vehicle) = _state.update { it.copy(pendingDeactivation = vehicle) }

    fun dismissDeactivate() = _state.update { it.copy(pendingDeactivation = null) }

    fun confirmDeactivate() {
        val vehicle = _state.value.pendingDeactivation ?: return
        if (_state.value.isBusy) return
        _state.update { it.copy(pendingDeactivation = null, isBusy = true, actionError = null) }
        viewModelScope.launch {
            when (val result = repository.deactivate(vehicle.id)) {
                is AppResult.Success -> {
                    if (preferences.primaryVehicleId(userId) == vehicle.id) preferences.setPrimaryVehicleId(userId, null)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            vehicles = it.vehicles.filterNot { v -> v.id == vehicle.id },
                            primaryId = if (it.primaryId == vehicle.id) null else it.primaryId,
                            message = "Автомобіль видалено. Історія бронювань і заряджань збережена",
                        )
                    }
                }
                is AppResult.Failure -> _state.update { it.copy(isBusy = false, actionError = result.error.toUserMessage()) }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    companion object {
        fun factory(repository: VehicleRepository, preferences: UserPreferencesRepository, userId: Long) = viewModelFactory {
            initializer { VehicleListViewModel(repository, preferences, userId) }
        }
    }
}

data class VehicleFormUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val battery: String = "",
    val connector: ConnectorType? = null,
    val maxPower: String = "",
    val brandError: String? = null,
    val modelError: String? = null,
    val yearError: String? = null,
    val batteryError: String? = null,
    val connectorError: String? = null,
    val maxPowerError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val saved: Boolean = false,
)

class VehicleFormViewModel(
    private val repository: VehicleRepository,
    private val vehicleId: Long?,
) : ViewModel() {

    private val _state = MutableStateFlow(VehicleFormUiState(isEdit = vehicleId != null, isLoading = vehicleId != null))
    val state: StateFlow<VehicleFormUiState> = _state.asStateFlow()

    init {
        if (vehicleId != null) load()
    }

    fun load() {
        val id = vehicleId ?: return
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.vehicle(id)) {
                is AppResult.Success -> {
                    val v = result.value
                    _state.update {
                        it.copy(
                            isLoading = false,
                            brand = v.brand,
                            model = v.model,
                            year = v.year?.toString().orEmpty(),
                            battery = Formatters.editable(v.batteryCapacityKwh),
                            connector = v.connectorType,
                            maxPower = Formatters.editable(v.maxPowerKw),
                        )
                    }
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, loadError = result.error.toUserMessage()) }
            }
        }
    }

    fun onBrandChange(v: String) = _state.update { it.copy(brand = v, brandError = null, errorMessage = null) }
    fun onModelChange(v: String) = _state.update { it.copy(model = v, modelError = null, errorMessage = null) }
    fun onYearChange(v: String) = _state.update { it.copy(year = v, yearError = null, errorMessage = null) }
    fun onBatteryChange(v: String) = _state.update { it.copy(battery = v, batteryError = null, errorMessage = null) }
    fun onConnectorChange(v: ConnectorType) = _state.update { it.copy(connector = v, connectorError = null, errorMessage = null) }
    fun onMaxPowerChange(v: String) = _state.update { it.copy(maxPower = v, maxPowerError = null, errorMessage = null) }

    fun save() {
        val s = _state.value
        if (s.isSaving || s.isLoading) return
        val year = VehicleValidation.year(s.year)
        val battery = VehicleValidation.battery(s.battery)
        val power = VehicleValidation.maxPower(s.maxPower)
        val checked = s.copy(
            brandError = VehicleValidation.validateText(s.brand, "марку"),
            modelError = VehicleValidation.validateText(s.model, "модель"),
            yearError = year.error,
            batteryError = battery.error,
            connectorError = if (s.connector == null) "Оберіть тип роз'єму" else null,
            maxPowerError = power.error,
            errorMessage = null,
        )
        if (listOf(checked.brandError, checked.modelError, checked.yearError, checked.batteryError,
                checked.connectorError, checked.maxPowerError).any { it != null }) {
            _state.value = checked
            return
        }
        val draft = VehicleDraft(
            brand = com.voltpoint.app.core.validation.StationValidation.cleanText(s.brand),
            model = com.voltpoint.app.core.validation.StationValidation.cleanText(s.model),
            year = year.value,
            batteryCapacityKwh = battery.value!!,
            connectorType = s.connector!!,
            maxPowerKw = power.value!!,
        )
        _state.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val result = if (vehicleId == null) repository.create(draft) else repository.update(vehicleId, draft)
            when (result) {
                is AppResult.Success -> _state.update { it.copy(isSaving = false, saved = true) }
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, errorMessage = result.error.toUserMessage()) }
            }
        }
    }

    fun consumeSaved() = _state.update { it.copy(saved = false) }

    companion object {
        fun factory(repository: VehicleRepository, vehicleId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer { VehicleFormViewModel(repository, vehicleId) }
        }
    }
}
