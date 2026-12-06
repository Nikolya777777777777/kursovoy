package com.voltpoint.app.domain.repository
import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.*

interface AdminDataRepository {
    suspend fun dashboard(): AppResult<DashboardData>
    suspend fun analytics(query: AnalyticsQuery): AppResult<AnalyticsData>
    suspend fun clients(search: String, status: String, page: Int): AppResult<ClientPage>
    suspend fun client(id: Long): AppResult<Client>
    suspend fun status(id: Long, active: Boolean): AppResult<Unit>
    suspend fun home(cityId: Long, vehicleId: Long?): AppResult<HomeData>
}
