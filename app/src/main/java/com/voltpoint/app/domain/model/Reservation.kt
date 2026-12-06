package com.voltpoint.app.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class ReservationStatus(val apiValue: String, val label: String) {
    CONFIRMED("confirmed", "Майбутні / очікують старту"),
    IN_PROGRESS("in_progress", "Активні"),
    COMPLETED("completed", "Завершені"),
    CANCELLED("cancelled", "Скасовані"),
    EXPIRED("expired", "Прострочені");
    companion object {
        fun fromApi(value: String) = entries.first { it.apiValue == value }
    }
}

data class ChargingEstimate(
    val batteryCapacityKwh: BigDecimal,
    val effectivePowerKw: BigDecimal,
    val efficiency: BigDecimal,
    val batteryEnergyKwh: BigDecimal,
    val stationEnergyKwh: BigDecimal,
    val durationMinutes: BigDecimal,
    val reservedMinutes: Int,
    val tariffId: Long,
    val pricePerKwh: BigDecimal,
    val estimatedCost: BigDecimal,
)

data class BookingInput(val vehicleId: Long, val portId: Long, val initialSoc: BigDecimal, val targetSoc: BigDecimal)

data class AvailableWindow(val start: Instant, val end: Instant)
data class BookingAvailability(
    val date: LocalDate, val serverNow: Instant, val estimate: ChargingEstimate,
    val windows: List<AvailableWindow>, val starts: List<Instant>,
)

data class Reservation(
    val id: Long, val userId: Long, val userName: String, val userEmail: String,
    val vehicleId: Long, val vehicleName: String,
    val stationId: Long, val stationName: String, val stationAddress: String,
    val portId: Long, val portNumber: Int, val connectorType: ConnectorType,
    val startAt: Instant, val endAt: Instant, val initialSoc: BigDecimal, val targetSoc: BigDecimal,
    val estimatedEnergyKwh: BigDecimal, val estimatedCost: BigDecimal,
    val tariffId: Long, val pricePerKwh: BigDecimal,
    val batteryCapacityKwh: BigDecimal?, val effectivePowerKw: BigDecimal?, val efficiency: BigDecimal?,
    val durationMinutes: BigDecimal?, val status: ReservationStatus, val createdAt: Instant,
    val cancelledAt: Instant?, val cancellationReason: String?, val cancelledByUserId: Long?,
    val canCancel: Boolean, val startWindowOpen: Boolean, val sessionId: Long? = null,
)

data class ReservationQuery(
    val status: ReservationStatus? = null, val stationId: Long? = null,
    val date: LocalDate? = null, val search: String = "",
)
data class ReservationPage(val items: List<Reservation>, val total: Int, val page: Int, val pageSize: Int)
