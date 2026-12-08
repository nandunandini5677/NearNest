package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HouseEntity::class, AreaPackEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NearNestDatabase : RoomDatabase() {
    abstract fun nearNestDao(): NearNestDao

    companion object {
        @Volatile
        private var instance: NearNestDatabase? = null

        fun getInstance(context: Context): NearNestDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NearNestDatabase::class.java,
                    "nearnest_offline_cache.db"
                ).build().also { instance = it }
            }
        }
    }
}

object SeedOfflineCatalog {
    val initialAreaPacks = listOf(
        AreaPackEntity(
            id = "pack_oakridge",
            name = "Oakridge North",
            houseCount = 18,
            sizeMb = 14.2,
            isDownloaded = true,
            lastUpdatedLabel = "2h ago",
            sortOrder = 0
        ),
        AreaPackEntity(
            id = "pack_riverbend",
            name = "Riverbend District",
            houseCount = 11,
            sizeMb = 9.8,
            isDownloaded = true,
            lastUpdatedLabel = "1d ago",
            sortOrder = 1
        ),
        AreaPackEntity(
            id = "pack_cedar_creek",
            name = "Cedar Creek Valley",
            houseCount = 9,
            sizeMb = 9.8,
            isDownloaded = true,
            lastUpdatedLabel = "3d ago",
            sortOrder = 2
        ),
        AreaPackEntity(
            id = "pack_pinehurst",
            name = "Pinehurst Hills",
            houseCount = 14,
            sizeMb = 11.4,
            isDownloaded = false,
            lastUpdatedLabel = "",
            sortOrder = 3
        ),
        AreaPackEntity(
            id = "pack_harborview",
            name = "Harborview South",
            houseCount = 22,
            sizeMb = 16.5,
            isDownloaded = false,
            lastUpdatedLabel = "",
            sortOrder = 4
        )
    )

    val initialHouses = listOf(
        HouseEntity(
            id = "cedar",
            title = "Cedar Porch Cottage",
            monthlyRent = 1450,
            beds = 2,
            baths = 1,
            sqft = 840,
            areaName = "Oakridge North",
            latitude = 37.7781,
            longitude = -122.4162,
            distanceKm = 0.4,
            bearingLabel = "042° NE",
            directionShort = "NE",
            walkMinutes = 5,
            gpsAccuracyMeters = 4,
            imageKey = "cedar",
            amenitiesPipe = "Solar backup|Covered porch|Fenced yard|Well water filter",
            arrivalNote = "Quiet cedar-shingle cottage 200m from Alder Creek trailhead. Offline arrival note: enter via the side gate on Cedar Lane.",
            landlordName = "Elena Vance",
            landlordPhone = "+1 (555) 234-8910",
            mapXFraction = 0.708f,
            mapYFraction = 0.243f,
            routePointsEncoded = "0.389,0.625;0.389,0.393;0.708,0.393;0.708,0.243",
            routeStepsEncoded = "straight|Head north on Alder St|180 m;;turn_right|Turn right onto Cedar Lane|210 m;;pin_drop|Arrive at Cedar Porch Cottage|Pin",
            isSavedOffline = false,
            isQueuedListing = false,
            requiresPackId = null,
            createdAtMillis = 3000L
        ),
        HouseEntity(
            id = "maple",
            title = "Maple Lane Duplex",
            monthlyRent = 1820,
            beds = 3,
            baths = 2,
            sqft = 1260,
            areaName = "Oakridge North",
            latitude = 37.7714,
            longitude = -122.4310,
            distanceKm = 1.2,
            bearingLabel = "278° W",
            directionShort = "W",
            walkMinutes = 14,
            gpsAccuracyMeters = 4,
            imageKey = "maple",
            amenitiesPipe = "Private driveway|Heat pump|Maple courtyard|Storage shed",
            arrivalNote = "Sunlit two-story craftsman duplex on a quiet maple-lined block. Offline arrival note: lockbox is mounted inside the left porch column.",
            landlordName = "Marcus Holt",
            landlordPhone = "+1 (555) 412-7630",
            mapXFraction = 0.181f,
            mapYFraction = 0.393f,
            routePointsEncoded = "0.389,0.625;0.389,0.393;0.181,0.393",
            routeStepsEncoded = "straight|Head north on Alder St|420 m;;turn_left|Turn left onto Maple Ave|780 m;;pin_drop|Arrive at Maple Lane Duplex|Pin",
            isSavedOffline = false,
            isQueuedListing = false,
            requiresPackId = null,
            createdAtMillis = 2000L
        ),
        HouseEntity(
            id = "riverbend",
            title = "Riverbend Sunlit Bungalow",
            monthlyRent = 1590,
            beds = 2,
            baths = 2,
            sqft = 1040,
            areaName = "Riverbend District",
            latitude = 37.7632,
            longitude = -122.4045,
            distanceKm = 2.1,
            bearingLabel = "134° SE",
            directionShort = "SE",
            walkMinutes = 24,
            gpsAccuracyMeters = 4,
            imageKey = "riverbend",
            amenitiesPipe = "Rainwater cistern|Wood stove|Fenced garden|Bike shelter",
            arrivalNote = "Warm single-story bungalow overlooking the Riverbend greenbelt. Offline arrival note: follow the paved lane past the stone bridge.",
            landlordName = "Nadia Okafor",
            landlordPhone = "+1 (555) 689-1042",
            mapXFraction = 0.708f,
            mapYFraction = 0.804f,
            routePointsEncoded = "0.389,0.625;0.708,0.625;0.708,0.804",
            routeStepsEncoded = "turn_right|Head east on Creek Rd|1.3 km;;turn_right|Turn south onto Riverbend Way|800 m;;pin_drop|Arrive at Riverbend Bungalow|Pin",
            isSavedOffline = false,
            isQueuedListing = false,
            requiresPackId = null,
            createdAtMillis = 1000L
        ),
        // Unlocked when user downloads Pinehurst Hills area pack
        HouseEntity(
            id = "pinehurst_crest",
            title = "Pinehurst Crest Cabin",
            monthlyRent = 1680,
            beds = 2,
            baths = 1,
            sqft = 910,
            areaName = "Pinehurst Hills",
            latitude = 37.7845,
            longitude = -122.4264,
            distanceKm = 1.6,
            bearingLabel = "324° NW",
            directionShort = "NW",
            walkMinutes = 19,
            gpsAccuracyMeters = 5,
            imageKey = "pinehurst",
            amenitiesPipe = "Coastal ridge deck|Battery backup|Wood paneling|Starlink ready",
            arrivalNote = "Elevated modern timber cabin surrounded by evergreens. Offline arrival note: climb the gravel switchback beside milepost 3.",
            landlordName = "David Chen",
            landlordPhone = "+1 (555) 803-4421",
            mapXFraction = 0.250f,
            mapYFraction = 0.195f,
            routePointsEncoded = "0.389,0.625;0.389,0.393;0.250,0.393;0.250,0.195",
            routeStepsEncoded = "straight|Head north on Alder St|420 m;;turn_left|Follow Ridge Trail west|650 m;;turn_right|Climb Pinehurst Switchback|530 m;;pin_drop|Arrive at Pinehurst Crest Cabin|Pin",
            isSavedOffline = false,
            isQueuedListing = false,
            requiresPackId = "pack_pinehurst",
            createdAtMillis = 900L
        ),
        // Unlocked when user downloads Harborview South area pack
        HouseEntity(
            id = "harborview_terrace",
            title = "Harborview Bluff House",
            monthlyRent = 1940,
            beds = 3,
            baths = 2,
            sqft = 1320,
            areaName = "Harborview South",
            latitude = 37.7568,
            longitude = -122.4290,
            distanceKm = 2.6,
            bearingLabel = "212° SW",
            directionShort = "SW",
            walkMinutes = 31,
            gpsAccuracyMeters = 4,
            imageKey = "pinehurst",
            amenitiesPipe = "Bay overlook|Storm shutters|Solar water heater|Carport",
            arrivalNote = "Bright hillside rental overlooking the south harbor channel. Offline arrival note: take the cedar stairs beside 412 Bluff Rd.",
            landlordName = "Claire Morales",
            landlordPhone = "+1 (555) 917-3308",
            mapXFraction = 0.210f,
            mapYFraction = 0.815f,
            routePointsEncoded = "0.389,0.625;0.181,0.625;0.181,0.815;0.210,0.815",
            routeStepsEncoded = "turn_left|Head west on Creek Rd|1.1 km;;turn_left|Turn south onto Bluff Rd|1.5 km;;pin_drop|Arrive at Harborview Bluff House|Pin",
            isSavedOffline = false,
            isQueuedListing = false,
            requiresPackId = "pack_harborview",
            createdAtMillis = 800L
        ),
        // Initial locally queued landlord listing matching Stitch Landlord Mobile HTML
        HouseEntity(
            id = "birchwood_queued",
            title = "Birchwood Annex",
            monthlyRent = 1280,
            beds = 1,
            baths = 1,
            sqft = 620,
            areaName = "Oakridge North",
            latitude = 37.7741,
            longitude = -122.4215,
            distanceKm = 0.5,
            bearingLabel = "018° N",
            directionShort = "N",
            walkMinutes = 6,
            gpsAccuracyMeters = 3,
            imageKey = "cedar",
            amenitiesPipe = "Private entrance|Solar backup|Compact patio",
            arrivalNote = "Saved offline by landlord. Enter via the birch-lined alley behind 14 Alder St.",
            landlordName = "You (Local draft)",
            landlordPhone = "+1 (555) 100-0199",
            mapXFraction = 0.480f,
            mapYFraction = 0.490f,
            routePointsEncoded = "0.389,0.625;0.389,0.490;0.480,0.490",
            routeStepsEncoded = "straight|Head north on Alder St|290 m;;turn_right|Turn right into Birchwood Alley|210 m;;pin_drop|Arrive at Birchwood Annex|Pin",
            isSavedOffline = true,
            isQueuedListing = true,
            requiresPackId = null,
            createdAtMillis = 500L
        )
    )
}
