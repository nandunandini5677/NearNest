package com.example.data

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@Entity(tableName = "houses")
data class HouseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val monthlyRent: Int,
    val beds: Int,
    val baths: Int,
    val sqft: Int,
    val areaName: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val bearingLabel: String,
    val directionShort: String,
    val walkMinutes: Int,
    val gpsAccuracyMeters: Int,
    val imageKey: String,
    val amenitiesPipe: String,
    val arrivalNote: String,
    val landlordName: String,
    val landlordPhone: String,
    val mapXFraction: Float,
    val mapYFraction: Float,
    val routePointsEncoded: String,
    val routeStepsEncoded: String,
    val isSavedOffline: Boolean = false,
    val isQueuedListing: Boolean = false,
    val requiresPackId: String? = null,
    val createdAtMillis: Long = 0L
) {
    val formattedRent: String
        get() = "$" + NumberFormat.getIntegerInstance(Locale.US).format(monthlyRent)

    val formattedRentPerMonth: String
        get() = "$formattedRent/mo"

    val formattedCoords: String
        get() {
            val latDir = if (latitude >= 0) "N" else "S"
            val lonDir = if (longitude >= 0) "E" else "W"
            return String.format(
                Locale.US,
                "%.4f° %s, %.4f° %s",
                abs(latitude),
                latDir,
                abs(longitude),
                lonDir
            )
        }

    val formattedDistance: String
        get() = String.format(Locale.US, "%.1f km %s", distanceKm, directionShort)

    val formattedDistanceWithWalk: String
        get() = "$formattedDistance · $walkMinutes min walk"

    val compactSpecs: String
        get() = "$beds bed · $baths bath · $areaName"

    val detailSpecs: String
        get() {
            val sqftFormatted = NumberFormat.getIntegerInstance(Locale.US).format(sqft)
            return "$beds bed · $baths bath · $sqftFormatted sq ft · $areaName"
        }

    val amenities: List<String>
        get() = amenitiesPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }

    val routePoints: List<Pair<Float, Float>>
        get() = routePointsEncoded.split(";").mapNotNull { segment ->
            val parts = segment.split(",")
            if (parts.size == 2) {
                val x = parts[0].toFloatOrNull()
                val y = parts[1].toFloatOrNull()
                if (x != null && y != null) x to y else null
            } else {
                null
            }
        }

    val routeSteps: List<RouteStep>
        get() = routeStepsEncoded.split(";;").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 3) {
                RouteStep(
                    iconType = RouteIconType.fromKey(parts[0]),
                    instruction = parts[1],
                    distanceLabel = parts[2]
                )
            } else {
                null
            }
        }

    @get:DrawableRes
    val drawableRes: Int
        get() = when (imageKey) {
            "cedar" -> R.drawable.img_cedar_cottage_1796751964533
            "maple" -> R.drawable.img_maple_duplex_1796751965842
            "riverbend" -> R.drawable.img_riverbend_bungalow_1796751966643
            else -> R.drawable.img_pinehurst_cabin_1796751967305
        }
}

enum class RouteIconType {
    STRAIGHT,
    TURN_RIGHT,
    TURN_LEFT,
    PIN_DROP;

    companion object {
        fun fromKey(key: String): RouteIconType = when (key.lowercase(Locale.US)) {
            "turn_right" -> TURN_RIGHT
            "turn_left" -> TURN_LEFT
            "pin_drop" -> PIN_DROP
            else -> STRAIGHT
        }
    }
}

data class RouteStep(
    val iconType: RouteIconType,
    val instruction: String,
    val distanceLabel: String
)

@Entity(tableName = "area_packs")
data class AreaPackEntity(
    @PrimaryKey val id: String,
    val name: String,
    val houseCount: Int,
    val sizeMb: Double,
    val isDownloaded: Boolean,
    val lastUpdatedLabel: String,
    val sortOrder: Int
)
