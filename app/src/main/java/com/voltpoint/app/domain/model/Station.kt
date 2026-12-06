package com.voltpoint.app.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalTime

enum class ConnectorType(val apiValue: String, val displayName: String) {
    TYPE2("TYPE2", "Type 2"),
    CCS2("CCS2", "CCS2"),
    CHADEMO("CHADEMO", "CHAdeMO"),
    GBT("GBT", "GB/T");

    companion object {
        fun fromApi(value: String): ConnectorType =
            entries.firstOrNull { it.apiValue == value } ?: throw IllegalArgumentException("Unknown connector")
    }
}

enum class PortTechnicalStatus(val apiValue: String, val displayName: String) {
    OPERATIONAL("operational", "Працює"),
    MAINTENANCE("maintenance", "Обслуговування"),
    OUT_OF_SERVICE("out_of_service", "Не працює");

    companion object {
        fun fromApi(value: String): PortTechnicalStatus =
            entries.firstOrNull { it.apiValue == value } ?: throw IllegalArgumentException("Unknown port status")
    }
}

enum class StationStatusFilter(val apiValue: String, val label: String) {
    ALL("all", "Усі"),
    ACTIVE("active", "Активні"),
    INACTIVE("inactive", "Неактивні"),
}

data class City(
    val id: Long,
    val name: String,
    val latitude: BigDecimal,
    val longitude: BigDecimal,
)

data class Tariff(
    val id: Long,
    val portId: Long,
    val pricePerKwh: BigDecimal,
    val validFrom: Instant,
    val validTo: Instant?,
)

data class ChargingPort(
    val id: Long,
    val stationId: Long,
    val portNumber: Int,
    val connectorType: ConnectorType,
    val powerKw: BigDecimal,
    val technicalStatus: PortTechnicalStatus,
    val isActive: Boolean,
    val currentTariff: Tariff?,
)

data class WorkingHours(
    val is24h: Boolean,
    val opening: LocalTime?,
    val closing: LocalTime?,
)

data class StationSummary(
    val id: Long,
    val cityId: Long,
    val cityName: String,
    val name: String,
    val address: String,
    val latitude: BigDecimal,
    val longitude: BigDecimal,
    val hours: WorkingHours,
    val isActive: Boolean,
    val portsTotal: Int,
    val portsOperational: Int,
    val minPowerKw: BigDecimal?,
    val maxPowerKw: BigDecimal?,
)

data class StationDetail(
    val summary: StationSummary,
    val ports: List<ChargingPort>,
)

data class StationPage(
    val items: List<StationSummary>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
)

data class StationQuery(
    val search: String = "",
    val cityId: Long? = null,
    val status: StationStatusFilter = StationStatusFilter.ALL,
)

data class StationDraft(
    val cityId: Long,
    val name: String,
    val address: String,
    val latitude: BigDecimal,
    val longitude: BigDecimal,
    val hours: WorkingHours,
)

data class PortDraft(
    val portNumber: Int?,
    val connectorType: ConnectorType,
    val powerKw: BigDecimal,
    val technicalStatus: PortTechnicalStatus,
    val initialPrice: BigDecimal?,
)
