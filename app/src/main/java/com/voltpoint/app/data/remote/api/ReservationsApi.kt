package com.voltpoint.app.data.remote.api

import com.voltpoint.app.data.remote.dto.*
import retrofit2.http.*

interface ReservationsApi {
    @POST("api/charging/estimate") suspend fun estimate(@Body data: EstimateRequestDto): EstimateDto
    @POST("api/charging/availability") suspend fun availability(@Body data: AvailabilityRequestDto): AvailabilityDto
    @POST("api/reservations") suspend fun create(@Body data: ReservationCreateDto): ReservationDto
    @GET suspend fun reservations(
        @Url path: String, @Query("status") status: String?, @Query("station_id") stationId: Long?,
        @Query("date") date: String?, @Query("search") search: String?, @Query("page") page: Int,
    ): ReservationPageDto
    @GET suspend fun reservation(@Url path: String): ReservationDto
    @POST suspend fun cancel(@Url path: String, @Body data: CancelReservationDto): ReservationDto
}
