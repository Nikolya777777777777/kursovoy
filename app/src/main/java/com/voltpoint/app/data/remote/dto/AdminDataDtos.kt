package com.voltpoint.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class DailyPointDto(val date: String, val sessions: Int, @SerialName("energy_kwh") val energy: JsonDecimal, @SerialName("paid_amount") val paid: JsonDecimal)
@Serializable data class GroupStatisticsDto(val key: String, val label: String, @SerialName("session_count") val count: Int,
    @SerialName("energy_kwh") val energy: JsonDecimal, @SerialName("paid_amount") val paid: JsonDecimal)
@Serializable data class PortUtilizationDto(@SerialName("port_id") val id: Long, @SerialName("station_name") val station: String,
    @SerialName("port_number") val number: Int, @SerialName("occupied_seconds") val occupied: JsonDecimal,
    @SerialName("observation_seconds") val observed: JsonDecimal, val percent: JsonDecimal)
@Serializable data class AnalyticsSummaryDto(val completed: Int, val terminated: Int, @SerialName("energy_kwh") val energy: JsonDecimal,
    @SerialName("paid_amount") val paid: JsonDecimal, @SerialName("average_real_seconds") val real: JsonDecimal,
    @SerialName("average_simulated_seconds") val simulated: JsonDecimal, @SerialName("utilization_percent") val utilization: JsonDecimal,
    @SerialName("missing_payments") val missing: Int)
@Serializable data class AnalyticsDto(@SerialName("date_from") val from: String, @SerialName("date_to") val to: String,
    @SerialName("server_now") val now: String, val summary: AnalyticsSummaryDto, val daily: List<DailyPointDto>,
    val stations: List<GroupStatisticsDto>, val connectors: List<GroupStatisticsDto>, val ports: List<PortUtilizationDto>)
@Serializable data class CityDistributionDto(@SerialName("city_id") val id: Long, @SerialName("city_name") val name: String, val stations: Int, val ports: Int)
@Serializable data class DashboardDto(@SerialName("server_now") val now: String, val counts: Map<String,Int>,
    @SerialName("technical_states") val states: Map<String,Int>, val cities: List<CityDistributionDto>,
    @SerialName("month_paid_amount") val monthPaid: JsonDecimal, val week: List<DailyPointDto>)
@Serializable data class ClientDto(val id: Long, val name: String, val email: String, val role: String,
    @SerialName("is_active") val active: Boolean, @SerialName("created_at") val created: String,
    @SerialName("vehicles_count") val vehicles: Int? = null, @SerialName("reservations_count") val reservations: Int? = null,
    @SerialName("sessions_count") val sessions: Int? = null)
@Serializable data class ClientPageDto(val items: List<ClientDto>, val total: Int, val page: Int)
@Serializable data class ClientStatusDto(@SerialName("is_active") val active: Boolean)
@Serializable data class HomeDto(val stations: CatalogPageDto, @SerialName("next_reservation") val next: ReservationDto? = null,
    @SerialName("active_session") val active: ChargingSessionDto? = null, val statistics: StatisticsDto)
