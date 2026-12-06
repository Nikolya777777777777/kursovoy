package com.voltpoint.app.core.validation

import java.math.BigDecimal

object VehicleValidation {
    const val TEXT_MAX = 60
    const val YEAR_MIN = 1990
    const val YEAR_MAX = 2100
    private val BATTERY_MAX = BigDecimal("300")
    private val POWER_MAX = BigDecimal("1000")

    fun validateText(raw: String, what: String): String? {
        val text = StationValidation.cleanText(raw)
        return when {
            text.isEmpty() -> "Вкажіть $what"
            text.length > TEXT_MAX -> "Не більше $TEXT_MAX символів"
            else -> null
        }
    }

    fun year(raw: String): StationValidation.Parsed<Int> {
        if (raw.isBlank()) return StationValidation.Parsed(null, null)
        val value = raw.trim().toIntOrNull() ?: return StationValidation.Parsed(null, "Введіть рік, наприклад 2022")
        return if (value in YEAR_MIN..YEAR_MAX) StationValidation.Parsed(value, null)
        else StationValidation.Parsed(null, "Від $YEAR_MIN до $YEAR_MAX")
    }

    fun battery(raw: String) = positive(raw, BATTERY_MAX, "кВт·год")

    fun maxPower(raw: String) = positive(raw, POWER_MAX, "кВт")

    private fun positive(raw: String, max: BigDecimal, unit: String): StationValidation.Parsed<BigDecimal> {
        if (raw.isBlank()) return StationValidation.Parsed(null, "Вкажіть значення")
        val value = StationValidation.parseDecimal(raw) ?: return StationValidation.Parsed(null, "Введіть число")
        return when {
            value.signum() <= 0 -> StationValidation.Parsed(null, "Значення має бути більшим за 0")
            value > max -> StationValidation.Parsed(null, "Не більше ${max.toPlainString()} $unit")
            value.stripTrailingZeros().scale() > 2 -> StationValidation.Parsed(null, "Не більше 2 знаків після коми")
            else -> StationValidation.Parsed(value, null)
        }
    }
}
