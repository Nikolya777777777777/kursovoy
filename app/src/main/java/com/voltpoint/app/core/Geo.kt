package com.voltpoint.app.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.voltpoint.app.domain.model.City
import com.voltpoint.app.domain.model.UserLocation
import java.math.BigDecimal
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    private const val EARTH_RADIUS_KM = 6371.0

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dp = p2 - p1
        val dl = Math.toRadians(lon2 - lon1)
        val a = sin(dp / 2).pow(2) + cos(p1) * cos(p2) * sin(dl / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    fun nearestCity(cities: List<City>, location: UserLocation): Pair<City, Double>? = cities
        .map { it to distanceKm(location.latitude, location.longitude, it.latitude.toDouble(), it.longitude.toDouble()) }
        .minByOrNull { it.second }

    fun formatDistance(km: Double): String =
        if (km < 1) "≈ ${(km * 1000).toInt()} м" else "≈ ${"%.1f".format(km).replace('.', ',')} км"

    fun openRoute(context: Context, latitude: BigDecimal, longitude: BigDecimal, label: String): Boolean {
        val lat = latitude.toPlainString()
        val lon = longitude.toPlainString()
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})"))
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=17/$lat/$lon"),
        )
        for (intent in listOf(geo, web)) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: ActivityNotFoundException) {

            }
        }
        return false
    }
}
