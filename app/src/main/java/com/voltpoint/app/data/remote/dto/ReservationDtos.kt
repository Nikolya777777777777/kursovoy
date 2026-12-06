package com.voltpoint.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EstimateRequestDto(
    @SerialName("vehicle_id") val vehicleId: Long,
    @SerialName("port_id") val portId: Long,
    @SerialName("initial_soc") val initialSoc: JsonDecimal,
    @SerialName("target_soc") val targetSoc: JsonDecimal,
)

@Serializable
data class AvailabilityRequestDto(
    @SerialName("vehicle_id") val vehicleId: Long,
    @SerialName("port_id") val portId: Long,
    @SerialName("initial_soc") val initialSoc: JsonDecimal,
    @SerialName("target_soc") val targetSoc: JsonDecimal,
    val date: String,
)

@Serializable
data class ReservationCreateDto(
    @SerialName("vehicle_id") val vehicleId: Long,
    @SerialName("port_id") val portId: Long,
    @SerialName("initial_soc") val initialSoc: JsonDecimal,
    @SerialName("target_soc") val targetSoc: JsonDecimal,
    @SerialName("start_at") val startAt: String,
    @SerialName("expected_tariff_id") val expectedTariffId: Long,
)

@Serializable
data class EstimateDto(
    @SerialName("battery_capacity_kwh") val batteryCapacityKwh: JsonDecimal,
    @SerialName("effective_power_kw") val effectivePowerKw: JsonDecimal,
    val efficiency: JsonDecimal,
    @SerialName("battery_energy_kwh") val batteryEnergyKwh: JsonDecimal,
    @SerialName("station_energy_kwh") val stationEnergyKwh: JsonDecimal,
    @SerialName("duration_minutes") val durationMinutes: JsonDecimal,
    @SerialName("reserved_minutes") val reservedMinutes: Int,
    @SerialName("tariff_id") val tariffId: Long,
    @SerialName("price_per_kwh") val pricePerKwh: JsonDecimal,
    @SerialName("estimated_cost") val estimatedCost: JsonDecimal,
)

@Serializable
data class AvailableWindowDto(@SerialName("start_at") val startAt: String, @SerialName("end_at") val endAt: String)

@Serializable
data class AvailabilityDto(
    val date: String,
    @SerialName("server_now") val serverNow: String,
    val estimate: EstimateDto,
    val windows: List<AvailableWindowDto>,
    val starts: List<String>,
)

@Serializable
data class CancelReservationDto(val reason: String)

@Serializable
data class ReservationDto(
    val id: Long,
    @SerialName("session_id") val sessionId: Long? = null,
    @SerialName("user_id") val userId: Long,
    @SerialName("user_name") val userName: String,
    @SerialName("user_email") val userEmail: String,
    @SerialName("vehicle_id") val vehicleId: Long,
    @SerialName("vehicle_name") val vehicleName: String,
    @SerialName("station_id") val stationId: Long,
    @SerialName("station_name") val stationName: String,
    @SerialName("station_address") val stationAddress: String,
    @SerialName("port_id") val portId: Long,
    @SerialName("port_number") val portNumber: Int,
    @SerialName("connector_type") val connectorType: String,
    @SerialName("start_at") val startAt: String,
    @SerialName("end_at") val endAt: String,
    @SerialName("initial_soc") val initialSoc: JsonDecimal,
    @SerialName("target_soc") val targetSoc: JsonDecimal,
    @SerialName("estimated_energy_kwh") val estimatedEnergyKwh: JsonDecimal,
    @SerialName("estimated_cost") val estimatedCost: JsonDecimal,
    @SerialName("tariff_id") val tariffId: Long,
    @SerialName("price_per_kwh") val pricePerKwh: JsonDecimal,
    @SerialName("battery_capacity_kwh") val batteryCapacityKwh: JsonDecimal? = null,
    @SerialName("effective_power_kw") val effectivePowerKw: JsonDecimal? = null,
    val efficiency: JsonDecimal? = null,
    @SerialName("duration_minutes") val durationMinutes: JsonDecimal? = null,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("cancelled_at") val cancelledAt: String? = null,
    @SerialName("cancellation_reason") val cancellationReason: String? = null,
    @SerialName("cancelled_by_user_id") val cancelledByUserId: Long? = null,
    @SerialName("can_cancel") val canCancel: Boolean,
    @SerialName("start_window_open") val startWindowOpen: Boolean,
)

@Serializable
data class ReservationPageDto(
    val items: List<ReservationDto>, val total: Int, val page: Int,
    @SerialName("page_size") val pageSize: Int,
)
