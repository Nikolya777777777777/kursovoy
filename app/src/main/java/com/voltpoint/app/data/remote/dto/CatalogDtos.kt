package com.voltpoint.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CatalogPortDto(
    val id: Long,
    @SerialName("port_number") val portNumber: Int,
    @SerialName("connector_type") val connectorType: String,
    @SerialName("power_kw") val powerKw: JsonDecimal,
    @SerialName("technical_status") val technicalStatus: String,
    val availability: String,
    @SerialName("price_per_kwh") val pricePerKwh: JsonDecimal? = null,
    val compatible: Boolean? = null,
    @SerialName("effective_power_kw") val effectivePowerKw: JsonDecimal? = null,
)

@Serializable
data class CatalogStationDto(
    val id: Long,
    @SerialName("city_id") val cityId: Long,
    @SerialName("city_name") val cityName: String,
    val name: String,
    val address: String,
    val latitude: JsonDecimal,
    val longitude: JsonDecimal,
    @SerialName("is_24h") val is24h: Boolean,
    @SerialName("opening_time") val openingTime: String? = null,
    @SerialName("closing_time") val closingTime: String? = null,
    @SerialName("is_open_now") val isOpenNow: Boolean,
    val availability: String,
    @SerialName("ports_total") val portsTotal: Int,
    @SerialName("ports_working") val portsWorking: Int,
    @SerialName("ports_free") val portsFree: Int,
    @SerialName("connector_types") val connectorTypes: List<String>,
    @SerialName("min_power_kw") val minPowerKw: JsonDecimal? = null,
    @SerialName("max_power_kw") val maxPowerKw: JsonDecimal? = null,
    @SerialName("min_price_per_kwh") val minPricePerKwh: JsonDecimal? = null,
    @SerialName("max_price_per_kwh") val maxPricePerKwh: JsonDecimal? = null,
    @SerialName("distance_km") val distanceKm: Double? = null,
    @SerialName("compatible_ports") val compatiblePorts: Int? = null,
)

@Serializable
data class CatalogStationDetailDto(
    val id: Long,
    @SerialName("city_id") val cityId: Long,
    @SerialName("city_name") val cityName: String,
    val name: String,
    val address: String,
    val latitude: JsonDecimal,
    val longitude: JsonDecimal,
    @SerialName("is_24h") val is24h: Boolean,
    @SerialName("opening_time") val openingTime: String? = null,
    @SerialName("closing_time") val closingTime: String? = null,
    @SerialName("is_open_now") val isOpenNow: Boolean,
    val availability: String,
    @SerialName("ports_total") val portsTotal: Int,
    @SerialName("ports_working") val portsWorking: Int,
    @SerialName("ports_free") val portsFree: Int,
    @SerialName("connector_types") val connectorTypes: List<String>,
    @SerialName("min_power_kw") val minPowerKw: JsonDecimal? = null,
    @SerialName("max_power_kw") val maxPowerKw: JsonDecimal? = null,
    @SerialName("min_price_per_kwh") val minPricePerKwh: JsonDecimal? = null,
    @SerialName("max_price_per_kwh") val maxPricePerKwh: JsonDecimal? = null,
    @SerialName("distance_km") val distanceKm: Double? = null,
    @SerialName("compatible_ports") val compatiblePorts: Int? = null,
    val ports: List<CatalogPortDto>,
) {
    fun station() = CatalogStationDto(
        id, cityId, cityName, name, address, latitude, longitude, is24h, openingTime, closingTime, isOpenNow,
        availability, portsTotal, portsWorking, portsFree, connectorTypes, minPowerKw, maxPowerKw,
        minPricePerKwh, maxPricePerKwh, distanceKm, compatiblePorts,
    )
}

@Serializable
data class CatalogPageDto(
    val items: List<CatalogStationDto>,
    val total: Int,
    val page: Int,
    @SerialName("page_size") val pageSize: Int,
)

@Serializable
data class VehicleDto(
    val id: Long,
    val brand: String,
    val model: String,
    val year: Int? = null,
    @SerialName("battery_capacity_kwh") val batteryCapacityKwh: JsonDecimal,
    @SerialName("connector_type") val connectorType: String,
    @SerialName("max_power_kw") val maxPowerKw: JsonDecimal,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class VehicleWriteDto(
    val brand: String,
    val model: String,
    val year: Int?,
    @SerialName("battery_capacity_kwh") val batteryCapacityKwh: JsonDecimal,
    @SerialName("connector_type") val connectorType: String,
    @SerialName("max_power_kw") val maxPowerKw: JsonDecimal,
)
