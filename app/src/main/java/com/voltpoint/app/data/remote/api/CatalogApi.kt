package com.voltpoint.app.data.remote.api

import com.voltpoint.app.data.remote.dto.CatalogPageDto
import com.voltpoint.app.data.remote.dto.CatalogStationDetailDto
import com.voltpoint.app.data.remote.dto.CityDto
import com.voltpoint.app.data.remote.dto.VehicleDto
import com.voltpoint.app.data.remote.dto.VehicleWriteDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CatalogApi {
    @PublicEndpoint
    @GET("api/cities")
    suspend fun cities(): List<CityDto>

    @GET("api/stations")
    suspend fun stations(
        @Query("city_id") cityId: Long?,
        @Query("search") search: String?,
        @Query("connector_type") connectorType: String?,
        @Query("min_power_kw") minPowerKw: String?,
        @Query("max_price") maxPrice: String?,
        @Query("available_only") availableOnly: Boolean,
        @Query("vehicle_id") vehicleId: Long?,
        @Query("lat") lat: String?,
        @Query("lon") lon: String?,
        @Query("sort") sort: String,
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int,
    ): CatalogPageDto

    @GET("api/stations/{id}")
    suspend fun station(
        @Path("id") id: Long,
        @Query("vehicle_id") vehicleId: Long?,
        @Query("lat") lat: String?,
        @Query("lon") lon: String?,
    ): CatalogStationDetailDto
}

interface VehicleApi {
    @GET("api/vehicles")
    suspend fun vehicles(@Query("include_inactive") includeInactive: Boolean): List<VehicleDto>

    @GET("api/vehicles/{id}")
    suspend fun vehicle(@Path("id") id: Long): VehicleDto

    @POST("api/vehicles")
    suspend fun create(@Body body: VehicleWriteDto): VehicleDto

    @PATCH("api/vehicles/{id}")
    suspend fun update(@Path("id") id: Long, @Body body: VehicleWriteDto): VehicleDto

    @DELETE("api/vehicles/{id}")
    suspend fun deactivate(@Path("id") id: Long)
}
