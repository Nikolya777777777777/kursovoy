package com.voltpoint.app.data.remote.api

import com.voltpoint.app.data.remote.dto.ChangePasswordRequestDto
import com.voltpoint.app.data.remote.dto.LoginRequestDto
import com.voltpoint.app.data.remote.dto.ProfileUpdateDto
import com.voltpoint.app.data.remote.dto.RegisterRequestDto
import com.voltpoint.app.data.remote.dto.TokenResponseDto
import com.voltpoint.app.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface AuthApi {
    @PublicEndpoint
    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequestDto): TokenResponseDto

    @PublicEndpoint
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequestDto): TokenResponseDto

    @GET("api/auth/me")
    suspend fun me(): UserDto

    @PATCH("api/auth/me")
    suspend fun updateMe(@Body body: ProfileUpdateDto): UserDto

    @POST("api/auth/change-password")
    suspend fun changePassword(@Body body: ChangePasswordRequestDto): TokenResponseDto
}
