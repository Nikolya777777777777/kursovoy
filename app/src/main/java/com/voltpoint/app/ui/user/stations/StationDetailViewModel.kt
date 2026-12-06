package com.voltpoint.app.ui.user.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.core.toUserMessage
import com.voltpoint.app.domain.model.CatalogPort
import com.voltpoint.app.domain.model.CatalogStationDetail
import com.voltpoint.app.domain.model.PortAvailability
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.domain.repository.CatalogRepository
import com.voltpoint.app.domain.repository.UserPreferencesRepository
import com.voltpoint.app.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StationDetailUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val detail: CatalogStationDetail? = null,
    val vehicle: Vehicle? = null,
)

fun CatalogPort.isBookable(): Boolean =
    technicalStatus == com.voltpoint.app.domain.model.PortTechnicalStatus.OPERATIONAL && pricePerKwh != null

class CatalogStationDetailViewModel(
    private val catalog: CatalogRepository,
    private val vehicles: VehicleRepository,
    private val preferences: UserPreferencesRepository,
    private val userId: Long,
    private val stationId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(StationDetailUiState())
    val state: StateFlow<StationDetailUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = it.detail == null, errorMessage = null) }
        viewModelScope.launch {
            val primaryId = preferences.primaryVehicleId(userId)
            val vehicle: Vehicle? = if (primaryId == null) {
                null
            } else {
                when (val r = vehicles.vehicles()) {
                    is AppResult.Success -> r.value.firstOrNull { it.id == primaryId }
                    is AppResult.Failure -> null  
                }
            }
            when (val result = catalog.station(stationId, vehicle?.id, null)) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, detail = result.value, vehicle = vehicle) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, errorMessage = result.error.toUserMessage()) }
            }
        }
    }

    companion object {
        fun factory(
            catalog: CatalogRepository,
            vehicles: VehicleRepository,
            preferences: UserPreferencesRepository,
            userId: Long,
            stationId: Long,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CatalogStationDetailViewModel(catalog, vehicles, preferences, userId, stationId) }
        }
    }
}
