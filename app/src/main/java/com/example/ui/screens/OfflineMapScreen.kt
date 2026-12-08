package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Straight
import androidx.compose.material.icons.outlined.TurnLeft
import androidx.compose.material.icons.outlined.TurnRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GpsReading
import com.example.data.HouseEntity
import com.example.data.OfflineGpsHelper
import com.example.data.RouteIconType
import com.example.data.RouteStep
import com.example.ui.NearNestUiState
import com.example.ui.theme.NearNestTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OfflineMapScreen(
    uiState: NearNestUiState,
    onSelectPin: (String) -> Unit,
    onOpenHouseDetail: (String) -> Unit,
    onGpsReading: (GpsReading) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fallbackMsg = stringResource(R.string.map_gps_fallback)

    val triggerGpsLock: () -> Unit = {
        scope.launch {
            val reading = OfflineGpsHelper.readDeviceLocation(context)
            if (reading != null) {
                onGpsReading(reading)
                onShowMessage(context.getString(R.string.map_gps_updated, reading.accuracyMeters))
            } else {
                onShowMessage(fallbackMsg)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        if (granted) {
            triggerGpsLock()
        } else {
            onShowMessage(fallbackMsg)
        }
    }

    val onRecenterClick: () -> Unit = {
        if (OfflineGpsHelper.hasLocationPermission(context)) {
            triggerGpsLock()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val selectedHouse = uiState.trackedHouse ?: uiState.mapHouses.firstOrNull()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 860.dp
        val horizontalPadding = if (isWide) 24.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 16.dp)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Page Title + Pack Subtitle
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.map_heading),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = NearNestTheme.extendedColors.offlineReadyContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.gps_accuracy_format, uiState.gpsAccuracyMeters),
                                style = MaterialTheme.typography.labelSmall,
                                color = NearNestTheme.extendedColors.onOfflineReadyContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            R.string.map_pack_subtitle,
                            uiState.mapPackSummaryName,
                            uiState.mapPackSummaryMb
                        ),
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        InteractiveOfflineMapCard(
                            houses = uiState.mapHouses,
                            selectedHouse = selectedHouse,
                            onSelectPin = onSelectPin,
                            onRecenterClick = onRecenterClick,
                            mapHeightDp = 420,
                            showLegend = true,
                            modifier = Modifier.weight(1.5f)
                        )
                        if (selectedHouse != null) {
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                SelectedHouseSummaryCard(
                                    house = selectedHouse,
                                    onClick = { onOpenHouseDetail(selectedHouse.id) }
                                )
                                RouteStepsCard(steps = selectedHouse.routeSteps)
                            }
                        }
                    }
                } else {
                    InteractiveOfflineMapCard(
                        houses = uiState.mapHouses,
                        selectedHouse = selectedHouse,
                        onSelectPin = onSelectPin,
                        onRecenterClick = onRecenterClick,
                        mapHeightDp = 288,
                        showLegend = false
                    )
                    if (selectedHouse != null) {
                        SelectedHouseSummaryCard(
                            house = selectedHouse,
                            onClick = { onOpenHouseDetail(selectedHouse.id) }
                        )
                        RouteStepsCard(steps = selectedHouse.routeSteps)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveOfflineMapCard(
    houses: List<HouseEntity>,
    selectedHouse: HouseEntity?,
    onSelectPin: (String) -> Unit,
    onRecenterClick: () -> Unit,
    mapHeightDp: Int,
    showLegend: Boolean,
    modifier: Modifier = Modifier
) {
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val riverColor = MaterialTheme.colorScheme.surfaceVariant
    val parkColor = NearNestTheme.extendedColors.offlineReadyContainer.copy(alpha = 0.72f)
    val streetColor = MaterialTheme.colorScheme.outlineVariant
    val routeColor = MaterialTheme.colorScheme.secondary
    val userDotColor = MaterialTheme.colorScheme.primary
    val userRingColor = MaterialTheme.colorScheme.onPrimary
    val contourColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    val infiniteTransition = rememberInfiniteTransition(label = "map_pulse")
    val gpsPulseRadius by infiniteTransition.animateFloat(
        initialValue = 13f,
        targetValue = 21f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gps_halo"
    )
    val dashPhase by infiniteTransition.animateFloat(
        initialValue = 20f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "route_dash"
    )

    val mapCd = stringResource(R.string.cd_offline_map)

    Surface(
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = mapCd }
            .testTag("offline_vector_map_card")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapHeightDp.dp)
                .background(surfaceLow)
        ) {
            val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Base ground fill
                drawRect(color = surfaceLow)

                // Subtle topographic park block (top-left Alder Creek Park)
                drawRoundRect(
                    color = parkColor,
                    topLeft = Offset(w * (24f / 360f), h * (28f / 280f)),
                    size = Size(w * (96f / 360f), h * (68f / 280f)),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                // Secondary subtle greenbelt patch (top-right edge)
                drawRoundRect(
                    color = parkColor.copy(alpha = 0.35f),
                    topLeft = Offset(w * 0.78f, h * 0.44f),
                    size = Size(w * 0.17f, h * 0.14f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                // Topographic contour band / Riverbend curve at bottom
                val riverPath = Path().apply {
                    moveTo(0f, h * (215f / 280f))
                    quadraticTo(
                        w * (110f / 360f), h * (190f / 280f),
                        w * (210f / 360f), h * (225f / 280f)
                    )
                    quadraticTo(
                        w * (290f / 360f), h * (250f / 280f),
                        w, h * (205f / 280f)
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = riverPath, color = riverColor)

                // Fine elevation contour line above river
                val contourPath = Path().apply {
                    moveTo(0f, h * 0.69f)
                    quadraticTo(w * 0.32f, h * 0.61f, w * 0.60f, h * 0.72f)
                    quadraticTo(w * 0.82f, h * 0.78f, w, h * 0.66f)
                }
                drawPath(
                    path = contourPath,
                    color = contourColor,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Secondary side lanes
                val minorStroke = 1.dp.toPx()
                drawLine(
                    color = contourColor,
                    start = Offset(0f, h * 0.20f),
                    end = Offset(w, h * 0.20f),
                    strokeWidth = minorStroke
                )
                drawLine(
                    color = contourColor,
                    start = Offset(w * 0.54f, 0f),
                    end = Offset(w * 0.54f, h * 0.625f),
                    strokeWidth = minorStroke
                )

                // Primary offline vector street grid (exact Stitch geometry)
                val streetStroke = 2.2.dp.toPx()
                drawLine(
                    color = streetColor,
                    start = Offset(0f, h * (110f / 280f)),
                    end = Offset(w, h * (110f / 280f)),
                    strokeWidth = streetStroke
                )
                drawLine(
                    color = streetColor,
                    start = Offset(0f, h * (175f / 280f)),
                    end = Offset(w, h * (175f / 280f)),
                    strokeWidth = streetStroke
                )
                drawLine(
                    color = streetColor,
                    start = Offset(w * (140f / 360f), 0f),
                    end = Offset(w * (140f / 360f), h),
                    strokeWidth = streetStroke
                )
                drawLine(
                    color = streetColor,
                    start = Offset(w * (255f / 360f), 0f),
                    end = Offset(w * (255f / 360f), h),
                    strokeWidth = streetStroke
                )
                drawLine(
                    color = streetColor,
                    start = Offset(w * (65f / 360f), h * (110f / 280f)),
                    end = Offset(w * (65f / 360f), h),
                    strokeWidth = streetStroke
                )

                // Active walking route dashed polyline
                val routePts = selectedHouse?.routePoints.orEmpty()
                if (routePts.size >= 2) {
                    val routePath = Path().apply {
                        moveTo(w * routePts[0].first, h * routePts[0].second)
                        for (i in 1 until routePts.size) {
                            lineTo(w * routePts[i].first, h * routePts[i].second)
                        }
                    }
                    // Soft halo under route
                    drawPath(
                        path = routePath,
                        color = routeColor.copy(alpha = 0.16f),
                        style = Stroke(
                            width = 8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawPath(
                        path = routePath,
                        color = routeColor,
                        style = Stroke(
                            width = 3.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                intervals = floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                                phase = dashPhase
                            )
                        )
                    )

                    // Subtle destination anchor dot
                    val lastPt = routePts.last()
                    drawCircle(
                        color = routeColor,
                        radius = 4.dp.toPx(),
                        center = Offset(w * lastPt.first, h * lastPt.second)
                    )
                }

                // Current user GPS position dot (140/360, 175/280)
                val userCenter = Offset(w * (140f / 360f), h * (175f / 280f))
                drawCircle(
                    color = userDotColor.copy(alpha = 0.18f),
                    radius = gpsPulseRadius.dp.toPx(),
                    center = userCenter
                )
                drawCircle(
                    color = userRingColor,
                    radius = 8.dp.toPx(),
                    center = userCenter
                )
                drawCircle(
                    color = userDotColor,
                    radius = 6.dp.toPx(),
                    center = userCenter
                )
            }

            // Subtle vector street labels
            Text(
                text = "CEDAR LN",
                style = NearNestTheme.mono.monoSm.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.78f),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = (mapHeightDp * 0.34f).dp, end = 12.dp)
            )
            Text(
                text = "CREEK RD",
                style = NearNestTheme.mono.monoSm.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.78f),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = (mapHeightDp * 0.57f).dp, start = 12.dp)
            )

            // Clickable House Price Pins placed proportionally with density-independent bounds
            val density = LocalDensity.current
            val pinWidthPx = with(density) { 76.dp.toPx() }
            val pinHeightPx = with(density) { 28.dp.toPx() }
            val edgePadPx = with(density) { 10.dp.toPx() }
            val topSafePx = with(density) { 42.dp.toPx() }
            houses.forEach { house ->
                val isSelected = selectedHouse?.id == house.id
                val rawX = (house.mapXFraction * widthPx) - (pinWidthPx * 0.5f)
                val rawY = (house.mapYFraction * heightPx) - (pinHeightPx * 0.95f)
                val clampedX = rawX.coerceIn(edgePadPx, (widthPx - pinWidthPx - edgePadPx).coerceAtLeast(edgePadPx))
                val clampedY = rawY.coerceIn(topSafePx, (heightPx - pinHeightPx - edgePadPx).coerceAtLeast(topSafePx))

                Surface(
                    onClick = { onSelectPin(house.id) },
                    shape = RoundedCornerShape(4.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSecondary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = if (isSelected) 3.dp else 1.dp,
                    modifier = Modifier
                        .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                        .testTag("map_pin_${house.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = house.formattedRent,
                            style = NearNestTheme.mono.monoSm,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            // Top-left Compass Bearing overlay
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = selectedHouse?.bearingLabel ?: "042° NE",
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("map_compass_bearing")
                    )
                }
            }

            // Bottom-left Recenter GPS button
            Surface(
                onClick = onRecenterClick,
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .testTag("map_recenter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = stringResource(R.string.map_recenter_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (showLegend) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.map_legend_gps),
                            style = NearNestTheme.mono.monoSm,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.map_legend_route),
                            style = NearNestTheme.mono.monoSm,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedHouseSummaryCard(
    house: HouseEntity,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_selected_house_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = house.drawableRes),
                contentDescription = stringResource(R.string.cd_house_photo, house.title),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = house.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    Text(
                        text = house.formattedRentPerMonth,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Text(
                    text = house.formattedDistanceWithWalk,
                    style = NearNestTheme.mono.monoSm,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = house.formattedCoords,
                    style = NearNestTheme.mono.monoSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RouteStepsCard(steps: List<RouteStep>) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_route_steps_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.map_route_steps_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.map_cached_locally),
                    style = MaterialTheme.typography.labelSmall,
                    color = NearNestTheme.extendedColors.offlineReady
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEachIndexed { index, step ->
                    val isLast = index == steps.lastIndex
                    val icon = when (step.iconType) {
                        RouteIconType.STRAIGHT -> Icons.Outlined.Straight
                        RouteIconType.TURN_RIGHT -> Icons.Outlined.TurnRight
                        RouteIconType.TURN_LEFT -> Icons.Outlined.TurnLeft
                        RouteIconType.PIN_DROP -> Icons.Filled.PinDrop
                    }
                    val iconTint = if (isLast) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.primary

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp)
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = step.instruction,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = step.distanceLabel,
                                style = NearNestTheme.mono.monoSm,
                                color = if (isLast) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    if (!isLast) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}
