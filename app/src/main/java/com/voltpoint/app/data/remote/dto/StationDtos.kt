package com.voltpoint.app.data.remote.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal

object BigDecimalSerializer : KSerializer<BigDecimal> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("VoltPointBigDecimal", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): BigDecimal {
        val content = if (decoder is JsonDecoder) decoder.decodeJsonElement().jsonPrimitive.content else decoder.decodeString()
        return BigDecimal(content)
    }

    override fun serialize(encoder: Encoder, value: BigDecimal) = encoder.encodeString(value.toPlainString())
}

typealias JsonDecimal = @Serializable(with = BigDecimalSerializer::class) BigDecimal

@Serializable
data class CityDto(
    val id: Long,
    val name: String,
    val latitude: JsonDecimal,
    val longitude: JsonDecimal,
)

@Serializable
data class TariffDto(
    val id: Long,
    @SerialName("port_id") val portId: Long,
    @SerialName("price_per_kwh") val pricePerKwh: JsonDecimal,
    @SerialName("valid_from") val validFrom: String,
    @SerialName("valid_to") val validTo: String? = null,
)

@Serializable
data class PortDto(
    val id: Long,
    @SerialName("station_id") val stationId: Long,
    @SerialName("port_number") val portNumber: Int,
    @SerialName("connector_type") val connectorType: String,
    @SerialName("power_kw") val powerKw: JsonDecimal,
    @SerialName("technical_status") val technicalStatus: String,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("current_tariff") val currentTariff: TariffDto? = null,
)

@Serializable
data class StationSummaryDto(
    val id: Long,
    @SerialName("city_id") val cityId: Long,
    @SerialName("city_name") val cityName: String,
    val name: String,
    val address: String,
    val latitude: JsonDecimal,
    val longitude: JsonDecimal,
    @SerialName("is_24h") val is24h: Boolean,
    @SerialName("opening_time") val openingTime: String? = null,
    @SerialName("closing_time") val closingTime: String? = null,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("ports_total") val portsTotal: Int,
    @SerialName("ports_operational") val portsOperational: Int,
    @SerialName("min_power_kw") val minPowerKw: JsonDecimal? = null,
    @SerialName("max_power_kw") val maxPowerKw: JsonDecimal? = null,
)

@Serializable
data class StationDetailDto(
    val id: Long,
    @SerialName("city_id") val cityId: Long,
    @SerialName("city_name") val cityName: String,
    val name: String,
    val address: String,
    val latitude: JsonDecimal,
    val longitude: JsonDecimal,
    @SerialName("is_24h") val is24h: Boolean,
    @SerialName("opening_time") val openingTime: String? = null,
    @SerialName("closing_time") val closingTime: String? = null,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("ports_total") val portsTotal: Int,
    @SerialName("ports_operational") val portsOperational: Int,
    @SerialName("min_power_kw") val minPowerKw: JsonDecimal? = null,
    @SerialName("max_power_kw") val maxPowerKw: JsonDecimal? = null,
    val ports: List<PortDto>,
)

@Serializable
data class StationPageDto(
    val items: List<StationSummaryDto>,
    val total: Int,
    val page: Int,
    @SerialName("page_size") val pageSize: Int,
)

@Serializable
data class StationWriteDto(
    @SerialName("city_id") val cityId: Long,
    val name: String,
    val address: String,
    val latitude: JsonDecimal,
    val longitude: JsonDecimal,
    @SerialName("is_24h") val is24h: Boolean,
    @SerialName("opening_time") val openingTime: String?,
    @SerialName("closing_time") val closingTime: String?,
)

@Serializable
data class StationStatusDto(
    @SerialName("is_active") val isActive: Boolean,
)

@Serializable
data class PortCreateDto(
    @SerialName("port_number") val portNumber: Int?,
    @SerialName("connector_type") val connectorType: String,
    @SerialName("power_kw") val powerKw: JsonDecimal,
    @SerialName("technical_status") val technicalStatus: String,
    @SerialName("price_per_kwh") val pricePerKwh: JsonDecimal?,
)

@Serializable
data class PortUpdateDto(
    @SerialName("port_number") val portNumber: Int? = null,
    @SerialName("connector_type") val connectorType: String? = null,
    @SerialName("power_kw") val powerKw: JsonDecimal? = null,
    @SerialName("technical_status") val technicalStatus: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
)

@Serializable
data class TariffCreateDto(
    @SerialName("price_per_kwh") val pricePerKwh: JsonDecimal,
)
