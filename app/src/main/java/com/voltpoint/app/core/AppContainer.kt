package com.voltpoint.app.core

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.voltpoint.app.data.local.KeystoreTokenCipher
import com.voltpoint.app.data.local.SessionManager
import com.voltpoint.app.data.local.SessionStorage
import com.voltpoint.app.data.local.SharedPreferencesStore
import com.voltpoint.app.data.remote.HttpClientFactory
import com.voltpoint.app.core.location.LocationProvider
import com.voltpoint.app.data.local.UserPreferences
import com.voltpoint.app.data.remote.api.AdminStationsApi
import com.voltpoint.app.data.remote.api.AuthApi
import com.voltpoint.app.data.remote.api.CatalogApi
import com.voltpoint.app.data.remote.api.VehicleApi
import com.voltpoint.app.data.repository.AdminStationRepositoryImpl
import com.voltpoint.app.data.repository.AuthRepositoryImpl
import com.voltpoint.app.data.repository.CatalogRepositoryImpl
import com.voltpoint.app.data.repository.VehicleRepositoryImpl
import com.voltpoint.app.domain.repository.AdminStationRepository
import com.voltpoint.app.domain.repository.AuthRepository
import com.voltpoint.app.domain.repository.CatalogRepository
import com.voltpoint.app.domain.repository.UserPreferencesRepository
import com.voltpoint.app.domain.repository.VehicleRepository

class AppContainer(context: Context) {
    private val sessionManager = SessionManager(
        SessionStorage(SharedPreferencesStore(context), KeystoreTokenCipher())
    )
    private val okHttpClient = HttpClientFactory.createOkHttpClient(sessionManager)
    private val retrofit = HttpClientFactory.createRetrofit(AppConfig.apiBaseUrl, okHttpClient)

    val authRepository: AuthRepository = AuthRepositoryImpl(
        api = retrofit.create(AuthApi::class.java),
        sessionManager = sessionManager,
    )

    val adminStationRepository: AdminStationRepository =
        AdminStationRepositoryImpl(retrofit.create(AdminStationsApi::class.java))

    val catalogRepository: CatalogRepository = CatalogRepositoryImpl(retrofit.create(CatalogApi::class.java))

    val vehicleRepository: VehicleRepository = VehicleRepositoryImpl(retrofit.create(VehicleApi::class.java))

    val reservationRepository: com.voltpoint.app.domain.repository.ReservationRepository =
        com.voltpoint.app.data.repository.ReservationRepositoryImpl(retrofit.create(com.voltpoint.app.data.remote.api.ReservationsApi::class.java))

    val chargingRepository: com.voltpoint.app.domain.repository.ChargingRepository =
        com.voltpoint.app.data.repository.ChargingRepositoryImpl(retrofit.create(com.voltpoint.app.data.remote.api.ChargingApi::class.java))

    val historyRepository: com.voltpoint.app.domain.repository.HistoryRepository =
        com.voltpoint.app.data.repository.HistoryRepositoryImpl(retrofit.create(com.voltpoint.app.data.remote.api.HistoryApi::class.java))

    val adminDataRepository: com.voltpoint.app.domain.repository.AdminDataRepository =
        com.voltpoint.app.data.repository.AdminDataRepositoryImpl(retrofit.create(com.voltpoint.app.data.remote.api.AdminDataApi::class.java))

    val userPreferences: UserPreferencesRepository = UserPreferences(context)

    val locationProvider = LocationProvider(context)
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer не надано: перевірте MainActivity")
}
