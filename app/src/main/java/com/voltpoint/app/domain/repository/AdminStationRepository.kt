package com.voltpoint.app.domain.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.ChargingPort
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.PortDraft
import com.voltpoint.app.domain.model.StationDetail
import com.voltpoint.app.domain.model.StationDraft
import com.voltpoint.app.domain.model.StationPage
import com.voltpoint.app.domain.model.StationQuery
import com.voltpoint.app.domain.model.Tariff
import java.math.BigDecimal

interface AdminStationRepository {
    suspend fun cities(): AppResult<List<City>>

    suspend fun stations(query: StationQuery, page: Int, pageSize: Int): AppResult<StationPage>

    suspend fun station(id: Long): AppResult<StationDetail>

    suspend fun createStation(draft: StationDraft): AppResult<StationDetail>

    suspend fun updateStation(id: Long, draft: StationDraft): AppResult<StationDetail>

    suspend fun setStationActive(id: Long, active: Boolean): AppResult<StationDetail>

    suspend fun createPort(stationId: Long, draft: PortDraft): AppResult<ChargingPort>

    suspend fun updatePort(portId: Long, draft: PortDraft): AppResult<ChargingPort>

    suspend fun setPortActive(portId: Long, active: Boolean): AppResult<ChargingPort>

    suspend fun portTariffs(portId: Long): AppResult<List<Tariff>>

    suspend fun setPortTariff(portId: Long, price: BigDecimal): AppResult<Tariff>

    suspend fun setStationTariff(stationId: Long, price: BigDecimal): AppResult<StationDetail>
}
