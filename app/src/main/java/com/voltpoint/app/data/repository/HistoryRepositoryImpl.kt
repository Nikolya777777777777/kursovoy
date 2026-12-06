package com.voltpoint.app.data.repository

import com.voltpoint.app.data.remote.api.HistoryApi
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.HistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class HistoryRepositoryImpl(private val api: HistoryApi) : HistoryRepository {
    private suspend fun <T> call(block: suspend () -> T) = withContext(Dispatchers.IO) { safeApiCall(block) }
    override suspend fun history(query: HistoryQuery, page: Int) = call {
        val r = api.history(query.dateFrom.toString(), query.dateTo.toString(), query.vehicleId, query.status?.apiValue, page)
        ChargingSessionPage(r.items.map { it.toDomain() }, r.total, r.page, r.pageSize)
    }
    override suspend fun statistics(query: HistoryQuery) = call {
        val r = api.statistics(query.dateFrom.toString(), query.dateTo.toString(), query.vehicleId, query.status?.apiValue)
        PersonalStatistics(LocalDate.parse(r.dateFrom), LocalDate.parse(r.dateTo), r.sessionCount,
            r.totalEnergyKwh, r.totalCost, r.averageSimulatedSeconds, r.averageRealSeconds, r.currency)
    }
    override suspend fun receipt(sessionId: Long) = call {
        val r = api.receipt(sessionId)
        ElectronicReceipt(r.receiptNumber, r.notice, r.session.toDomain())
    }
}
