package com.voltpoint.app.data.remote.api

import com.voltpoint.app.data.remote.dto.CityDto
import com.voltpoint.app.data.remote.dto.PortCreateDto
import com.voltpoint.app.data.remote.dto.PortDto
import com.voltpoint.app.data.remote.dto.PortUpdateDto
import com.voltpoint.app.data.remote.dto.StationDetailDto
import com.voltpoint.app.data.remote.dto.StationPageDto
import com.voltpoint.app.data.remote.dto.StationStatusDto
import com.voltpoint.app.data.remote.dto.StationWriteDto
import com.voltpoint.app.data.remote.dto.TariffCreateDto
import com.voltpoint.app.data.remote.dto.TariffDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AdminStationsApi {
    @PublicEndpoint
    @GET("api/cities")
    suspend fun cities(): List<CityDto>

    @GET("api/admin/stations")
    suspend fun stations(
        @Query("search") search: String?,
        @Query("city_id") cityId: Long?,
        @Query("status") status: String,
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int,
    ): StationPageDto

    @POST("api/admin/stations")
    suspend fun createStation(@Body body: StationWriteDto): StationDetailDto

    @GET("api/admin/stations/{id}")
    suspend fun station(@Path("id") id: Long): StationDetailDto

    @PATCH("api/admin/stations/{id}")
    suspend fun updateStation(@Path("id") id: Long, @Body body: StationWriteDto): StationDetailDto

    @PATCH("api/admin/stations/{id}")
    suspend fun setStationStatus(@Path("id") id: Long, @Body body: StationStatusDto): StationDetailDto

    @POST("api/admin/stations/{id}/ports")
    suspend fun createPort(@Path("id") stationId: Long, @Body body: PortCreateDto): PortDto

    @POST("api/admin/stations/{id}/tariffs")
    suspend fun setStationTariff(@Path("id") stationId: Long, @Body body: TariffCreateDto): StationDetailDto

    @PATCH("api/admin/ports/{id}")
    suspend fun updatePort(@Path("id") portId: Long, @Body body: PortUpdateDto): PortDto

    @GET("api/admin/ports/{id}/tariffs")
    suspend fun portTariffs(@Path("id") portId: Long): List<TariffDto>

    @POST("api/admin/ports/{id}/tariffs")
    suspend fun setPortTariff(@Path("id") portId: Long, @Body body: TariffCreateDto): TariffDto
}
