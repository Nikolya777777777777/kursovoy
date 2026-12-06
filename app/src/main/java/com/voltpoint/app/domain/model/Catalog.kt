package com.voltpoint.app.domain.model

import java.math.BigDecimal

enum class StationAvailability(val apiValue: String, val label: String) {
    AVAILABLE("available", "Є вільні порти"),
    BUSY("busy", "Усі порти зайняті"),
    UNAVAILABLE("unavailable", "Недоступна");

    companion object {
        fun fromApi(value: String) = entries.firstOrNull { it.apiValue == value } ?: throw IllegalArgumentException("Unknown availability")
    }
}

enum class PortAvailability(val apiValue: String, val label: String) {
    FREE("free", "Вільний"),
    BUSY("busy", "Зайнятий"),
    UNAVAILABLE("unavailable", "Недоступний");

    companion object {
        fun fromApi(value: String) = entries.firstOrNull { it.apiValue == value } ?: throw IllegalArgumentException("Unknown port availability")
    }
}

enum class CatalogSort(val apiValue: String, val label: String, val needsLocation: Boolean = false) {
    NAME("name", "За назвою"),
    PRICE("price", "Спочатку дешевші"),
    POWER("power", "Спочатку потужніші"),
    FREE_PORTS("free_ports", "Більше вільних портів"),
    DISTANCE("distance", "Найближчі", needsLocation = true),
}

data class UserLocation(val latitude: Double, val longitude: Double)

data class CatalogFilters(
    val connectorType: ConnectorType? = null,
    val minPowerKw: BigDecimal? = null,
    val maxPrice: BigDecimal? = null,
    val availableOnly: Boolean = false,

    val compatibleOnly: Boolean = false,
) {
    val activeCount: Int
        get() = listOf(connectorType != null, minPowerKw != null, maxPrice != null, availableOnly, compatibleOnly).count { it }
}

data class CatalogQuery(
    val cityId: Long?,
    val search: String = "",
    val filters: CatalogFilters = CatalogFilters(),
    val sort: CatalogSort = CatalogSort.NAME,

    val vehicleId: Long? = null,
    val location: UserLocation? = null,
)

data class CatalogStation(
    val id: Long,
    val cityId: Long,
    val cityName: String,
    val name: String,
    val address: String,
    val latitude: BigDecimal,
    val longitude: BigDecimal,
    val hours: WorkingHours,
    val isOpenNow: Boolean,
    val availability: StationAvailability,
    val portsTotal: Int,
    val portsWorking: Int,
    val portsFree: Int,
    val connectorTypes: List<ConnectorType>,
    val minPowerKw: BigDecimal?,
    val maxPowerKw: BigDecimal?,
    val minPrice: BigDecimal?,
    val maxPrice: BigDecimal?,
    val distanceKm: Double?,
    val compatiblePorts: Int?,
)

data class CatalogPort(
    val id: Long,
    val portNumber: Int,
    val connectorType: ConnectorType,
    val powerKw: BigDecimal,
    val technicalStatus: PortTechnicalStatus,
    val availability: PortAvailability,
    val pricePerKwh: BigDecimal?,

    val compatible: Boolean?,
    val effectivePowerKw: BigDecimal?,
)

data class CatalogStationDetail(
    val station: CatalogStation,
    val ports: List<CatalogPort>,
)

data class CatalogPage(
    val items: List<CatalogStation>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
)
