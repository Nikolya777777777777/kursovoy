package com.voltpoint.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PaymentDto(
    val id: Long,
    @SerialName("session_id") val sessionId: Long,
    val amount: JsonDecimal, val currency: String, val status: String,
    @SerialName("simulated_at") val simulatedAt: String,
)

@Serializable
data class StatisticsDto(
    @SerialName("date_from") val dateFrom: String,
    @SerialName("date_to") val dateTo: String,
    @SerialName("session_count") val sessionCount: Int,
    @SerialName("total_energy_kwh") val totalEnergyKwh: JsonDecimal,
    @SerialName("total_cost") val totalCost: JsonDecimal,
    @SerialName("average_simulated_seconds") val averageSimulatedSeconds: JsonDecimal,
    @SerialName("average_real_seconds") val averageRealSeconds: JsonDecimal,
    val currency: String,
)

@Serializable
data class ReceiptDto(@SerialName("receipt_number") val receiptNumber: String, val notice: String, val session: ChargingSessionDto)
