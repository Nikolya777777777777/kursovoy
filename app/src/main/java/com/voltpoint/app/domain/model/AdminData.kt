package com.voltpoint.app.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class AnalyticsQuery(val from: LocalDate, val to: LocalDate, val cityId: Long? = null, val stationId: Long? = null)
data class DailyPoint(val date: LocalDate, val sessions: Int, val energy: BigDecimal, val paid: BigDecimal)
data class GroupStatistics(val key: String, val label: String, val count: Int, val energy: BigDecimal, val paid: BigDecimal)
data class PortUtilization(val id: Long, val station: String, val number: Int, val occupied: BigDecimal, val observed: BigDecimal, val percent: BigDecimal)
data class AnalyticsSummary(val completed: Int, val terminated: Int, val energy: BigDecimal, val paid: BigDecimal,
    val realSeconds: BigDecimal, val simulatedSeconds: BigDecimal, val utilization: BigDecimal, val missingPayments: Int)
data class AnalyticsData(val from: LocalDate, val to: LocalDate, val now: Instant, val summary: AnalyticsSummary,
    val daily: List<DailyPoint>, val stations: List<GroupStatistics>, val connectors: List<GroupStatistics>, val ports: List<PortUtilization>)
data class CityDistribution(val id: Long, val name: String, val stations: Int, val ports: Int)
data class DashboardData(val now: Instant, val counts: Map<String, Int>, val states: Map<String, Int>,
    val cities: List<CityDistribution>, val monthPaid: BigDecimal, val week: List<DailyPoint>)
data class Client(val id: Long, val name: String, val email: String, val role: String, val active: Boolean,
    val created: Instant, val vehicles: Int? = null, val reservations: Int? = null, val sessions: Int? = null)
data class ClientPage(val items: List<Client>, val total: Int, val page: Int)
data class HomeData(val stations: List<CatalogStation>, val next: Reservation?, val active: ChargingSession?, val statistics: PersonalStatistics)
