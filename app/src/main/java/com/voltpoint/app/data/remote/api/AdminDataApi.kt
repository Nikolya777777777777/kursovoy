package com.voltpoint.app.data.remote.api
import com.voltpoint.app.data.remote.dto.*
import retrofit2.http.*

interface AdminDataApi {
    @GET("api/admin/dashboard") suspend fun dashboard(): DashboardDto
    @GET("api/admin/analytics") suspend fun analytics(@Query("date_from") from: String, @Query("date_to") to: String,
        @Query("city_id") cityId: Long?, @Query("station_id") stationId: Long?): AnalyticsDto
    @GET("api/admin/users") suspend fun clients(@Query("search") search: String?, @Query("status") status: String, @Query("page") page: Int): ClientPageDto
    @GET("api/admin/users/{id}") suspend fun client(@Path("id") id: Long): ClientDto
    @PATCH("api/admin/users/{id}/status") suspend fun status(@Path("id") id: Long, @Body body: ClientStatusDto): ClientDto
    @GET("api/me/home") suspend fun home(@Query("city_id") cityId: Long, @Query("vehicle_id") vehicleId: Long?): HomeDto
}
