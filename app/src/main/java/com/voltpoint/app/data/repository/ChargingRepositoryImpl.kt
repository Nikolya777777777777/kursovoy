package com.voltpoint.app.data.repository

import com.voltpoint.app.data.remote.api.ChargingApi
import com.voltpoint.app.data.remote.dto.*
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.ChargingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

class ChargingRepositoryImpl(private val api: ChargingApi) : ChargingRepository {
    private suspend fun <T> call(block: suspend () -> T) = withContext(Dispatchers.IO) { safeApiCall(block) }
    override suspend fun preview(reservationId: Long) = call {
        val r = api.preview(reservationId)
        StartPreview(r.reservationId, r.estimate.toDomain(), r.tariffChanged, r.startAllowed, Instant.parse(r.serverNow),
            Instant.parse(r.startAt), Instant.parse(r.startDeadline), r.sessionId)
    }
    override suspend fun start(reservationId: Long, tariffId: Long) = call { api.start(reservationId, StartSessionDto(tariffId)).toDomain() }
    override suspend fun active() = call { api.active()?.toDomain() }
    override suspend fun session(id: Long, admin: Boolean) = call {
        api.session(if (admin) "api/admin/sessions/$id" else "api/sessions/$id").toDomain()
    }
    override suspend fun stop(id: Long) = call { api.stop(id).toDomain() }
    override suspend fun terminate(id: Long, reason: String) = call { api.terminate(id, TerminateSessionDto(reason)).toDomain() }
    override suspend fun sessions(query: ChargingQuery, page: Int) = call {
        val dto = api.sessions(query.status?.apiValue, query.stationId, query.date?.toString(), query.search.trim().takeIf { it.isNotEmpty() }, page)
        ChargingSessionPage(dto.items.map { it.toDomain() }, dto.total, dto.page, dto.pageSize)
    }
}

internal fun ChargingSessionDto.toDomain() = ChargingSession(
    id, reservationId, userId, userName, userEmail, vehicleId, vehicleName, stationId, stationName, stationAddress,
    portId, portNumber, ConnectorType.fromApi(connectorType), ChargingStatus.fromApi(status), Instant.parse(startedAt),
    endedAt?.let(Instant::parse), Instant.parse(reservationEndAt), Instant.parse(serverNow), initialSoc, targetSoc,
    currentSoc, batteryCapacityKwh, effectivePowerKw, efficiency, tariffSnapshot, simulationSpeed, deliveredEnergyKwh,
    currentCost, realElapsedSeconds, simulatedElapsedSeconds, remainingRealSeconds, remainingSimulatedSeconds,
    Instant.parse(expectedEndAt), endReason, endComment, payment?.toDomain(),
)

internal fun PaymentDto.toDomain() = SimulatedPayment(id, sessionId, amount, currency, status, Instant.parse(simulatedAt))
