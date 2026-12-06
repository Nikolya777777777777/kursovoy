package com.voltpoint.app.data.remote.api

import com.voltpoint.app.data.remote.dto.*
import retrofit2.http.*

interface ChargingApi {
    @GET("api/reservations/{id}/start-preview") suspend fun preview(@Path("id") id: Long): StartPreviewDto
    @POST("api/reservations/{id}/start") suspend fun start(@Path("id") id: Long, @Body body: StartSessionDto): ChargingSessionDto
    @GET("api/sessions/active") suspend fun active(): ChargingSessionDto?
    @GET suspend fun session(@Url path: String): ChargingSessionDto
    @POST("api/sessions/{id}/stop") suspend fun stop(@Path("id") id: Long): ChargingSessionDto
    @POST("api/admin/sessions/{id}/terminate") suspend fun terminate(@Path("id") id: Long, @Body body: TerminateSessionDto): ChargingSessionDto
    @GET("api/admin/sessions") suspend fun sessions(
        @Query("status") status: String?, @Query("station_id") stationId: Long?, @Query("date") date: String?,
        @Query("search") search: String?, @Query("page") page: Int,
    ): ChargingSessionPageDto
}
