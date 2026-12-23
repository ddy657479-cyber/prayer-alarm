package com.example.prayer

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager

data class ResolvedCoordinates(
    val latitude: Double,
    val longitude: Double,
    val nearestCityName: String,
    val countryName: String,
    val suggestedMethod: CalculationMethod
)

object LocationHelper {

    @SuppressLint("MissingPermission")
    fun getLastKnownLocation(context: Context): ResolvedCoordinates? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }

        val resolved = best ?: return null
        val nearest = OFFLINE_CITIES_CATALOG.minByOrNull { city ->
            val dLat = city.latitude - resolved.latitude
            val dLon = city.longitude - resolved.longitude
            dLat * dLat + dLon * dLon
        }
        return ResolvedCoordinates(
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            nearestCityName = nearest?.let { "${it.nameArabic} (GPS)" } ?: "موقع GPS",
            countryName = nearest?.countryArabic ?: "",
            suggestedMethod = nearest?.suggestedMethod ?: CalculationMethod.UMM_AL_QURA
        )
    }
}
