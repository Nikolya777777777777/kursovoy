package com.voltpoint.app.domain.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.*

interface ChargingRepository {
    suspend fun preview(reservationId: Long): AppResult<StartPreview>
    suspend fun start(reservationId: Long, tariffId: Long): AppResult<ChargingSession>
    suspend fun active(): AppResult<ChargingSession?>
    suspend fun session(id: Long, admin: Boolean): AppResult<ChargingSession>
    suspend fun stop(id: Long): AppResult<ChargingSession>
    suspend fun terminate(id: Long, reason: String): AppResult<ChargingSession>
    suspend fun sessions(query: ChargingQuery, page: Int): AppResult<ChargingSessionPage>
}
