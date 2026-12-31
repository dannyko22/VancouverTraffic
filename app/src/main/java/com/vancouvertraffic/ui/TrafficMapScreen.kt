package com.vancouvertraffic.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import com.vancouvertraffic.R
import com.vancouvertraffic.data.CameraSource
import com.vancouvertraffic.data.TrafficCamera
import com.vancouvertraffic.ui.components.AboutDialog
import com.vancouvertraffic.ui.components.AdMobBanner
import com.vancouvertraffic.ui.components.CameraClusterer
import com.vancouvertraffic.ui.components.CameraDetailSheet
import com.vancouvertraffic.ui.components.CameraListSheet
import com.vancouvertraffic.ui.components.ClusterBadgeCache
import com.vancouvertraffic.ui.components.MapClusterItem
import com.vancouvertraffic.ui.components.MapMarkerFactory
import com.vancouvertraffic.ui.theme.AmberGold
import com.vancouvertraffic.ui.theme.EvergreenTeal
import kotlinx.coroutines.launch

private val VANCOUVER_CENTER = LatLng(49.277147, -123.124342)

@Composable
fun TrafficMapScreen(
    viewModel: TrafficViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDarkTheme = isSystemInDarkTheme()

    var showAboutDialog by remember { mutableStateOf(false) }
    var showCameraList by remember { mutableStateOf(false) }
    var isMapLoaded by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants.values.any { it }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissError()
        }
    }

    val markerIcons = remember(isMapLoaded, density) {
        if (isMapLoaded) MapMarkerFactory.createIcons(density) else null
    }

    val clusterBadgeCache = remember(isMapLoaded, density) {
        if (isMapLoaded) ClusterBadgeCache(density) else null
    }

    val mapStyle = remember(context, isDarkTheme) {
        val styleRes = if (isDarkTheme) R.raw.map_style_dark else R.raw.map_style_light
        runCatching { MapStyleOptions.loadRawResourceStyle(context, styleRes) }.getOrNull()
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(VANCOUVER_CENTER, 12.2f)
    }

    // Quantize zoom to 0.5 steps so clusters update cleanly without jitter
    val quantizedZoom by remember {
        derivedStateOf {
            ((cameraPositionState.position.zoom * 2f).toInt()) / 2f
        }
    }

    val clusterItems = remember(state.visibleCameras, quantizedZoom, state.selectedCamera?.id) {
        CameraClusterer.cluster(
            cameras = state.visibleCameras,
            zoom = quantizedZoom,
            selectedCameraId = state.selectedCamera?.id
        )
    }

    fun focusOnCamera(camera: TrafficCamera) {
        focusManager.clearFocus()
        viewModel.selectCamera(camera)
        coroutineScope.launch {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(camera.latitude, camera.longitude),
                    14.5f
                ),
                durationMs = 450
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { AdMobBanner() }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                onMapLoaded = { isMapLoaded = true },
                properties = MapProperties(
                    isTrafficEnabled = state.showTrafficLayer,
                    isMyLocationEnabled = hasLocationPermission,
                    mapStyleOptions = mapStyle
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    compassEnabled = false,
                    tiltGesturesEnabled = false,
                    rotationGesturesEnabled = false,
                    zoomControlsEnabled = false,
                    mapToolbarEnabled = false
                ),
                contentPadding = PaddingValues(top = 120.dp, bottom = 72.dp)
            ) {
                clusterItems.forEach { item ->
                    when (item) {
                        is MapClusterItem.Cluster -> {
                            val markerState = rememberUpdatedMarkerState(position = item.position)
                            val badgeIcon = clusterBadgeCache?.getBadge(item.count)
                            Marker(
                                state = markerState,
                                icon = badgeIcon,
                                zIndex = 2.5f,
                                onClick = {
                                    focusManager.clearFocus()
                                    coroutineScope.launch {
                                        val isSamePoint =
                                            item.bounds.northeast.latitude == item.bounds.southwest.latitude &&
                                                item.bounds.northeast.longitude == item.bounds.southwest.longitude
                                        if (isSamePoint) {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(
                                                    item.position,
                                                    (cameraPositionState.position.zoom + 2.5f).coerceAtMost(16.5f)
                                                ),
                                                durationMs = 420
                                            )
                                        } else {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngBounds(item.bounds, 160),
                                                    durationMs = 420
                                                )
                                            }.onFailure {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(
                                                        item.position,
                                                        (cameraPositionState.position.zoom + 2f).coerceAtMost(16f)
                                                    ),
                                                    durationMs = 420
                                                )
                                            }
                                        }
                                    }
                                    true
                                }
                            )
                        }

                        is MapClusterItem.Single -> {
                            val camera = item.camera
                            val isSelected = state.selectedCamera?.id == camera.id
                            val isFav = camera.id in state.favorites
                            val markerState = rememberUpdatedMarkerState(position = item.position)
                            val icon = markerIcons?.let { icons ->
                                when {
                                    isSelected -> icons.selected
                                    isFav -> icons.favorite
                                    camera.source == CameraSource.DRIVEBC -> icons.driveBc
                                    else -> icons.normal
                                }
                            }
                            Marker(
                                state = markerState,
                                title = camera.name,
                                snippet = camera.area,
                                icon = icon,
                                zIndex = when {
                                    isSelected -> 3f
                                    isFav -> 2f
                                    else -> 1f
                                },
                                onClick = {
                                    focusOnCamera(camera)
                                    true
                                }
                            )
                        }
                    }
                }
            }

            // Floating Top Search Bar + Full-Bleed Neighborhood Filter Pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search Metro Vancouver cameras...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }

                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.onSearchQueryChange("") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { showAboutDialog = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "About",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Sleek Full-Bleed Filter Pills Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Spacer(modifier = Modifier.width(6.dp))
                    FloatingFilterPill(
                        label = "All",
                        selected = !state.showFavoritesOnly && state.selectedArea == null && state.sourceFilter == SourceFilter.ALL,
                        onClick = { viewModel.selectSourceFilter(SourceFilter.ALL) }
                    )

                    FloatingFilterPill(
                        label = "Favorites (${state.favorites.size})",
                        selected = state.showFavoritesOnly,
                        leadingIcon = Icons.Filled.Star,
                        iconTint = AmberGold,
                        onClick = viewModel::toggleFavoritesFilter
                    )

                    FloatingFilterPill(
                        label = "DriveBC Hwys",
                        selected = state.sourceFilter == SourceFilter.DRIVEBC,
                        leadingIcon = Icons.Filled.DirectionsCar,
                        onClick = {
                            val wasSelected = state.sourceFilter == SourceFilter.DRIVEBC
                            viewModel.selectSourceFilter(SourceFilter.DRIVEBC)
                            if (!wasSelected) {
                                coroutineScope.launch {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngZoom(LatLng(49.21, -122.96), 10.6f),
                                        durationMs = 450
                                    )
                                }
                            }
                        }
                    )

                    FloatingFilterPill(
                        label = "City of Vancouver",
                        selected = state.sourceFilter == SourceFilter.VANCOUVER,
                        onClick = {
                            val wasSelected = state.sourceFilter == SourceFilter.VANCOUVER
                            viewModel.selectSourceFilter(SourceFilter.VANCOUVER)
                            if (!wasSelected) {
                                coroutineScope.launch {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngZoom(VANCOUVER_CENTER, 12.2f),
                                        durationMs = 450
                                    )
                                }
                            }
                        }
                    )

                    state.availableAreas.forEach { area ->
                        FloatingFilterPill(
                            label = area,
                            selected = state.selectedArea == area,
                            onClick = {
                                val wasSelected = state.selectedArea == area
                                viewModel.selectArea(area)
                                if (!wasSelected) {
                                    val areaCams = state.allCameras.filter {
                                        it.area.equals(area, ignoreCase = true) ||
                                            (it.area?.startsWith(area, ignoreCase = true) == true)
                                    }
                                    if (areaCams.isNotEmpty()) {
                                        val avgLat = areaCams.map { it.latitude }.average()
                                        val avgLon = areaCams.map { it.longitude }.average()
                                        val zoom = if (areaCams.any { it.source == CameraSource.DRIVEBC }) 11.8f else 13.5f
                                        coroutineScope.launch {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(LatLng(avgLat, avgLon), zoom),
                                                durationMs = 450
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                // Search suggestions dropdown
                AnimatedVisibility(
                    visible = state.searchQuery.isNotBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(top = 8.dp)
                            .heightIn(max = 270.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        if (state.visibleCameras.isEmpty()) {
                            Text(
                                text = "No matching intersections found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        } else {
                            LazyColumn {
                                items(state.visibleCameras.take(25), key = { it.id }) { camera ->
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = camera.name,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        },
                                        supportingContent = camera.area?.let {
                                            {
                                                Text(
                                                    text = it,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        },
                                        modifier = Modifier.clickable {
                                            viewModel.onSearchQueryChange("")
                                            focusOnCamera(camera)
                                        }
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Right-Side Map Controls Dock
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    MapControlButton(
                        icon = Icons.Filled.Traffic,
                        contentDescription = "Toggle live traffic",
                        active = state.showTrafficLayer,
                        showStatusDot = state.showTrafficLayer,
                        onClick = viewModel::toggleTrafficLayer
                    )
                    HorizontalDivider(
                        modifier = Modifier.width(28.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    MapControlButton(
                        icon = Icons.Filled.LocationCity,
                        contentDescription = "Recenter on Vancouver",
                        onClick = {
                            coroutineScope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(VANCOUVER_CENTER, 12.2f),
                                    durationMs = 450
                                )
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.width(28.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    MapControlButton(
                        icon = if (hasLocationPermission) Icons.Filled.Refresh else Icons.Filled.MyLocation,
                        contentDescription = if (hasLocationPermission) "Sync cameras" else "Enable location",
                        onClick = {
                            if (hasLocationPermission) {
                                viewModel.refreshCameras()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    )
                }
            }

            // Floating Bottom-Left "Browse Cameras" Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 16.dp)
                    .clickable { showCameraList = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = when {
                            state.showFavoritesOnly -> "${state.visibleCameras.size} Favorites"
                            state.selectedArea != null -> "${state.visibleCameras.size} in ${state.selectedArea}"
                            state.sourceFilter == SourceFilter.DRIVEBC -> "${state.visibleCameras.size} DriveBC Hwys"
                            state.sourceFilter == SourceFilter.VANCOUVER -> "${state.visibleCameras.size} Vancouver"
                            else -> "Browse ${state.visibleCameras.size} Cams"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (showCameraList) {
        CameraListSheet(
            title = when {
                state.showFavoritesOnly -> "Favorite Cameras"
                state.selectedArea != null -> state.selectedArea ?: "Vancouver Cameras"
                else -> "Vancouver Cameras"
            },
            cameras = state.visibleCameras,
            favorites = state.favorites,
            onSelectCamera = { camera ->
                showCameraList = false
                focusOnCamera(camera)
            },
            onToggleFavorite = viewModel::toggleFavorite,
            onDismiss = { showCameraList = false }
        )
    }

    state.selectedCamera?.let { selected ->
        CameraDetailSheet(
            camera = selected,
            angles = state.selectedAngles,
            selectedAngleIndex = state.selectedAngleIndex,
            isFavorite = selected.id in state.favorites,
            isLoadingAngles = state.isLoadingAngles,
            anglesError = state.anglesError,
            imageRefreshNonce = state.imageRefreshNonce,
            onSelectAngle = viewModel::selectAngle,
            onToggleFavorite = { viewModel.toggleFavorite(selected.id) },
            onRefresh = viewModel::refreshSelectedCamera,
            onDismiss = viewModel::dismissCamera
        )
    }

    if (showAboutDialog) {
        AboutDialog(
            cameraCount = state.allCameras.size,
            onDismiss = { showAboutDialog = false }
        )
    }
}

@Composable
private fun FloatingFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    iconTint: androidx.compose.ui.graphics.Color? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        },
        shadowElevation = if (selected) 4.dp else 3.dp,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else (iconTint ?: MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MapControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    showStatusDot: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) EvergreenTeal else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        if (showStatusDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 9.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(EvergreenTeal)
            )
        }
    }
}
