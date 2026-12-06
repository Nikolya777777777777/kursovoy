package com.voltpoint.app.data.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.data.remote.api.CatalogApi
import com.voltpoint.app.data.remote.api.VehicleApi
import com.voltpoint.app.data.remote.dto.CatalogPortDto
import com.voltpoint.app.data.remote.dto.CatalogStationDto
import com.voltpoint.app.data.remote.dto.VehicleDto
import com.voltpoint.app.data.remote.dto.VehicleWriteDto
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.CatalogPage
import com.voltpoint.app.domain.model.CatalogPort
import com.voltpoint.app.domain.model.CatalogQuery
import com.voltpoint.app.domain.model.CatalogStation
import com.voltpoint.app.domain.model.CatalogStationDetail
import com.voltpoint.app.domain.model.ConnectorType
import com.voltpoint.app.domain.model.PortAvailability
import com.voltpoint.app.domain.model.PortTechnicalStatus
import com.voltpoint.app.domain.model.StationAvailability
import com.voltpoint.app.domain.model.UserLocation
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.domain.model.VehicleDraft
import com.voltpoint.app.domain.model.WorkingHours
import com.voltpoint.app.domain.repository.CatalogRepository
import com.voltpoint.app.domain.repository.VehicleRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CatalogRepositoryImpl(
    private val api: CatalogApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CatalogRepository {

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = withContext(ioDispatcher) { safeApiCall(block) }

    override suspend fun cities() = call { api.cities().map { it.toDomain() } }

    override suspend fun stations(query: CatalogQuery, page: Int, pageSize: Int) = call {
        val f = query.filters
        val dto = api.stations(
            cityId = query.cityId,
            search = query.search.trim().takeIf { it.isNotEmpty() },
            connectorType = f.connectorType?.apiValue,
            minPowerKw = f.minPowerKw?.toPlainString(),
            maxPrice = f.maxPrice?.toPlainString(),
            availableOnly = f.availableOnly,
            vehicleId = if (f.compatibleOnly) query.vehicleId else null,
            lat = query.location?.latitude?.toString(),
            lon = query.location?.longitude?.toString(),
            sort = query.sort.apiValue,
            page = page,
            pageSize = pageSize,
        )
        CatalogPage(dto.items.map { it.toDomain() }, dto.total, dto.page, dto.pageSize)
    }

    override suspend fun station(id: Long, vehicleId: Long?, location: UserLocation?) = call {
        val dto = api.station(id, vehicleId, location?.latitude?.toString(), location?.longitude?.toString())
        CatalogStationDetail(dto.station().toDomain(), dto.ports.map { it.toDomain() })
    }
}

class VehicleRepositoryImpl(
    private val api: VehicleApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : VehicleRepository {

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = withContext(ioDispatcher) { safeApiCall(block) }

    override suspend fun vehicles(includeInactive: Boolean) = call { api.vehicles(includeInactive).map { it.toDomain() } }

    override suspend fun vehicle(id: Long) = call { api.vehicle(id).toDomain() }

    override suspend fun create(draft: VehicleDraft) = call { api.create(draft.toDto()).toDomain() }

    override suspend fun update(id: Long, draft: VehicleDraft) = call { api.update(id, draft.toDto()).toDomain() }

    override suspend fun deactivate(id: Long) = call { api.deactivate(id) }
}

internal fun CatalogStationDto.toDomain() = CatalogStation(
    id = id, cityId = cityId, cityName = cityName, name = name, address = address,
    latitude = latitude, longitude = longitude,
    hours = WorkingHours(is24h, parseTime(openingTime), parseTime(closingTime)),
    isOpenNow = isOpenNow,
    availability = StationAvailability.fromApi(availability),
    portsTotal = portsTotal, portsWorking = portsWorking, portsFree = portsFree,
    connectorTypes = connectorTypes.map { ConnectorType.fromApi(it) },
    minPowerKw = minPowerKw, maxPowerKw = maxPowerKw,
    minPrice = minPricePerKwh, maxPrice = maxPricePerKwh,
    distanceKm = distanceKm, compatiblePorts = compatiblePorts,
)

internal fun CatalogPortDto.toDomain() = CatalogPort(
    id = id,
    portNumber = portNumber,
    connectorType = ConnectorType.fromApi(connectorType),
    powerKw = powerKw,
    technicalStatus = PortTechnicalStatus.fromApi(technicalStatus),
    availability = PortAvailability.fromApi(availability),
    pricePerKwh = pricePerKwh,
    compatible = compatible,
    effectivePowerKw = effectivePowerKw,
)

internal fun VehicleDto.toDomain() = Vehicle(
    id = id, brand = brand, model = model, year = year,
    batteryCapacityKwh = batteryCapacityKwh,
    connectorType = ConnectorType.fromApi(connectorType),
    maxPowerKw = maxPowerKw,
    isActive = isActive,
)

internal fun VehicleDraft.toDto() = VehicleWriteDto(
    brand = brand, model = model, year = year,
    batteryCapacityKwh = batteryCapacityKwh,
    connectorType = connectorType.apiValue,
    maxPowerKw = maxPowerKw,
)
