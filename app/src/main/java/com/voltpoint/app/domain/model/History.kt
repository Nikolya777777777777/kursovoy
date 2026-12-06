package com.voltpoint.app.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class SimulatedPayment(val id: Long, val sessionId: Long, val amount: BigDecimal,
    val currency: String, val status: String, val simulatedAt: Instant) {
    val statusLabel get() = if (status == "simulated_paid") "Симульовано сплачено" else "Невідомий статус"
}

data class HistoryQuery(val dateFrom: LocalDate, val dateTo: LocalDate,
    val vehicleId: Long? = null, val status: ChargingStatus? = null)

data class PersonalStatistics(val dateFrom: LocalDate, val dateTo: LocalDate, val sessionCount: Int,
    val totalEnergyKwh: BigDecimal, val totalCost: BigDecimal, val averageSimulatedSeconds: BigDecimal,
    val averageRealSeconds: BigDecimal, val currency: String)

data class ElectronicReceipt(val number: String, val notice: String, val session: ChargingSession)
