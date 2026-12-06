package com.voltpoint.app.data.repository
import com.voltpoint.app.data.remote.api.AdminDataApi
import com.voltpoint.app.data.remote.dto.*
import com.voltpoint.app.data.remote.safeApiCall
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.domain.repository.AdminDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

class AdminDataRepositoryImpl(private val api: AdminDataApi) : AdminDataRepository {
    private suspend fun <T> call(block: suspend () -> T) = withContext(Dispatchers.IO) { safeApiCall(block) }
    override suspend fun dashboard() = call { val r=api.dashboard(); DashboardData(Instant.parse(r.now), r.counts, r.states,
        r.cities.map { CityDistribution(it.id,it.name,it.stations,it.ports) },r.monthPaid,r.week.map { it.domain() }) }
    override suspend fun analytics(query: AnalyticsQuery) = call {
        val r=api.analytics(query.from.toString(),query.to.toString(),query.cityId,query.stationId)
        val s=r.summary
        AnalyticsData(LocalDate.parse(r.from),LocalDate.parse(r.to),Instant.parse(r.now),
            AnalyticsSummary(s.completed,s.terminated,s.energy,s.paid,s.real,s.simulated,s.utilization,s.missing),
            r.daily.map { it.domain() },r.stations.map { it.domain() },r.connectors.map { it.domain() },
            r.ports.map { PortUtilization(it.id,it.station,it.number,it.occupied,it.observed,it.percent) })
    }
    override suspend fun clients(search: String,status: String,page: Int) = call {
        val r=api.clients(search.trim().takeIf { it.isNotEmpty() },status,page); ClientPage(r.items.map { it.domain() },r.total,r.page)
    }
    override suspend fun client(id: Long) = call { api.client(id).domain() }
    override suspend fun status(id: Long,active: Boolean) = call { api.status(id,ClientStatusDto(active)); Unit }
    override suspend fun home(cityId: Long,vehicleId: Long?) = call {
        val r=api.home(cityId,vehicleId); val s=r.statistics
        HomeData(r.stations.items.map { it.toDomain() },r.next?.toDomain(),r.active?.toDomain(),
            PersonalStatistics(LocalDate.parse(s.dateFrom),LocalDate.parse(s.dateTo),s.sessionCount,s.totalEnergyKwh,s.totalCost,
                s.averageSimulatedSeconds,s.averageRealSeconds,s.currency))
    }
}
private fun DailyPointDto.domain()=DailyPoint(LocalDate.parse(date),sessions,energy,paid)
private fun GroupStatisticsDto.domain()=GroupStatistics(key,label,count,energy,paid)
private fun ClientDto.domain()=Client(id,name,email,role,active,Instant.parse(created),vehicles,reservations,sessions)
