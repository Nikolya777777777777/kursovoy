package com.voltpoint.app.domain.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.*

interface HistoryRepository {
    suspend fun history(query: HistoryQuery, page: Int): AppResult<ChargingSessionPage>
    suspend fun statistics(query: HistoryQuery): AppResult<PersonalStatistics>
    suspend fun receipt(sessionId: Long): AppResult<ElectronicReceipt>
}
