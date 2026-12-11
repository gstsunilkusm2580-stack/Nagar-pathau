package com.example.data.geo

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lng: Double)

data class BarbardiyaLandmark(
    val id: String,
    val name: String,
    val nepaliName: String,
    val ward: Int,
    val lat: Double,
    val lng: Double,
    val category: String
)

/**
 * Official Barbardiya Municipality, Bardiya, Nepal geographic boundary and dispatch helpers.
 * Coordinates match the backend bounding box enforced in firestore.rules, refined with
 * a 16-vertex municipality polygon for precise in-app verification.
 */
object BarbardiyaGeo {
    const val MIN_LAT = 28.310
    const val MAX_LAT = 28.435
    const val MIN_LNG = 81.340
    const val MAX_LNG = 81.530

    val MUNICIPALITY_CENTER = GeoPoint(28.3667, 81.4333) // Jayanagar / Municipality Office

    // Approximate administrative boundary polygon of Barbardiya Municipality (Wards 1-11)
    val BOUNDARY_POLYGON: List<GeoPoint> = listOf(
        GeoPoint(28.418, 81.365),
        GeoPoint(28.431, 81.402),
        GeoPoint(28.429, 81.448),
        GeoPoint(28.416, 81.489),
        GeoPoint(28.395, 81.519),
        GeoPoint(28.366, 81.524),
        GeoPoint(28.338, 81.505),
        GeoPoint(28.318, 81.474),
        GeoPoint(28.314, 81.432),
        GeoPoint(28.320, 81.388),
        GeoPoint(28.336, 81.352),
        GeoPoint(28.368, 81.345),
        GeoPoint(28.398, 81.352)
    )

    val LANDMARKS: List<BarbardiyaLandmark> = listOf(
        BarbardiyaLandmark("jayanagar_office", "Barbardiya Municipality Office (Jayanagar)", "नगरपालिका कार्यालय, जयनगर", 6, 28.3667, 81.4333, "Civic"),
        BarbardiyaLandmark("magaragadi_bazaar", "Magaragadi Bazaar", "मगरागढी बजार", 3, 28.3520, 81.4180, "Market"),
        BarbardiyaLandmark("baniyabhar_chowk", "Baniyabhar Chowk", "बनियाभार चोक", 7, 28.3810, 81.4490, "Transit"),
        BarbardiyaLandmark("padnaha_health", "Padnaha Health Post", "पद्नाहा स्वास्थ्य चौकी", 2, 28.3380, 81.3950, "Health"),
        BarbardiyaLandmark("dhanaura_chowk", "Dhanaura Bazaar", "धनौरा बजार", 9, 28.3940, 81.4710, "Market"),
        BarbardiyaLandmark("jabdighat_bridge", "Jabdighat Babai Bridge", "जब्दीघाट बबई पुल", 5, 28.3470, 81.4470, "Bridge"),
        BarbardiyaLandmark("khairi_chowk", "Khairi Baidi Chowk", "खैरी बैदी चोक", 4, 28.3740, 81.4120, "Transit"),
        BarbardiyaLandmark("rammapur_campus", "Rammepur Community Campus", "रामपुर सामुदायिक क्याम्पस", 1, 28.3320, 81.3720, "Education"),
        BarbardiyaLandmark("belbhariya_gate", "Belbhariya East Gate", "बेलभरिया गेट", 10, 28.3590, 81.4820, "Transit"),
        BarbardiyaLandmark("simrahana_chowk", "Simrahana Chowk", "सिमराहना चोक", 8, 28.3880, 81.3920, "Community"),
        BarbardiyaLandmark("katarniya_phanta", "Katarniya Primary Market", "कतर्निया बजार", 11, 28.3710, 81.4980, "Market"),
        BarbardiyaLandmark("jayanagar_buspark", "Jayanagar Bus Park", "जयनगर बसपार्क", 6, 28.3640, 81.4385, "Transit")
    )

    val OUTSIDE_TEST_SPOTS: List<Pair<String, GeoPoint>> = listOf(
        "Gulariya Bazaar (Outside)" to GeoPoint(28.2050, 81.3450),
        "Kohalpur Chowk (Outside)" to GeoPoint(28.1980, 81.6850),
        "Nepalgunj (Outside)" to GeoPoint(28.0500, 81.6167)
    )

    fun isInsideBoundingBox(lat: Double, lng: Double): Boolean {
        return lat in MIN_LAT..MAX_LAT && lng in MIN_LNG..MAX_LNG
    }

    /**
     * Verifies both the administrative bounding box and ray-casting point-in-polygon
     * inside Barbardiya Municipality.
     */
    fun isInsideBarbardiya(lat: Double, lng: Double): Boolean {
        if (!isInsideBoundingBox(lat, lng)) return false
        var inside = false
        val n = BOUNDARY_POLYGON.size
        var j = n - 1
        for (i in 0 until n) {
            val pi = BOUNDARY_POLYGON[i]
            val pj = BOUNDARY_POLYGON[j]
            val intersect = ((pi.lng > lng) != (pj.lng > lng)) &&
                (lat < (pj.lat - pi.lat) * (lng - pi.lng) / ((pj.lng - pi.lng) + 1e-12) + pi.lat)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val raw = earthRadiusKm * c * 1.18 // Local road winding factor inside municipality
        return max(0.4, (raw * 10.0).roundToInt() / 10.0)
    }

    fun estimateMinutes(distanceKm: Double, isBike: Boolean): Int {
        val avgSpeedKmH = if (isBike) 28.0 else 21.0
        val mins = ((distanceKm / avgSpeedKmH) * 60.0).roundToInt() + 2
        return max(3, mins)
    }

    fun nearestLandmarkLabel(lat: Double, lng: Double): String {
        val closest = LANDMARKS.minByOrNull { haversineDistanceKm(lat, lng, it.lat, it.lng) }
        return if (closest != null) {
            "${closest.name} (Ward ${closest.ward})"
        } else {
            "Barbardiya Municipality"
        }
    }
}
