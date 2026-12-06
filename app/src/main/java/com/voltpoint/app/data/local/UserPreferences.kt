package com.voltpoint.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.voltpoint.app.domain.repository.UserPreferencesRepository

class UserPreferences(context: Context) : UserPreferencesRepository {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun selectedCityId(): Long? = prefs.getLong(KEY_CITY, NONE).takeIf { it != NONE }

    override fun setSelectedCityId(id: Long) = prefs.edit { putLong(KEY_CITY, id) }

    override fun primaryVehicleId(userId: Long): Long? =
        prefs.getLong(vehicleKey(userId), NONE).takeIf { it != NONE }

    override fun setPrimaryVehicleId(userId: Long, vehicleId: Long?) = prefs.edit {
        if (vehicleId == null) remove(vehicleKey(userId)) else putLong(vehicleKey(userId), vehicleId)
    }

    private fun vehicleKey(userId: Long) = "primary_vehicle_$userId"

    private companion object {
        const val FILE_NAME = "voltpoint_preferences"
        const val KEY_CITY = "selected_city_id"
        const val NONE = -1L
    }
}
