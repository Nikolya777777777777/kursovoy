package com.voltpoint.app.data.repository

import com.voltpoint.app.data.remote.api.ReservationsApi
import com.voltpoint.app.data.remote.dto.*
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.ReservationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

class ReservationRepositoryImpl(private val api: ReservationsApi) : ReservationRepository {
    private suspend fun <T> call(block: suspend () -> T) = withContext(Dispatchers.IO) { safeApiCall(block) }
    private fun path(admin: Boolean) = if (admin) "api/admin/reservations" else "api/reservations"

    override suspend fun estimate(input: BookingInput) = call {
        api.estimate(EstimateRequestDto(input.vehicleId, input.portId, input.initialSoc, input.targetSoc)).toDomain()
    }
    override suspend fun availability(input: BookingInput, date: LocalDate) = call {
        val dto = api.availability(AvailabilityRequestDto(input.vehicleId, input.portId, input.initialSoc, input.targetSoc, date.toString()))
        BookingAvailability(LocalDate.parse(dto.date), Instant.parse(dto.serverNow), dto.estimate.toDomain(),
            dto.windows.map { AvailableWindow(Instant.parse(it.startAt), Instant.parse(it.endAt)) }, dto.starts.map(Instant::parse))
    }
    override suspend fun create(input: BookingInput, start: Instant, tariffId: Long) = call {
        api.create(ReservationCreateDto(input.vehicleId, input.portId, input.initialSoc, input.targetSoc, start.toString(), tariffId)).toDomain()
    }
    override suspend fun reservations(admin: Boolean, query: ReservationQuery, page: Int) = call {
        val dto = api.reservations(path(admin), query.status?.apiValue, query.stationId, query.date?.toString(),
            query.search.trim().takeIf { it.isNotEmpty() }, page)
        ReservationPage(dto.items.map { it.toDomain() }, dto.total, dto.page, dto.pageSize)
    }
    override suspend fun reservation(id: Long, admin: Boolean) = call { api.reservation("${path(admin)}/$id").toDomain() }
    override suspend fun cancel(id: Long, admin: Boolean, reason: String) = call {
        api.cancel("${path(admin)}/$id/cancel", CancelReservationDto(reason)).toDomain()
    }
}

internal fun EstimateDto.toDomain() = ChargingEstimate(batteryCapacityKwh, effectivePowerKw, efficiency, batteryEnergyKwh,
    stationEnergyKwh, durationMinutes, reservedMinutes, tariffId, pricePerKwh, estimatedCost)

internal fun ReservationDto.toDomain() = Reservation(
    id, userId, userName, userEmail, vehicleId, vehicleName, stationId, stationName, stationAddress,
    portId, portNumber, ConnectorType.fromApi(connectorType), Instant.parse(startAt), Instant.parse(endAt),
    initialSoc, targetSoc, estimatedEnergyKwh, estimatedCost, tariffId, pricePerKwh, batteryCapacityKwh,
    effectivePowerKw, efficiency, durationMinutes, ReservationStatus.fromApi(status), Instant.parse(createdAt),
    cancelledAt?.let(Instant::parse), cancellationReason, cancelledByUserId, canCancel, startWindowOpen, sessionId,
)
