package com.voltpoint.app.data.remote.api

import com.voltpoint.app.data.remote.dto.*
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface HistoryApi {
    @GET("api/sessions") suspend fun history(
        @Query("date_from") dateFrom: String, @Query("date_to") dateTo: String,
        @Query("vehicle_id") vehicleId: Long?, @Query("status") status: String?, @Query("page") page: Int,
    ): ChargingSessionPageDto
    @GET("api/me/statistics") suspend fun statistics(
        @Query("date_from") dateFrom: String, @Query("date_to") dateTo: String,
        @Query("vehicle_id") vehicleId: Long?, @Query("status") status: String?,
    ): StatisticsDto
    @GET("api/sessions/{id}/receipt") suspend fun receipt(@Path("id") id: Long): ReceiptDto
}
