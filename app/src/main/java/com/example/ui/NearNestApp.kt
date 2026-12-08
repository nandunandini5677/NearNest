package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ai.HouseBriefUiState
import com.example.ai.NearNestAiViewModel
import com.example.data.NearNestRepository
import com.example.ui.components.NearNestAiConciergeSheetContent
import com.example.ui.components.NearNestBottomBar
import com.example.ui.components.NearNestNavigationRail
import com.example.ui.components.NearNestRoutes
import com.example.ui.components.NearNestTopHeader
import com.example.ui.components.TopLevelDestination
import com.example.ui.screens.HouseDetailHeader
import com.example.ui.screens.HouseDetailScreen
import com.example.ui.screens.HouseListingsScreen
import com.example.ui.screens.LandlordPinScreen
import com.example.ui.screens.OfflineAreaPacksScreen
import com.example.ui.screens.OfflineMapScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearNestApp(
    viewModel: NearNestViewModel = viewModel(),
    aiViewModel: NearNestAiViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val houseBriefs by aiViewModel.houseBriefs.collectAsStateWithLifecycle()
    val landlordDraftState by aiViewModel.landlordDraftState.collectAsStateWithLifecycle()

    var showAiConciergeSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NearNestRoutes.ROUTE_HOUSES
    val isDetailRoute = currentRoute.startsWith("house_detail/")

    val detailHouseId = backStackEntry?.arguments?.getString("houseId")
    val detailHouse = remember(detailHouseId, uiState.allCachedHouses, uiState.queuedListings) {
        (uiState.allCachedHouses + uiState.queuedListings).find { it.id == detailHouseId }
            ?: uiState.allCachedHouses.firstOrNull()
    }

    val activeDestination = when {
        currentRoute == NearNestRoutes.ROUTE_TRACKER -> TopLevelDestination.TRACKER
        currentRoute == NearNestRoutes.ROUTE_AREA_PACKS -> TopLevelDestination.AREA_PACKS
        currentRoute == NearNestRoutes.ROUTE_LANDLORD -> TopLevelDestination.LANDLORD
        else -> TopLevelDestination.HOUSES
    }

    val navigateToTopLevel: (TopLevelDestination) -> Unit = { destination ->
        if (destination == TopLevelDestination.LANDLORD) {
            viewModel.setRole(UserRole.LANDLORD)
        }
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val useNavRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NearNestNavigationRail(
                    activeDestination = activeDestination,
                    onSelectDestination = navigateToTopLevel
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (isDetailRoute && detailHouse != null) {
                        HouseDetailHeader(
                            title = detailHouse.title,
                            isSaved = detailHouse.isSavedOffline,
                            onBackClick = { navController.popBackStack() },
                            onToggleSave = {
                                val nextSaved = !detailHouse.isSavedOffline
                                viewModel.toggleBookmark(detailHouse)
                                showMessage(
                                    context.getString(
                                        if (nextSaved) R.string.detail_saved_toast
                                        else R.string.detail_unsaved_toast
                                    )
                                )
                            }
                        )
                    } else {
                        NearNestTopHeader(
                            role = uiState.role,
                            onToggleRole = { viewModel.toggleRole() },
                            onListHouseClick = {
                                viewModel.setRole(UserRole.LANDLORD)
                                navigateToTopLevel(TopLevelDestination.LANDLORD)
                            },
                            isWideScreen = useNavRail
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NearNestBottomBar(
                            activeDestination = activeDestination,
                            onSelectDestination = navigateToTopLevel
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(6.dp),
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = NearNestRoutes.ROUTE_HOUSES
                    ) {
                        composable(NearNestRoutes.ROUTE_HOUSES) {
                            HouseListingsScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectArea = viewModel::selectAreaFilter,
                                onSetSavedOnly = viewModel::setSavedOnlyFilter,
                                onSetSortOption = viewModel::setSortOption,
                                onResetFilters = viewModel::resetFilters,
                                onTrackHouse = { house ->
                                    viewModel.selectTrackedHouse(house.id)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.tracking_prefix, house.title),
                                            actionLabel = context.getString(R.string.action_open_map),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            navigateToTopLevel(TopLevelDestination.TRACKER)
                                        }
                                    }
                                },
                                onOpenTracker = { navigateToTopLevel(TopLevelDestination.TRACKER) },
                                onOpenHouseDetail = { houseId ->
                                    navController.navigate(NearNestRoutes.houseDetail(houseId))
                                },
                                onOpenLandlordPin = {
                                    viewModel.setRole(UserRole.LANDLORD)
                                    navigateToTopLevel(TopLevelDestination.LANDLORD)
                                },
                                onOpenAiConcierge = { showAiConciergeSheet = true }
                            )
                        }

                        composable(
                            route = NearNestRoutes.ROUTE_HOUSE_DETAIL,
                            arguments = listOf(navArgument("houseId") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("houseId")
                            val target = (uiState.allCachedHouses + uiState.queuedListings)
                                .find { it.id == id }
                                ?: uiState.allCachedHouses.firstOrNull()
                            if (target != null) {
                                HouseDetailScreen(
                                    house = target,
                                    briefState = houseBriefs[target.id] ?: HouseBriefUiState.Idle,
                                    onGenerateBrief = { aiViewModel.generateHouseBrief(target) },
                                    onTrackOfflineClick = {
                                        viewModel.selectTrackedHouse(target.id)
                                        navigateToTopLevel(TopLevelDestination.TRACKER)
                                    },
                                    onShowMessage = showMessage
                                )
                            }
                        }

                        composable(NearNestRoutes.ROUTE_TRACKER) {
                            OfflineMapScreen(
                                uiState = uiState,
                                onSelectPin = viewModel::selectTrackedHouse,
                                onOpenHouseDetail = { houseId ->
                                    navController.navigate(NearNestRoutes.houseDetail(houseId))
                                },
                                onGpsReading = viewModel::applyMapGpsReading,
                                onShowMessage = showMessage
                            )
                        }

                        composable(NearNestRoutes.ROUTE_AREA_PACKS) {
                            OfflineAreaPacksScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updatePackSearch,
                                onUpdatePack = { pack ->
                                    viewModel.updateAreaPack(pack.id)
                                    showMessage("${pack.name} cache refreshed")
                                },
                                onDownloadPack = { pack ->
                                    viewModel.downloadAreaPack(pack.id)
                                    showMessage("${pack.name} cached offline")
                                },
                                onRemovePack = { pack ->
                                    viewModel.removeAreaPack(pack.id)
                                    showMessage("${pack.name} removed from device")
                                }
                            )
                        }

                        composable(NearNestRoutes.ROUTE_LANDLORD) {
                            LandlordPinScreen(
                                uiState = uiState,
                                draftState = landlordDraftState,
                                onDraftNotesWithAi = {
                                    val form = uiState.landlordForm
                                    aiViewModel.draftLandlordArrivalNotes(
                                        title = form.title,
                                        rent = form.rentText,
                                        bedrooms = form.bedroomOption,
                                        areaName = form.areaName,
                                        coords = NearNestRepository.formatCoords(form.latitude, form.longitude),
                                        existingNotes = form.arrivalNotes,
                                        onNotesUpdated = viewModel::updateLandlordNotes
                                    )
                                },
                                onPinPositionChanged = viewModel::updateLandlordPinOnGrid,
                                onGpsCaptured = viewModel::applyLandlordGpsReading,
                                onTitleChange = viewModel::updateLandlordTitle,
                                onRentChange = viewModel::updateLandlordRent,
                                onBedroomsChange = viewModel::updateLandlordBedrooms,
                                onNotesChange = { notes ->
                                    aiViewModel.clearLandlordDraftError()
                                    viewModel.updateLandlordNotes(notes)
                                },
                                onSaveHouseOffline = {
                                    viewModel.saveLandlordHouseOffline { saved ->
                                        showMessage(
                                            context.getString(R.string.landlord_saved_toast, saved.title)
                                        )
                                    }
                                },
                                onTrackQueuedHouse = { house ->
                                    viewModel.selectTrackedHouse(house.id)
                                    navigateToTopLevel(TopLevelDestination.TRACKER)
                                },
                                onOpenQueuedHouseDetail = { houseId ->
                                    navController.navigate(NearNestRoutes.houseDetail(houseId))
                                },
                                onDeleteQueuedHouse = { houseId ->
                                    viewModel.deleteQueuedListing(houseId)
                                    showMessage("Removed listing from local sync queue")
                                },
                                onShowMessage = showMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAiConciergeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAiConciergeSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        ) {
            NearNestAiConciergeSheetContent(
                chatState = aiChatState,
                cachedHouseCount = uiState.allCachedHouses.size,
                onSendPrompt = { prompt ->
                    aiViewModel.sendChatMessage(prompt, uiState.allCachedHouses)
                },
                onClearChat = aiViewModel::clearChat
            )
        }
    }
}
