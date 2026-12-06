package com.voltpoint.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StartSessionDto(@SerialName("expected_tariff_id") val expectedTariffId: Long)
@Serializable
data class TerminateSessionDto(val reason: String)

@Serializable
data class StartPreviewDto(
    @SerialName("reservation_id") val reservationId: Long,
    val estimate: EstimateDto,
    @SerialName("tariff_changed") val tariffChanged: Boolean,
    @SerialName("start_allowed") val startAllowed: Boolean,
    @SerialName("server_now") val serverNow: String,
    @SerialName("start_at") val startAt: String,
    @SerialName("start_deadline") val startDeadline: String,
    @SerialName("session_id") val sessionId: Long? = null,
)

@Serializable
data class ChargingSessionDto(
    val id: Long,
    val payment: PaymentDto? = null,
    @SerialName("reservation_id") val reservationId: Long,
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
    val status: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("reservation_end_at") val reservationEndAt: String,
    @SerialName("server_now") val serverNow: String,
    @SerialName("initial_soc") val initialSoc: JsonDecimal,
    @SerialName("target_soc") val targetSoc: JsonDecimal,
    @SerialName("current_soc") val currentSoc: JsonDecimal,
    @SerialName("battery_capacity_kwh") val batteryCapacityKwh: JsonDecimal,
    @SerialName("effective_power_kw") val effectivePowerKw: JsonDecimal,
    val efficiency: JsonDecimal,
    @SerialName("tariff_snapshot") val tariffSnapshot: JsonDecimal,
    @SerialName("simulation_speed") val simulationSpeed: Int,
    @SerialName("delivered_energy_kwh") val deliveredEnergyKwh: JsonDecimal,
    @SerialName("current_cost") val currentCost: JsonDecimal,
    @SerialName("real_elapsed_seconds") val realElapsedSeconds: JsonDecimal,
    @SerialName("simulated_elapsed_seconds") val simulatedElapsedSeconds: JsonDecimal,
    @SerialName("remaining_real_seconds") val remainingRealSeconds: JsonDecimal,
    @SerialName("remaining_simulated_seconds") val remainingSimulatedSeconds: JsonDecimal,
    @SerialName("expected_end_at") val expectedEndAt: String,
    @SerialName("end_reason") val endReason: String? = null,
    @SerialName("end_comment") val endComment: String? = null,
)

@Serializable
data class ChargingSessionPageDto(val items: List<ChargingSessionDto>, val total: Int, val page: Int,
    @SerialName("page_size") val pageSize: Int)
