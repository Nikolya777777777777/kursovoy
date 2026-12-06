package com.voltpoint.app.domain.model

import java.math.BigDecimal

data class Vehicle(
    val id: Long,
    val brand: String,
    val model: String,
    val year: Int?,
    val batteryCapacityKwh: BigDecimal,
    val connectorType: ConnectorType,
    val maxPowerKw: BigDecimal,
    val isActive: Boolean,
) {
    val title: String get() = listOfNotNull(brand, model, year?.toString()).joinToString(" ")
}

data class VehicleDraft(
    val brand: String,
    val model: String,
    val year: Int?,
    val batteryCapacityKwh: BigDecimal,
    val connectorType: ConnectorType,
    val maxPowerKw: BigDecimal,
)
