package com.voltpoint.app.core.validation

import java.math.BigDecimal
import java.time.LocalTime

object StationValidation {
    const val NAME_MAX = 150
    const val ADDRESS_MAX = 255
    const val PORT_NUMBER_MAX = 999
    private val MAX_POWER = BigDecimal("1000")
    private val MAX_PRICE = BigDecimal("1000")

    data class Parsed<T>(val value: T?, val error: String?)

    fun cleanText(raw: String): String = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    fun validateName(raw: String): String? = validateText(raw, "назву станції", NAME_MAX)

    fun validateAddress(raw: String): String? = validateText(raw, "адресу", ADDRESS_MAX)

    private fun validateText(raw: String, what: String, max: Int): String? {
        val text = cleanText(raw)
        return when {
            text.isEmpty() -> "Вкажіть $what"
            text.length > max -> "Не більше $max символів"
            else -> null
        }
    }

    fun parseDecimal(raw: String): BigDecimal? = raw.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toBigDecimalOrNull()

    fun latitude(raw: String): Parsed<BigDecimal> = coordinate(raw, BigDecimal("-90"), BigDecimal("90"), "Широта")

    fun longitude(raw: String): Parsed<BigDecimal> = coordinate(raw, BigDecimal("-180"), BigDecimal("180"), "Довгота")

    private fun coordinate(raw: String, min: BigDecimal, max: BigDecimal, label: String): Parsed<BigDecimal> {
        if (raw.isBlank()) return Parsed(null, "Вкажіть значення")
        val value = parseDecimal(raw) ?: return Parsed(null, "Введіть число, наприклад 50.4501")
        return when {
            value < min || value > max -> Parsed(null, "$label має бути від ${min.toPlainString()} до ${max.toPlainString()}")
            value.stripTrailingZeros().scale() > 6 -> Parsed(null, "Не більше 6 знаків після коми")
            else -> Parsed(value, null)
        }
    }

    fun time(raw: String): Parsed<LocalTime> {
        val text = raw.trim().replace('.', ':').replace(',', ':')
        if (text.isEmpty()) return Parsed(null, "Вкажіть час")
        val normalized = if (':' !in text && text.length in 3..4 && text.all { it.isDigit() }) {
            text.dropLast(2) + ":" + text.takeLast(2)
        } else {
            text
        }
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(normalized) ?: return Parsed(null, "Формат ГГ:ХХ")
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        if (hour > 23 || minute > 59) return Parsed(null, "Некоректний час")
        return Parsed(LocalTime.of(hour, minute), null)
    }

    fun validateHours(is24h: Boolean, opening: LocalTime?, closing: LocalTime?): String? = when {
        is24h -> null
        opening == null || closing == null -> null  
        !opening.isBefore(closing) -> "Час відкриття має бути раніше за час закриття"
        else -> null
    }

    fun power(raw: String): Parsed<BigDecimal> = positiveDecimal(raw, MAX_POWER, "кВт")

    fun price(raw: String): Parsed<BigDecimal> = positiveDecimal(raw, MAX_PRICE, "грн")

    private fun positiveDecimal(raw: String, max: BigDecimal, unit: String): Parsed<BigDecimal> {
        if (raw.isBlank()) return Parsed(null, "Вкажіть значення")
        val value = parseDecimal(raw) ?: return Parsed(null, "Введіть число")
        return when {
            value.signum() <= 0 -> Parsed(null, "Значення має бути більшим за 0")
            value > max -> Parsed(null, "Не більше ${max.toPlainString()} $unit")
            value.stripTrailingZeros().scale() > 2 -> Parsed(null, "Не більше 2 знаків після коми")
            else -> Parsed(value, null)
        }
    }

    fun portNumber(raw: String): Parsed<Int> {
        if (raw.isBlank()) return Parsed(null, null)
        val value = raw.trim().toIntOrNull() ?: return Parsed(null, "Введіть ціле число")
        return if (value in 1..PORT_NUMBER_MAX) Parsed(value, null) else Parsed(null, "Від 1 до $PORT_NUMBER_MAX")
    }
}
