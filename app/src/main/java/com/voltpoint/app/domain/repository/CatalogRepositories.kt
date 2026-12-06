package com.voltpoint.app.domain.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.CatalogPage
import com.voltpoint.app.domain.model.CatalogQuery
import com.voltpoint.app.domain.model.CatalogStationDetail
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.UserLocation
import com.voltpoint.app.domain.model.Vehicle
import com.voltpoint.app.domain.model.VehicleDraft

interface CatalogRepository {
    suspend fun cities(): AppResult<List<City>>

    suspend fun stations(query: CatalogQuery, page: Int, pageSize: Int): AppResult<CatalogPage>

    suspend fun station(id: Long, vehicleId: Long?, location: UserLocation?): AppResult<CatalogStationDetail>
}

interface VehicleRepository {
    suspend fun vehicles(includeInactive: Boolean = false): AppResult<List<Vehicle>>

    suspend fun vehicle(id: Long): AppResult<Vehicle>

    suspend fun create(draft: VehicleDraft): AppResult<Vehicle>

    suspend fun update(id: Long, draft: VehicleDraft): AppResult<Vehicle>

    suspend fun deactivate(id: Long): AppResult<Unit>
}

interface UserPreferencesRepository {
    fun selectedCityId(): Long?

    fun setSelectedCityId(id: Long)

    fun primaryVehicleId(userId: Long): Long?

    fun setPrimaryVehicleId(userId: Long, vehicleId: Long?)
}
