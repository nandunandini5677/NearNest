package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HouseEntity
import com.example.ui.HouseSortOption
import com.example.ui.NearNestUiState
import com.example.ui.UserRole
import com.example.ui.components.NearNestAiConciergeBanner
import com.example.ui.components.NearNestSearchBar
import com.example.ui.components.OfflineReadyBadge
import com.example.ui.theme.NearNestTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseListingsScreen(
    uiState: NearNestUiState,
    onSearchChange: (String) -> Unit,
    onSelectArea: (String) -> Unit,
    onSetSavedOnly: (Boolean) -> Unit,
    onSetSortOption: (HouseSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onTrackHouse: (HouseEntity) -> Unit,
    onOpenTracker: () -> Unit,
    onOpenHouseDetail: (String) -> Unit,
    onOpenLandlordPin: () -> Unit,
    onOpenAiConcierge: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val hasActiveFilters = uiState.savedOnlyFilter || uiState.sortOption != HouseSortOption.DISTANCE

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 960.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        val horizontalPadding = if (maxWidth >= 600.dp) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("house_listings_list"),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Landlord Offline Mode Banner (shown smoothly when Landlord role active)
            item(key = "landlord_banner") {
                AnimatedVisibility(
                    visible = uiState.role == UserRole.LANDLORD,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    LandlordOfflineBanner(onPinHouseClick = onOpenLandlordPin)
                }
            }

            // Searchbar + Offline Area Packs Filter Chips
            item(key = "search_and_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NearNestSearchBar(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = stringResource(R.string.search_houses_placeholder),
                        testTag = "houses_search_input",
                        onFilterClick = { showFilterSheet = true },
                        hasActiveFilters = hasActiveFilters
                    )

                    AreaPackFilterStrip(
                        totalCachedCount = uiState.allCachedHouses.size,
                        areas = uiState.availableAreaChips,
                        selectedArea = uiState.selectedAreaFilter,
                        onSelectArea = onSelectArea
                    )
                }
            }

            // Mini Offline Location Pin Tracker Strip
            uiState.trackedHouse?.let { tracked ->
                item(key = "tracker_strip") {
                    ActivePinTrackerStrip(
                        trackedHouse = tracked,
                        gpsAccuracyMeters = uiState.gpsAccuracyMeters,
                        onClick = onOpenTracker
                    )
                }
            }

            // Gemini AI Rental Concierge Entry
            item(key = "ai_concierge_banner") {
                NearNestAiConciergeBanner(onOpenConcierge = onOpenAiConcierge)
            }

            // Section Heading + Count
            item(key = "section_heading") {
                val count = uiState.filteredHouses.size
                val countText = if (count == 1) {
                    stringResource(R.string.listings_count_single)
                } else {
                    stringResource(R.string.listings_count_plural, count)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.listings_heading),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = countText,
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("results_count_text")
                    )
                }
            }

            // Empty State or Responsive House Cards Grid
            if (uiState.filteredHouses.isEmpty()) {
                item(key = "empty_state") {
                    EmptyListingsCard(onResetFilters = onResetFilters)
                }
            } else {
                val rows = uiState.filteredHouses.chunked(columns)
                items(
                    count = rows.size,
                    key = { rowIndex -> rows[rowIndex].joinToString("_") { it.id } }
                ) { rowIndex ->
                    val rowHouses = rows[rowIndex]
                    if (columns == 1) {
                        val house = rowHouses.first()
                        HouseListingCard(
                            house = house,
                            isTracked = uiState.trackedHouse?.id == house.id,
                            onTrackClick = { onTrackHouse(house) },
                            onDetailsClick = { onOpenHouseDetail(house.id) }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowHouses.forEach { house ->
                                HouseListingCard(
                                    house = house,
                                    isTracked = uiState.trackedHouse?.id == house.id,
                                    onTrackClick = { onTrackHouse(house) },
                                    onDetailsClick = { onOpenHouseDetail(house.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowHouses.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        ) {
            ListingsFilterSheetContent(
                savedOnly = uiState.savedOnlyFilter,
                sortOption = uiState.sortOption,
                onSavedOnlyChange = onSetSavedOnly,
                onSortOptionChange = onSetSortOption,
                onReset = onResetFilters,
                onDone = { showFilterSheet = false }
            )
        }
    }
}

@Composable
private fun LandlordOfflineBanner(
    onPinHouseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("landlord_mode_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.landlord_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.landlord_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onPinHouseClick,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("banner_pin_house_button")
            ) {
                Text(
                    text = stringResource(R.string.landlord_banner_cta),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun AreaPackFilterStrip(
    totalCachedCount: Int,
    areas: List<String>,
    selectedArea: String,
    onSelectArea: (String) -> Unit
) {
    val extended = NearNestTheme.extendedColors
    val allSelected = selectedArea == NearNestUiState.AREA_ALL

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // "All cached (N)" pill chip with offline_pin icon
        Surface(
            onClick = { onSelectArea(NearNestUiState.AREA_ALL) },
            shape = RoundedCornerShape(50),
            color = if (allSelected) extended.offlineReadyContainer
            else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                width = 1.dp,
                color = if (allSelected) extended.offlineReady
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .heightIn(min = 36.dp)
                .testTag("area_chip_all")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.OfflinePin,
                    contentDescription = null,
                    tint = if (allSelected) extended.onOfflineReadyContainer else extended.offlineReady,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.filter_all_cached, totalCachedCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allSelected) extended.onOfflineReadyContainer
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        areas.forEach { area ->
            val selected = selectedArea == area
            Surface(
                onClick = { onSelectArea(area) },
                shape = RoundedCornerShape(6.dp),
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("area_chip_${area.lowercase().replace(" ", "_")}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = area,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivePinTrackerStrip(
    trackedHouse: HouseEntity,
    gpsAccuracyMeters: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_tracker_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.tracking_prefix, trackedHouse.title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${trackedHouse.formattedCoords} · ${trackedHouse.formattedDistance}",
                    style = NearNestTheme.mono.monoSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(R.string.gps_accuracy_format, gpsAccuracyMeters),
                style = NearNestTheme.mono.monoSm,
                color = NearNestTheme.extendedColors.offlineReady,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HouseListingCard(
    house: HouseEntity,
    isTracked: Boolean,
    onTrackClick: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(
            width = if (isTracked) 1.5.dp else 1.dp,
            color = if (isTracked) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .testTag("house_card_${house.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Photo area (clickable to open details)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(onClick = onDetailsClick)
            ) {
                Image(
                    painter = painterResource(id = house.drawableRes),
                    contentDescription = stringResource(R.string.cd_house_photo, house.title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                OfflineReadyBadge(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
                if (house.isSavedOffline) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = stringResource(R.string.cd_save_house_offline),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(16.dp)
                        )
                    }
                }
            }

            // House metadata body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDetailsClick)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = house.formattedRentPerMonth,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = house.formattedDistance,
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = house.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = house.compactSpecs,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.pin_prefix, house.formattedCoords),
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Footer Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTrackClick,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTracked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondary,
                        contentColor = if (isTracked) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("track_pin_button_${house.id}")
                ) {
                    Icon(
                        imageVector = if (isTracked) Icons.Filled.MyLocation else Icons.Outlined.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(
                            if (isTracked) R.string.action_tracking else R.string.action_track_pin
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                OutlinedButton(
                    onClick = onDetailsClick,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("details_button_${house.id}")
                ) {
                    Text(
                        text = stringResource(R.string.action_details),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyListingsCard(onResetFilters: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.HomeWork,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = stringResource(R.string.empty_listings_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_listings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onResetFilters,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("reset_filters_button")
            ) {
                Text(
                    text = stringResource(R.string.action_reset_filters),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun ListingsFilterSheetContent(
    savedOnly: Boolean,
    sortOption: HouseSortOption,
    onSavedOnlyChange: (Boolean) -> Unit,
    onSortOptionChange: (HouseSortOption) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.filter_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                .clickable { onSavedOnlyChange(!savedOnly) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.filter_saved_only),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Switch(
                checked = savedOnly,
                onCheckedChange = onSavedOnlyChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("filter_saved_only_switch")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.filter_sort_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            val options = listOf(
                HouseSortOption.DISTANCE to R.string.sort_distance,
                HouseSortOption.PRICE_LOW to R.string.sort_price_low,
                HouseSortOption.PRICE_HIGH to R.string.sort_price_high,
                HouseSortOption.BEDROOMS to R.string.sort_beds
            )
            options.forEach { (option, labelRes) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onSortOptionChange(option) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = sortOption == option,
                        onClick = { onSortOptionChange(option) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_reset_filters),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("filter_apply_button")
            ) {
                Text(
                    text = stringResource(R.string.filter_apply),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
