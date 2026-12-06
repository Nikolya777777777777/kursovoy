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
import com.voltpoint.app.domain.model.ChargingPort
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.PortDraft
import com.voltpoint.app.domain.model.PortTechnicalStatus
import com.voltpoint.app.domain.model.StationDetail
import com.voltpoint.app.domain.repository.AdminStationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class PortFormState(
    val portId: Long? = null,
    val portNumber: String = "",
    val connectorType: ConnectorType? = null,
    val power: String = "",
    val technicalStatus: PortTechnicalStatus = PortTechnicalStatus.OPERATIONAL,
    val initialPrice: String = "",
    val numberError: String? = null,
    val connectorError: String? = null,
    val powerError: String? = null,
    val priceError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
) {
    val isCreate: Boolean get() = portId == null
}

data class TariffFormState(
    val portId: Long?,
    val title: String,
    val currentPrice: BigDecimal?,
    val price: String = "",
    val priceError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface PendingConfirmation {
    data object DeactivateStation : PendingConfirmation
    data class DeactivatePort(val port: ChargingPort) : PendingConfirmation
}

data class StationDetailUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val station: StationDetail? = null,
    val isBusy: Boolean = false,
    val actionError: String? = null,
    val message: String? = null,
    val confirmation: PendingConfirmation? = null,
    val portForm: PortFormState? = null,
    val tariffForm: TariffFormState? = null,
)

class StationDetailViewModel(
    private val repository: AdminStationRepository,
    private val stationId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(StationDetailUiState())
    val state: StateFlow<StationDetailUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = it.station == null, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.station(stationId)) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, station = result.value) }
                is AppResult.Failure -> _state.update {
                    if (it.station == null) {
                        it.copy(isLoading = false, loadError = result.error.toUserMessage())
                    } else {
                        it.copy(isLoading = false, actionError = result.error.toUserMessage())
                    }
                }
            }
        }
    }

    fun requestDeactivateStation() = _state.update { it.copy(confirmation = PendingConfirmation.DeactivateStation) }

    fun activateStation() = changeStationStatus(active = true)

    fun dismissConfirmation() = _state.update { it.copy(confirmation = null) }

    fun confirm() {
        when (val c = _state.value.confirmation) {
            PendingConfirmation.DeactivateStation -> changeStationStatus(active = false)
            is PendingConfirmation.DeactivatePort -> changePortStatus(c.port, active = false)
            null -> Unit
        }
        _state.update { it.copy(confirmation = null) }
    }

    private fun changeStationStatus(active: Boolean) = runAction(
        success = if (active) "Станцію активовано" else "Станцію деактивовано",
    ) {
        when (val r = repository.setStationActive(stationId, active)) {
            is AppResult.Success -> {
                _state.update { it.copy(station = r.value) }
                null
            }
            is AppResult.Failure -> r.error
        }
    }

    fun requestTogglePort(port: ChargingPort) {
        if (port.isActive) {
            _state.update { it.copy(confirmation = PendingConfirmation.DeactivatePort(port)) }
        } else {
            changePortStatus(port, active = true)
        }
    }

    private fun changePortStatus(port: ChargingPort, active: Boolean) = runAction(
        success = if (active) "Порт №${port.portNumber} активовано" else "Порт №${port.portNumber} деактивовано",
    ) {
        when (val r = repository.setPortActive(port.id, active)) {
            is AppResult.Success -> reloadQuietly()
            is AppResult.Failure -> r.error
        }
    }

    fun openCreatePort() = _state.update { it.copy(portForm = PortFormState()) }

    fun openEditPort(port: ChargingPort) = _state.update {
        it.copy(
            portForm = PortFormState(
                portId = port.id,
                portNumber = port.portNumber.toString(),
                connectorType = port.connectorType,
                power = Formatters.editable(port.powerKw),
                technicalStatus = port.technicalStatus,
            ),
        )
    }

    fun closePortForm() = _state.update { if (it.portForm?.isSaving == true) it else it.copy(portForm = null) }

    fun onPortNumberChange(v: String) = updatePortForm { it.copy(portNumber = v, numberError = null, errorMessage = null) }
    fun onConnectorChange(v: ConnectorType) = updatePortForm { it.copy(connectorType = v, connectorError = null, errorMessage = null) }
    fun onPowerChange(v: String) = updatePortForm { it.copy(power = v, powerError = null, errorMessage = null) }
    fun onTechnicalStatusChange(v: PortTechnicalStatus) = updatePortForm { it.copy(technicalStatus = v, errorMessage = null) }
    fun onInitialPriceChange(v: String) = updatePortForm { it.copy(initialPrice = v, priceError = null, errorMessage = null) }

    private fun updatePortForm(transform: (PortFormState) -> PortFormState) =
        _state.update { s -> s.portForm?.let { s.copy(portForm = transform(it)) } ?: s }

    fun savePort() {
        val form = _state.value.portForm ?: return
        if (form.isSaving) return
        val number = StationValidation.portNumber(form.portNumber)
        val power = StationValidation.power(form.power)

        val price = if (form.isCreate) StationValidation.price(form.initialPrice) else null
        val checked = form.copy(
            numberError = number.error,
            connectorError = if (form.connectorType == null) "Оберіть тип роз'єму" else null,
            powerError = power.error,
            priceError = price?.error,
            errorMessage = null,
        )
        if (listOf(checked.numberError, checked.connectorError, checked.powerError, checked.priceError).any { it != null }) {
            _state.update { it.copy(portForm = checked) }
            return
        }
        val draft = PortDraft(
            portNumber = number.value,
            connectorType = form.connectorType!!,
            powerKw = power.value!!,
            technicalStatus = form.technicalStatus,
            initialPrice = price?.value,
        )
        updatePortForm { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = if (form.portId == null) {
                repository.createPort(stationId, draft)
            } else {
                repository.updatePort(form.portId, draft)
            }
            when (result) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            portForm = null,
                            message = if (form.isCreate) "Порт №${result.value.portNumber} додано" else "Порт збережено",
                        )
                    }
                    reloadQuietly()
                }
                is AppResult.Failure -> updatePortForm {
                    val error = result.error
                    if (error is AppError.Conflict && error.code == "port_number_taken") {
                        it.copy(isSaving = false, numberError = error.toUserMessage())
                    } else {
                        it.copy(isSaving = false, errorMessage = error.toUserMessage())
                    }
                }
            }
        }
    }

    fun openPortTariff(port: ChargingPort) = _state.update {
        it.copy(tariffForm = TariffFormState(portId = port.id, title = "Тариф порту №${port.portNumber}", currentPrice = port.currentTariff?.pricePerKwh))
    }

    fun openStationTariff() = _state.update {
        it.copy(tariffForm = TariffFormState(portId = null, title = "Тариф для всіх активних портів", currentPrice = null))
    }

    fun closeTariffForm() = _state.update { if (it.tariffForm?.isSaving == true) it else it.copy(tariffForm = null) }

    fun onTariffPriceChange(v: String) =
        _state.update { s -> s.tariffForm?.let { s.copy(tariffForm = it.copy(price = v, priceError = null, errorMessage = null)) } ?: s }

    fun saveTariff() {
        val form = _state.value.tariffForm ?: return
        if (form.isSaving) return
        val price = StationValidation.price(form.price)
        if (price.error != null) {
            _state.update { it.copy(tariffForm = form.copy(priceError = price.error)) }
            return
        }
        _state.update { it.copy(tariffForm = form.copy(isSaving = true, errorMessage = null)) }
        viewModelScope.launch {
            val error: AppError? = if (form.portId != null) {
                when (val r = repository.setPortTariff(form.portId, price.value!!)) {
                    is AppResult.Success -> null
                    is AppResult.Failure -> r.error
                }
            } else {
                when (val r = repository.setStationTariff(stationId, price.value!!)) {
                    is AppResult.Success -> {
                        _state.update { it.copy(station = r.value) }
                        null
                    }
                    is AppResult.Failure -> r.error
                }
            }
            if (error == null) {
                _state.update { it.copy(tariffForm = null, message = "Тариф змінено. Попередній збережено в історії") }
                if (form.portId != null) reloadQuietly()
            } else {
                _state.update { s ->
                    s.copy(tariffForm = s.tariffForm?.copy(isSaving = false, errorMessage = error.toUserMessage()))
                }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    fun dismissActionError() = _state.update { it.copy(actionError = null) }

    private suspend fun reloadQuietly(): AppError? = when (val r = repository.station(stationId)) {
        is AppResult.Success -> {
            _state.update { it.copy(station = r.value) }
            null
        }
        is AppResult.Failure -> r.error
    }

    private fun runAction(success: String, block: suspend () -> AppError?) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, actionError = null) }
        viewModelScope.launch {
            val error = block()
            _state.update {
                if (error == null) it.copy(isBusy = false, message = success)
                else it.copy(isBusy = false, actionError = error.toUserMessage())
            }
        }
    }

    companion object {
        fun factory(repository: AdminStationRepository, stationId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { StationDetailViewModel(repository, stationId) }
        }
    }
}
