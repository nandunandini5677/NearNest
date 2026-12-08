package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AreaPackEntity
import com.example.data.GpsReading
import com.example.data.HouseEntity
import com.example.data.NearNestDatabase
import com.example.data.NearNestRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UserRole {
    RENTER,
    LANDLORD
}

enum class HouseSortOption {
    DISTANCE,
    PRICE_LOW,
    PRICE_HIGH,
    BEDROOMS
}

data class LandlordFormState(
    val title: String = "Alder Grove Studio",
    val rentText: String = "1,350",
    val bedroomOption: String = "2 bed · 1 bath",
    val arrivalNotes: String = "Side gate on Alder St, solar backup",
    val pinXFraction: Float = 0.50f,
    val pinYFraction: Float = 0.50f,
    val latitude: Double = 37.7758,
    val longitude: Double = -122.4188,
    val areaName: String = "Oakridge North",
    val gpsAccuracyMeters: Int = 3,
    val titleError: Boolean = false,
    val rentError: Boolean = false
)

data class NearNestUiState(
    val role: UserRole = UserRole.RENTER,
    val searchQuery: String = "",
    val selectedAreaFilter: String = AREA_ALL,
    val savedOnlyFilter: Boolean = false,
    val sortOption: HouseSortOption = HouseSortOption.DISTANCE,
    val availableAreaChips: List<String> = listOf("Oakridge North", "Riverbend District"),
    val allCachedHouses: List<HouseEntity> = emptyList(),
    val filteredHouses: List<HouseEntity> = emptyList(),
    val mapHouses: List<HouseEntity> = emptyList(),
    val trackedHouse: HouseEntity? = null,
    val gpsAccuracyMeters: Int = 4,
    val packSearchQuery: String = "",
    val downloadedPacks: List<AreaPackEntity> = emptyList(),
    val availablePacks: List<AreaPackEntity> = emptyList(),
    val totalUsedMb: Double = 33.8,
    val totalCachedHouseCount: Int = 38,
    val mapPackSummaryName: String = "Oakridge & Riverbend",
    val mapPackSummaryMb: String = "24.0",
    val activePackOperations: Set<String> = emptySet(),
    val queuedListings: List<HouseEntity> = emptyList(),
    val landlordForm: LandlordFormState = LandlordFormState()
) {
    companion object {
        const val AREA_ALL = "all"
        const val STORAGE_CAPACITY_MB = 250.0
        val BEDROOM_OPTIONS = listOf(
            "1 bed · 1 bath",
            "2 bed · 1 bath",
            "3 bed · 2 bath",
            "4 bed · 2 bath"
        )
    }
}

private data class FilterInputs(
    val role: UserRole,
    val searchQuery: String,
    val selectedArea: String,
    val savedOnly: Boolean,
    val sortOption: HouseSortOption,
    val trackedHouseId: String,
    val gpsAccuracy: Int,
    val packSearch: String,
    val busyPacks: Set<String>,
    val landlordForm: LandlordFormState
)

private data class PrimaryFilterInputs(
    val role: UserRole,
    val searchQuery: String,
    val selectedArea: String,
    val savedOnly: Boolean,
    val sortOption: HouseSortOption
)

private data class SecondaryFilterInputs(
    val trackedHouseId: String,
    val gpsAccuracy: Int,
    val packSearch: String,
    val busyPacks: Set<String>,
    val landlordForm: LandlordFormState
)

class NearNestViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NearNestRepository(
        NearNestDatabase.getInstance(application).nearNestDao()
    )

    private val roleFlow = MutableStateFlow(UserRole.RENTER)
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedAreaFlow = MutableStateFlow(NearNestUiState.AREA_ALL)
    private val savedOnlyFlow = MutableStateFlow(false)
    private val sortOptionFlow = MutableStateFlow(HouseSortOption.DISTANCE)
    private val trackedHouseIdFlow = MutableStateFlow("cedar")
    private val gpsAccuracyFlow = MutableStateFlow(4)
    private val packSearchFlow = MutableStateFlow("")
    private val busyPacksFlow = MutableStateFlow<Set<String>>(emptySet())
    private val landlordFormFlow = MutableStateFlow(LandlordFormState())

    private val primaryInputsFlow = combine(
        roleFlow,
        searchQueryFlow,
        selectedAreaFlow,
        savedOnlyFlow,
        sortOptionFlow
    ) { role, query, area, savedOnly, sort ->
        PrimaryFilterInputs(role, query, area, savedOnly, sort)
    }

    private val secondaryInputsFlow = combine(
        trackedHouseIdFlow,
        gpsAccuracyFlow,
        packSearchFlow,
        busyPacksFlow,
        landlordFormFlow
    ) { trackedId, acc, packQuery, busy, form ->
        SecondaryFilterInputs(trackedId, acc, packQuery, busy, form)
    }

    private val filterInputsFlow = combine(
        primaryInputsFlow,
        secondaryInputsFlow
    ) { primary, secondary ->
        FilterInputs(
            role = primary.role,
            searchQuery = primary.searchQuery,
            selectedArea = primary.selectedArea,
            savedOnly = primary.savedOnly,
            sortOption = primary.sortOption,
            trackedHouseId = secondary.trackedHouseId,
            gpsAccuracy = secondary.gpsAccuracy,
            packSearch = secondary.packSearch,
            busyPacks = secondary.busyPacks,
            landlordForm = secondary.landlordForm
        )
    }

    val uiState: StateFlow<NearNestUiState> = combine(
        repository.allHouses,
        repository.areaPacks,
        filterInputsFlow
    ) { houses, packs, inputs ->
        val downloadedPackIds = packs.filter { it.isDownloaded }.map { it.id }.toSet()

        val allCached = houses.filter { house ->
            !house.isQueuedListing &&
                (house.requiresPackId == null || house.requiresPackId in downloadedPackIds)
        }
        val queued = houses.filter { it.isQueuedListing }

        val areaChips = allCached.map { it.areaName }.distinct()
        val effectiveArea = if (inputs.selectedArea == NearNestUiState.AREA_ALL || inputs.selectedArea in areaChips) {
            inputs.selectedArea
        } else {
            NearNestUiState.AREA_ALL
        }

        val queryLower = inputs.searchQuery.trim().lowercase()
        val filtered = allCached.filter { house ->
            val matchesArea = effectiveArea == NearNestUiState.AREA_ALL || house.areaName == effectiveArea
            val matchesSaved = !inputs.savedOnly || house.isSavedOffline
            val matchesQuery = queryLower.isEmpty() ||
                house.title.lowercase().contains(queryLower) ||
                house.areaName.lowercase().contains(queryLower) ||
                house.formattedCoords.lowercase().contains(queryLower) ||
                house.arrivalNote.lowercase().contains(queryLower) ||
                house.formattedRentPerMonth.lowercase().contains(queryLower)
            matchesArea && matchesSaved && matchesQuery
        }.let { list ->
            when (inputs.sortOption) {
                HouseSortOption.DISTANCE -> list.sortedBy { it.distanceKm }
                HouseSortOption.PRICE_LOW -> list.sortedBy { it.monthlyRent }
                HouseSortOption.PRICE_HIGH -> list.sortedByDescending { it.monthlyRent }
                HouseSortOption.BEDROOMS -> list.sortedByDescending { it.beds }
            }
        }

        val allTrackable = allCached + queued
        val tracked = allTrackable.find { it.id == inputs.trackedHouseId } ?: allCached.firstOrNull()
        val mapHouses = if (tracked != null && tracked.isQueuedListing) {
            allCached + tracked
        } else {
            allCached
        }

        val downloadedAll = packs.filter { it.isDownloaded }
        val availableAll = packs.filter { !it.isDownloaded }
        val totalUsedMb = downloadedAll.sumOf { it.sizeMb }
        val totalCachedCount = downloadedAll.sumOf { it.houseCount } + queued.size - 1
        val safeTotalCachedCount = totalCachedCount.coerceAtLeast(downloadedAll.sumOf { it.houseCount })

        val packQuery = inputs.packSearch.trim().lowercase()
        val filteredDownloaded = if (packQuery.isEmpty()) {
            downloadedAll
        } else {
            downloadedAll.filter { it.name.lowercase().contains(packQuery) }
        }
        val filteredAvailable = if (packQuery.isEmpty()) {
            availableAll
        } else {
            availableAll.filter { it.name.lowercase().contains(packQuery) }
        }

        val mapPackNames = downloadedAll
            .filter { it.id != "pack_cedar_creek" }
            .map { it.name.substringBefore(" ") }
        val summaryName = when {
            mapPackNames.isEmpty() -> "No active pack"
            mapPackNames.size <= 2 -> mapPackNames.joinToString(" & ")
            else -> "${mapPackNames.take(2).joinToString(", ")} +${mapPackNames.size - 2}"
        }
        val summaryMb = String.format(
            java.util.Locale.US,
            "%.1f",
            downloadedAll.filter { it.id != "pack_cedar_creek" }.sumOf { it.sizeMb }
        )

        NearNestUiState(
            role = inputs.role,
            searchQuery = inputs.searchQuery,
            selectedAreaFilter = effectiveArea,
            savedOnlyFilter = inputs.savedOnly,
            sortOption = inputs.sortOption,
            availableAreaChips = areaChips,
            allCachedHouses = allCached,
            filteredHouses = filtered,
            mapHouses = mapHouses,
            trackedHouse = tracked,
            gpsAccuracyMeters = inputs.gpsAccuracy,
            packSearchQuery = inputs.packSearch,
            downloadedPacks = filteredDownloaded,
            availablePacks = filteredAvailable,
            totalUsedMb = totalUsedMb,
            totalCachedHouseCount = safeTotalCachedCount,
            mapPackSummaryName = summaryName,
            mapPackSummaryMb = summaryMb,
            activePackOperations = inputs.busyPacks,
            queuedListings = queued,
            landlordForm = inputs.landlordForm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NearNestUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun toggleRole() {
        roleFlow.update { if (it == UserRole.RENTER) UserRole.LANDLORD else UserRole.RENTER }
    }

    fun setRole(role: UserRole) {
        roleFlow.value = role
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun selectAreaFilter(area: String) {
        selectedAreaFlow.value = area
    }

    fun setSavedOnlyFilter(savedOnly: Boolean) {
        savedOnlyFlow.value = savedOnly
    }

    fun setSortOption(option: HouseSortOption) {
        sortOptionFlow.value = option
    }

    fun resetFilters() {
        searchQueryFlow.value = ""
        selectedAreaFlow.value = NearNestUiState.AREA_ALL
        savedOnlyFlow.value = false
        sortOptionFlow.value = HouseSortOption.DISTANCE
    }

    fun selectTrackedHouse(houseId: String) {
        trackedHouseIdFlow.value = houseId
    }

    fun toggleBookmark(house: HouseEntity) {
        viewModelScope.launch {
            repository.toggleHouseBookmark(house.id, house.isSavedOffline)
        }
    }

    fun updatePackSearch(query: String) {
        packSearchFlow.value = query
    }

    fun downloadAreaPack(packId: String) {
        if (packId in busyPacksFlow.value) return
        viewModelScope.launch {
            busyPacksFlow.update { it + packId }
            delay(550L)
            repository.setAreaPackDownloaded(packId, true)
            busyPacksFlow.update { it - packId }
        }
    }

    fun updateAreaPack(packId: String) {
        if (packId in busyPacksFlow.value) return
        viewModelScope.launch {
            busyPacksFlow.update { it + packId }
            delay(450L)
            repository.markAreaPackUpdated(packId)
            busyPacksFlow.update { it - packId }
        }
    }

    fun removeAreaPack(packId: String) {
        viewModelScope.launch {
            repository.setAreaPackDownloaded(packId, false)
        }
    }

    fun applyMapGpsReading(reading: GpsReading) {
        gpsAccuracyFlow.value = reading.accuracyMeters
    }

    fun updateLandlordPinOnGrid(xFraction: Float, yFraction: Float) {
        val clampedX = xFraction.coerceIn(0.06f, 0.94f)
        val clampedY = yFraction.coerceIn(0.08f, 0.92f)
        val lat = 37.7670 + (1.0 - clampedY) * 0.0176
        val lon = -122.4368 + clampedX * 0.0360
        val area = inferAreaName(clampedX, clampedY)
        landlordFormFlow.update {
            it.copy(
                pinXFraction = clampedX,
                pinYFraction = clampedY,
                latitude = lat,
                longitude = lon,
                areaName = area
            )
        }
    }

    fun applyLandlordGpsReading(reading: GpsReading) {
        gpsAccuracyFlow.value = reading.accuracyMeters
        val xFrac = ((reading.longitude - (-122.4368)) / 0.0360).toFloat().coerceIn(0.15f, 0.85f)
        val yFrac = (1.0 - (reading.latitude - 37.7670) / 0.0176).toFloat().coerceIn(0.15f, 0.85f)
        landlordFormFlow.update {
            it.copy(
                latitude = reading.latitude,
                longitude = reading.longitude,
                pinXFraction = xFrac,
                pinYFraction = yFrac,
                gpsAccuracyMeters = reading.accuracyMeters,
                areaName = inferAreaName(xFrac, yFrac)
            )
        }
    }

    fun updateLandlordTitle(value: String) {
        landlordFormFlow.update { it.copy(title = value, titleError = false) }
    }

    fun updateLandlordRent(value: String) {
        landlordFormFlow.update { it.copy(rentText = value, rentError = false) }
    }

    fun updateLandlordBedrooms(option: String) {
        landlordFormFlow.update { it.copy(bedroomOption = option) }
    }

    fun updateLandlordNotes(value: String) {
        landlordFormFlow.update { it.copy(arrivalNotes = value) }
    }

    fun saveLandlordHouseOffline(onSaved: (HouseEntity) -> Unit) {
        val form = landlordFormFlow.value
        val cleanTitle = form.title.trim()
        val parsedRent = form.rentText.replace(",", "").replace("$", "").trim().toIntOrNull()

        val titleInvalid = cleanTitle.isEmpty()
        val rentInvalid = parsedRent == null || parsedRent <= 0
        if (titleInvalid || rentInvalid) {
            landlordFormFlow.update { it.copy(titleError = titleInvalid, rentError = rentInvalid) }
            return
        }

        val (beds, baths) = parseBedsBaths(form.bedroomOption)
        viewModelScope.launch {
            val saved = repository.saveQueuedLandlordListing(
                title = cleanTitle,
                monthlyRent = parsedRent!!,
                beds = beds,
                baths = baths,
                areaName = form.areaName,
                latitude = form.latitude,
                longitude = form.longitude,
                pinXFraction = form.pinXFraction,
                pinYFraction = form.pinYFraction,
                accuracyMeters = form.gpsAccuracyMeters,
                arrivalNotes = form.arrivalNotes
            )
            landlordFormFlow.update {
                it.copy(
                    title = "",
                    rentText = "",
                    arrivalNotes = "",
                    titleError = false,
                    rentError = false
                )
            }
            onSaved(saved)
        }
    }

    fun deleteQueuedListing(id: String) {
        viewModelScope.launch {
            repository.removeQueuedListing(id)
        }
    }

    private fun inferAreaName(xFrac: Float, yFrac: Float): String = when {
        yFrac > 0.65f && xFrac >= 0.5f -> "Riverbend District"
        yFrac > 0.65f && xFrac < 0.5f -> "Cedar Creek Valley"
        yFrac < 0.30f && xFrac < 0.4f -> "Pinehurst Hills"
        else -> "Oakridge North"
    }

    private fun parseBedsBaths(option: String): Pair<Int, Int> {
        val nums = Regex("\\d+").findAll(option).map { it.value.toInt() }.toList()
        val beds = nums.getOrElse(0) { 2 }
        val baths = nums.getOrElse(1) { 1 }
        return beds to baths
    }
}
