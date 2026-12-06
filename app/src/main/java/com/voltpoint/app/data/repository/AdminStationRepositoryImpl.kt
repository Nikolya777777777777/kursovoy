package com.voltpoint.app.data.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.data.remote.api.AdminStationsApi
import com.voltpoint.app.data.remote.dto.CityDto
import com.voltpoint.app.data.remote.dto.PortCreateDto
import com.voltpoint.app.data.remote.dto.PortDto
import com.voltpoint.app.data.remote.dto.PortUpdateDto
import com.voltpoint.app.data.remote.dto.StationDetailDto
import com.voltpoint.app.data.remote.dto.StationStatusDto
import com.voltpoint.app.data.remote.dto.StationSummaryDto
import com.voltpoint.app.data.remote.dto.StationWriteDto
import com.voltpoint.app.data.remote.dto.TariffCreateDto
import com.voltpoint.app.data.remote.dto.TariffDto
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.ChargingPort
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.PortDraft
import com.voltpoint.app.domain.model.PortTechnicalStatus
import com.voltpoint.app.domain.model.StationDetail
import com.voltpoint.app.domain.model.StationDraft
import com.voltpoint.app.domain.model.StationPage
import com.voltpoint.app.domain.model.StationQuery
import com.voltpoint.app.domain.model.StationSummary
import com.voltpoint.app.domain.model.Tariff
import com.voltpoint.app.domain.model.WorkingHours
import com.voltpoint.app.domain.repository.AdminStationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class AdminStationRepositoryImpl(
    private val api: AdminStationsApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AdminStationRepository {

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = withContext(ioDispatcher) { safeApiCall(block) }

    override suspend fun cities() = call { api.cities().map { it.toDomain() } }

    override suspend fun stations(query: StationQuery, page: Int, pageSize: Int) = call {
        val dto = api.stations(
            search = query.search.trim().takeIf { it.isNotEmpty() },
            cityId = query.cityId,
            status = query.status.apiValue,
            page = page,
            pageSize = pageSize,
        )
        StationPage(dto.items.map { it.toDomain() }, dto.total, dto.page, dto.pageSize)
    }

    override suspend fun station(id: Long) = call { api.station(id).toDomain() }

    override suspend fun createStation(draft: StationDraft) = call { api.createStation(draft.toDto()).toDomain() }

    override suspend fun updateStation(id: Long, draft: StationDraft) =
        call { api.updateStation(id, draft.toDto()).toDomain() }

    override suspend fun setStationActive(id: Long, active: Boolean) =
        call { api.setStationStatus(id, StationStatusDto(isActive = active)).toDomain() }

    override suspend fun createPort(stationId: Long, draft: PortDraft) = call {
        api.createPort(
            stationId,
            PortCreateDto(
                portNumber = draft.portNumber,
                connectorType = draft.connectorType.apiValue,
                powerKw = draft.powerKw,
                technicalStatus = draft.technicalStatus.apiValue,
                pricePerKwh = draft.initialPrice,
            ),
        ).toDomain()
    }

    override suspend fun updatePort(portId: Long, draft: PortDraft) = call {
        api.updatePort(
            portId,
            PortUpdateDto(
                portNumber = draft.portNumber,
                connectorType = draft.connectorType.apiValue,
                powerKw = draft.powerKw,
                technicalStatus = draft.technicalStatus.apiValue,
            ),
        ).toDomain()
    }

    override suspend fun setPortActive(portId: Long, active: Boolean) =
        call { api.updatePort(portId, PortUpdateDto(isActive = active)).toDomain() }

    override suspend fun portTariffs(portId: Long) = call { api.portTariffs(portId).map { it.toDomain() } }

    override suspend fun setPortTariff(portId: Long, price: BigDecimal) =
        call { api.setPortTariff(portId, TariffCreateDto(price)).toDomain() }

    override suspend fun setStationTariff(stationId: Long, price: BigDecimal) =
        call { api.setStationTariff(stationId, TariffCreateDto(price)).toDomain() }
}

private val HoursFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

internal fun parseTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it) }

internal fun parseInstant(value: String?): Instant? = value?.let { OffsetDateTime.parse(it).toInstant() }

internal fun CityDto.toDomain() = City(id = id, name = name, latitude = latitude, longitude = longitude)

internal fun TariffDto.toDomain() = Tariff(
    id = id,
    portId = portId,
    pricePerKwh = pricePerKwh,
    validFrom = OffsetDateTime.parse(validFrom).toInstant(),
    validTo = parseInstant(validTo),
)

internal fun PortDto.toDomain() = ChargingPort(
    id = id,
    stationId = stationId,
    portNumber = portNumber,
    connectorType = ConnectorType.fromApi(connectorType),
    powerKw = powerKw,
    technicalStatus = PortTechnicalStatus.fromApi(technicalStatus),
    isActive = isActive,
    currentTariff = currentTariff?.toDomain(),
)

internal fun StationSummaryDto.toDomain() = StationSummary(
    id = id, cityId = cityId, cityName = cityName, name = name, address = address,
    latitude = latitude, longitude = longitude,
    hours = WorkingHours(is24h, parseTime(openingTime), parseTime(closingTime)),
    isActive = isActive, portsTotal = portsTotal, portsOperational = portsOperational,
    minPowerKw = minPowerKw, maxPowerKw = maxPowerKw,
)

internal fun StationDetailDto.toDomain() = StationDetail(
    summary = StationSummary(
        id = id, cityId = cityId, cityName = cityName, name = name, address = address,
        latitude = latitude, longitude = longitude,
        hours = WorkingHours(is24h, parseTime(openingTime), parseTime(closingTime)),
        isActive = isActive, portsTotal = portsTotal, portsOperational = portsOperational,
        minPowerKw = minPowerKw, maxPowerKw = maxPowerKw,
    ),
    ports = ports.map { it.toDomain() },
)

internal fun StationDraft.toDto() = StationWriteDto(
    cityId = cityId,
    name = name,
    address = address,
    latitude = latitude,
    longitude = longitude,
    is24h = hours.is24h,
    openingTime = if (hours.is24h) null else hours.opening?.format(HoursFormat),
    closingTime = if (hours.is24h) null else hours.closing?.format(HoursFormat),
)
