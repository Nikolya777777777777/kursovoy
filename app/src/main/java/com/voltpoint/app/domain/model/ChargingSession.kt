package com.voltpoint.app.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class ChargingStatus(val apiValue: String, val label: String) {
    ACTIVE("active", "Активні"), COMPLETED("completed", "Завершені"), TERMINATED("terminated", "Примусово завершені");
    companion object { fun fromApi(value: String) = entries.first { it.apiValue == value } }
}

data class StartPreview(
    val reservationId: Long, val estimate: ChargingEstimate, val tariffChanged: Boolean,
    val startAllowed: Boolean, val serverNow: Instant, val startAt: Instant,
    val startDeadline: Instant, val sessionId: Long?,
)

data class ChargingSession(
    val id: Long, val reservationId: Long, val userId: Long, val userName: String, val userEmail: String,
    val vehicleId: Long, val vehicleName: String, val stationId: Long, val stationName: String,
    val stationAddress: String, val portId: Long, val portNumber: Int, val connectorType: ConnectorType,
    val status: ChargingStatus, val startedAt: Instant, val endedAt: Instant?, val reservationEndAt: Instant,
    val serverNow: Instant, val initialSoc: BigDecimal, val targetSoc: BigDecimal, val currentSoc: BigDecimal,
    val batteryCapacityKwh: BigDecimal, val effectivePowerKw: BigDecimal, val efficiency: BigDecimal,
    val tariffSnapshot: BigDecimal, val simulationSpeed: Int, val deliveredEnergyKwh: BigDecimal,
    val currentCost: BigDecimal, val realElapsedSeconds: BigDecimal, val simulatedElapsedSeconds: BigDecimal,
    val remainingRealSeconds: BigDecimal, val remainingSimulatedSeconds: BigDecimal, val expectedEndAt: Instant,
    val endReason: String?, val endComment: String?, val payment: SimulatedPayment? = null,
) {
    val isActive get() = status == ChargingStatus.ACTIVE
    val statusLabel get() = if (isActive) "Заряджання триває" else if (status == ChargingStatus.TERMINATED) "Примусово завершено" else "Завершено"
    val reasonLabel get() = when (endReason) {
        "target_reached" -> "Досягнуто цільового заряду"
        "reservation_ended" -> "Закінчився час бронювання"
        "stopped_by_user" -> "Завершено користувачем"
        "terminated_by_admin" -> "Завершено адміністратором"
        "technical_failure" -> "Технічна причина"
        else -> "—"
    }
}

data class ChargingQuery(val status: ChargingStatus? = null, val stationId: Long? = null,
    val date: LocalDate? = null, val search: String = "")
data class ChargingSessionPage(val items: List<ChargingSession>, val total: Int, val page: Int, val pageSize: Int)
