package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.LandlordDraftUiState
import com.example.data.GpsReading
import com.example.data.HouseEntity
import com.example.data.NearNestRepository
import com.example.data.OfflineGpsHelper
import com.example.ui.LandlordFormState
import com.example.ui.NearNestUiState
import com.example.ui.components.AiErrorNotice
import com.example.ui.theme.NearNestTheme
import kotlinx.coroutines.launch

@Composable
fun LandlordPinScreen(
    uiState: NearNestUiState,
    draftState: LandlordDraftUiState,
    onDraftNotesWithAi: () -> Unit,
    onPinPositionChanged: (Float, Float) -> Unit,
    onGpsCaptured: (GpsReading) -> Unit,
    onTitleChange: (String) -> Unit,
    onRentChange: (String) -> Unit,
    onBedroomsChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSaveHouseOffline: () -> Unit,
    onTrackQueuedHouse: (HouseEntity) -> Unit,
    onOpenQueuedHouseDetail: (String) -> Unit,
    onDeleteQueuedHouse: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fallbackMsg = stringResource(R.string.map_gps_fallback)
    var selectedQueued by remember { mutableStateOf<HouseEntity?>(null) }

    val readGps: () -> Unit = {
        scope.launch {
            val reading = OfflineGpsHelper.readDeviceLocation(context)
            if (reading != null) {
                onGpsCaptured(reading)
                onShowMessage(context.getString(R.string.map_gps_updated, reading.accuracyMeters))
            } else {
                onShowMessage(fallbackMsg)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            readGps()
        } else {
            onShowMessage(fallbackMsg)
        }
    }

    val onUseGpsClick: () -> Unit = {
        if (OfflineGpsHelper.hasLocationPermission(context)) {
            readGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 860.dp
        val horizontalPadding = if (isWide) 24.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 16.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Page Title
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.landlord_heading),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.landlord_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PinDropperCard(
                                form = uiState.landlordForm,
                                onPinPositionChanged = onPinPositionChanged,
                                onUseGpsClick = onUseGpsClick,
                                canvasHeightDp = 240
                            )
                            SyncQueueSection(
                                queuedListings = uiState.queuedListings,
                                onSelectQueued = { selectedQueued = it }
                            )
                        }
                        HouseDetailsFormCard(
                            form = uiState.landlordForm,
                            draftState = draftState,
                            onDraftNotesWithAi = onDraftNotesWithAi,
                            onTitleChange = onTitleChange,
                            onRentChange = onRentChange,
                            onBedroomsChange = onBedroomsChange,
                            onNotesChange = onNotesChange,
                            onSaveHouseOffline = onSaveHouseOffline,
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                } else {
                    PinDropperCard(
                        form = uiState.landlordForm,
                        onPinPositionChanged = onPinPositionChanged,
                        onUseGpsClick = onUseGpsClick,
                        canvasHeightDp = 176
                    )
                    HouseDetailsFormCard(
                        form = uiState.landlordForm,
                        draftState = draftState,
                        onDraftNotesWithAi = onDraftNotesWithAi,
                        onTitleChange = onTitleChange,
                        onRentChange = onRentChange,
                        onBedroomsChange = onBedroomsChange,
                        onNotesChange = onNotesChange,
                        onSaveHouseOffline = onSaveHouseOffline
                    )
                    SyncQueueSection(
                        queuedListings = uiState.queuedListings,
                        onSelectQueued = { selectedQueued = it }
                    )
                }
            }
        }
    }

    selectedQueued?.let { house ->
        AlertDialog(
            onDismissRequest = { selectedQueued = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(8.dp),
            title = {
                Text(
                    text = house.title,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${house.formattedRentPerMonth} · ${house.compactSpecs}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = house.formattedCoords,
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            selectedQueued = null
                            onTrackQueuedHouse(house)
                        },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("queued_track_button")
                    ) {
                        Icon(Icons.Outlined.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.landlord_track_queued), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            selectedQueued = null
                            onOpenQueuedHouseDetail(house.id)
                        },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Text(stringResource(R.string.action_details), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            selectedQueued = null
                            onDeleteQueuedHouse(house.id)
                        },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("queued_delete_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.landlord_delete_queued), style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedQueued = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PinDropperCard(
    form: LandlordFormState,
    onPinPositionChanged: (Float, Float) -> Unit,
    onUseGpsClick: () -> Unit,
    canvasHeightDp: Int
) {
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val groundColor = MaterialTheme.colorScheme.surfaceContainerLow
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val minorGridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val parkColor = NearNestTheme.extendedColors.offlineReadyContainer.copy(alpha = 0.55f)
    val pinColor = MaterialTheme.colorScheme.secondary
    val pinRingColor = MaterialTheme.colorScheme.onSecondary
    val pinDropperCd = stringResource(R.string.cd_pin_dropper)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeightDp.dp)
                    .background(groundColor)
                    .semantics { contentDescription = pinDropperCd }
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            onPinPositionChanged(offset.x / w, offset.y / h)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            onPinPositionChanged(change.position.x / w, change.position.y / h)
                        }
                    }
                    .testTag("landlord_pin_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    drawRect(color = groundColor)

                    // Subtle park zone for spatial context
                    drawRoundRect(
                        color = parkColor,
                        topLeft = Offset(w * 0.04f, h * 0.08f),
                        size = Size(w * 0.22f, h * 0.22f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    // Subtle river tint bottom-right
                    drawRoundRect(
                        color = gridColor.copy(alpha = 0.28f),
                        topLeft = Offset(w * 0.69f, h * 0.72f),
                        size = Size(w * 0.28f, h * 0.22f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    // Offline street grid matching Stitch SVG (y=60/176, 120/176; x=110/360, 240/360)
                    val strokeW = 2.dp.toPx()
                    drawLine(gridColor, Offset(0f, h * (60f / 176f)), Offset(w, h * (60f / 176f)), strokeW)
                    drawLine(gridColor, Offset(0f, h * (120f / 176f)), Offset(w, h * (120f / 176f)), strokeW)
                    drawLine(gridColor, Offset(w * (110f / 360f), 0f), Offset(w * (110f / 360f), h), strokeW)
                    drawLine(gridColor, Offset(w * (240f / 360f), 0f), Offset(w * (240f / 360f), h), strokeW)

                    // Subtle crosshair passing through dropped pin
                    val pinCenter = Offset(w * form.pinXFraction, h * form.pinYFraction)
                    drawLine(minorGridColor, Offset(pinCenter.x, 0f), Offset(pinCenter.x, h), 1.dp.toPx())
                    drawLine(minorGridColor, Offset(0f, pinCenter.y), Offset(w, pinCenter.y), 1.dp.toPx())

                    // Dropped pin halo & marker
                    drawCircle(
                        color = pinColor.copy(alpha = 0.20f),
                        radius = 18.dp.toPx(),
                        center = pinCenter
                    )
                    drawCircle(
                        color = pinRingColor,
                        radius = 9.dp.toPx(),
                        center = pinCenter
                    )
                    drawCircle(
                        color = pinColor,
                        radius = 7.dp.toPx(),
                        center = pinCenter
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.landlord_tap_map_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = NearNestRepository.formatCoords(form.latitude, form.longitude),
                        style = NearNestTheme.mono.monoSm,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("landlord_pin_coords")
                    )
                    Text(
                        text = stringResource(
                            R.string.gps_lock_format,
                            form.gpsAccuracyMeters,
                            form.areaName
                        ),
                        style = NearNestTheme.mono.monoSm,
                        color = NearNestTheme.extendedColors.offlineReady
                    )
                }

                Button(
                    onClick = onUseGpsClick,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("landlord_use_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.landlord_use_gps),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun HouseDetailsFormCard(
    form: LandlordFormState,
    draftState: LandlordDraftUiState,
    onDraftNotesWithAi: () -> Unit,
    onTitleChange: (String) -> Unit,
    onRentChange: (String) -> Unit,
    onBedroomsChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSaveHouseOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bedsMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // House name
            EditorialFormField(
                label = stringResource(R.string.landlord_label_name),
                value = form.title,
                onValueChange = onTitleChange,
                placeholder = "e.g. Alder Grove Studio",
                isError = form.titleError,
                errorText = if (form.titleError) stringResource(R.string.landlord_error_name) else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                testTag = "landlord_title_input"
            )

            // 2-column row: Monthly rent & Bedrooms
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                EditorialFormField(
                    label = stringResource(R.string.landlord_label_rent),
                    value = form.rentText,
                    onValueChange = onRentChange,
                    placeholder = "1,350",
                    textStyle = NearNestTheme.mono.monoMd.copy(color = MaterialTheme.colorScheme.onSurface),
                    isError = form.rentError,
                    errorText = if (form.rentError) stringResource(R.string.landlord_error_rent) else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "landlord_rent_input",
                    modifier = Modifier.weight(1f)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.landlord_label_beds),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .border(
                                    1.dp,
                                    if (bedsMenuExpanded) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable { bedsMenuExpanded = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("landlord_bedrooms_selector"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = form.bedroomOption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = bedsMenuExpanded,
                            onDismissRequest = { bedsMenuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            NearNestUiState.BEDROOM_OPTIONS.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onBedroomsChange(option)
                                        bedsMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Offline arrival notes with Gemini Draft helper
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.landlord_label_notes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val isDrafting = draftState is LandlordDraftUiState.Loading
                    Surface(
                        onClick = onDraftNotesWithAi,
                        enabled = !isDrafting,
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("landlord_draft_ai_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isDrafting) {
                                CircularProgressIndicator(
                                    strokeWidth = 1.8.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = stringResource(
                                    if (isDrafting) R.string.ai_draft_notes_loading
                                    else R.string.ai_draft_notes_cta
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                EditorialFormField(
                    label = "",
                    value = form.arrivalNotes,
                    onValueChange = onNotesChange,
                    placeholder = "Gate code, landmark, parking...",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    testTag = "landlord_notes_input"
                )

                if (draftState is LandlordDraftUiState.Error) {
                    AiErrorNotice(
                        message = draftState.message,
                        onRetry = onDraftNotesWithAi
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onSaveHouseOffline,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("landlord_save_offline_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.landlord_save_offline),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun EditorialFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
    isError: Boolean = false,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(if (focused || isError) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = textStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = keyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .testTag(testTag)
            )
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SyncQueueSection(
    queuedListings: List<HouseEntity>,
    onSelectQueued: (HouseEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.landlord_queue_heading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.landlord_queue_count, queuedListings.size),
                style = NearNestTheme.mono.monoSm,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("landlord_queue_count")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            queuedListings.forEach { house ->
                Surface(
                    onClick = { onSelectQueued(house) },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("queued_listing_${house.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${house.title} · ${house.formattedRentPerMonth}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = house.formattedCoords,
                                style = NearNestTheme.mono.monoSm,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.landlord_badge_queued),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
