package com.voltpoint.app.core

import com.voltpoint.app.domain.model.WorkingHours
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Formatters {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
    private val dateTimeFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    val displayZone: ZoneId = listOf("Europe/Kyiv", "Europe/Kiev")
        .firstOrNull { it in ZoneId.getAvailableZoneIds() }
        ?.let(ZoneId::of) ?: ZoneId.systemDefault()

    private fun BigDecimal.plain(): String = stripTrailingZeros().toPlainString().replace('.', ',')

    fun power(kw: BigDecimal): String = "${kw.plain()} кВт"

    fun powerRange(min: BigDecimal?, max: BigDecimal?): String = when {
        min == null || max == null -> "—"
        min.compareTo(max) == 0 -> power(min)
        else -> "${min.plain()}–${max.plain()} кВт"
    }

    fun price(value: BigDecimal): String = value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " грн/кВт·год"

    fun priceRange(min: BigDecimal?, max: BigDecimal?): String = when {
        min == null || max == null -> "Тариф не встановлено"
        min.compareTo(max) == 0 -> price(min)
        else -> "${min.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')}–" + price(max)
    }

    fun connectors(types: List<com.voltpoint.app.domain.model.ConnectorType>): String =
        if (types.isEmpty()) "—" else types.joinToString(", ") { it.displayName }

    fun editable(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()

    fun coordinates(lat: BigDecimal, lon: BigDecimal): String = "${editable(lat)}, ${editable(lon)}"

    fun hours(hours: WorkingHours): String = if (hours.is24h || hours.opening == null || hours.closing == null) {
        "Цілодобово"
    } else {
        "${hours.opening.format(timeFormat)}–${hours.closing.format(timeFormat)}"
    }

    fun time(value: java.time.LocalTime): String = value.format(timeFormat)

    fun dateTime(instant: Instant): String = instant.atZone(displayZone).format(dateTimeFormat)
}
