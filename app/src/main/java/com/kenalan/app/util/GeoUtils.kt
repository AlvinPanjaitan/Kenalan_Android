package com.kenalan.app.util

import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPointData(
    val lat: Double,
    val lng: Double
)

object GeoUtils {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    /** Default campus center (BINUS Kemanggisan, Jakarta). */
    val CAMPUS_CENTER = GeoPointData(lat = -6.2017, lng = 106.7825)

    fun haversineMeters(a: GeoPointData?, b: GeoPointData?): Double? {
        if (a == null || b == null) return null
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)

        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val h = (sinLat * sinLat) + (sinLng * sinLng) * cos(lat1) * cos(lat2)
        return 2.0 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun distanceLabel(meters: Double?): String {
        if (meters == null || meters.isNaN()) return "jarak belum diketahui"
        if (meters < 15.0) return "tepat di sekitarmu"
        if (meters < 1000.0) {
            val rounded = ((meters / 5.0).roundToInt()) * 5
            return "± $rounded m dari kamu"
        }
        val km = String.format(Locale.US, "%.1f", meters / 1000.0)
        return "± $km km dari kamu"
    }

    fun bearingDegrees(a: GeoPointData?, b: GeoPointData?): Double? {
        if (a == null || b == null) return null
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        return Math.toDegrees(atan2(y, x))
    }

    fun compassLabel(degrees: Double?): String {
        if (degrees == null || degrees.isNaN()) return ""
        val directions = listOf(
            "Utara",
            "Timur Laut",
            "Timur",
            "Tenggara",
            "Selatan",
            "Barat Daya",
            "Barat",
            "Barat Laut"
        )
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val index = ((normalized / 45.0).roundToInt()) % directions.size
        return directions[index]
    }
}
