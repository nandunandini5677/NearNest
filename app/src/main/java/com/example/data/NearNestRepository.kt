package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class NearNestRepository(private val dao: NearNestDao) {
    val allHouses: Flow<List<HouseEntity>> = dao.observeAllHouses()
    val areaPacks: Flow<List<AreaPackEntity>> = dao.observeAreaPacks()

    fun observeHouse(id: String): Flow<HouseEntity?> = dao.observeHouseById(id)

    suspend fun ensureSeeded() {
        if (dao.getAreaPackCount() == 0) {
            dao.insertAreaPacks(SeedOfflineCatalog.initialAreaPacks)
        }
        if (dao.getHouseCount() == 0) {
            dao.insertHouses(SeedOfflineCatalog.initialHouses)
        }
    }

    suspend fun toggleHouseBookmark(houseId: String, currentlySaved: Boolean) {
        dao.setHouseSavedOffline(houseId, !currentlySaved)
    }

    suspend fun setAreaPackDownloaded(packId: String, downloaded: Boolean) {
        val label = if (downloaded) "Just now" else ""
        dao.updatePackDownloadState(packId, downloaded, label)
    }

    suspend fun markAreaPackUpdated(packId: String) {
        dao.touchPackUpdated(packId, "Just now")
    }

    suspend fun saveQueuedLandlordListing(
        title: String,
        monthlyRent: Int,
        beds: Int,
        baths: Int,
        areaName: String,
        latitude: Double,
        longitude: Double,
        pinXFraction: Float,
        pinYFraction: Float,
        accuracyMeters: Int,
        arrivalNotes: String
    ): HouseEntity {
        val originLat = 37.7720
        val originLon = -122.4200
        val distanceKm = calculateDistanceKm(originLat, originLon, latitude, longitude)
            .coerceIn(0.2, 9.9)
        val bearingDeg = calculateBearingDegrees(originLat, originLon, latitude, longitude)
        val direction = cardinalDirection(bearingDeg)
        val walkMinutes = (distanceKm * 12.0).roundToInt().coerceAtLeast(3)

        val mapX = pinXFraction.coerceIn(0.14f, 0.84f)
        val mapY = pinYFraction.coerceIn(0.18f, 0.82f)
        val routePoints = String.format(
            Locale.US,
            "0.389,0.625;0.389,%.3f;%.3f,%.3f",
            mapY,
            mapX,
            mapY
        )

        val leg1Meters = (distanceKm * 550).roundToInt().coerceAtLeast(80)
        val leg2Meters = (distanceKm * 450).roundToInt().coerceAtLeast(60)
        val turnDir = if (mapX >= 0.389f) "turn_right" else "turn_left"
        val turnWord = if (mapX >= 0.389f) "right" else "left"
        val streetHeading = if (mapY <= 0.625f) "north" else "south"

        val steps = "straight|Head $streetHeading on Alder St|$leg1Meters m;;" +
            "$turnDir|Turn $turnWord toward $title|$leg2Meters m;;" +
            "pin_drop|Arrive at $title|Pin"

        val notesClean = arrivalNotes.trim().ifEmpty {
            "Saved offline with GPS pin lock. No additional arrival note provided."
        }

        val entity = HouseEntity(
            id = "queued_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            monthlyRent = monthlyRent,
            beds = beds,
            baths = baths,
            sqft = when (beds) {
                1 -> 580
                2 -> 860
                3 -> 1210
                else -> 1520
            },
            areaName = areaName,
            latitude = latitude,
            longitude = longitude,
            distanceKm = (distanceKm * 10.0).roundToInt() / 10.0,
            bearingLabel = String.format(Locale.US, "%03d° %s", bearingDeg, direction),
            directionShort = direction,
            walkMinutes = walkMinutes,
            gpsAccuracyMeters = accuracyMeters,
            imageKey = "pinehurst",
            amenitiesPipe = "Offline pin|Local draft|Solar backup",
            arrivalNote = notesClean,
            landlordName = "You (Local draft)",
            landlordPhone = "+1 (555) 100-0199",
            mapXFraction = mapX,
            mapYFraction = mapY,
            routePointsEncoded = routePoints,
            routeStepsEncoded = steps,
            isSavedOffline = true,
            isQueuedListing = true,
            requiresPackId = null,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.insertHouse(entity)
        return entity
    }

    suspend fun removeQueuedListing(id: String) {
        dao.deleteHouseById(id)
    }

    companion object {
        fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return earthRadiusKm * c
        }

        fun calculateBearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val deltaLambda = Math.toRadians(lon2 - lon1)
            val y = sin(deltaLambda) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
            val theta = Math.toDegrees(atan2(y, x))
            return ((theta + 360.0) % 360.0).roundToInt() % 360
        }

        fun cardinalDirection(degrees: Int): String {
            val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = ((degrees + 22.5) / 45.0).toInt() % 8
            return dirs[abs(index)]
        }

        fun formatCoords(lat: Double, lon: Double): String {
            val latDir = if (lat >= 0) "N" else "S"
            val lonDir = if (lon >= 0) "E" else "W"
            return String.format(
                Locale.US,
                "%.4f° %s, %.4f° %s",
                abs(lat),
                latDir,
                abs(lon),
                lonDir
            )
        }
    }
}
