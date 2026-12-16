package com.kenalan.app.ui.screens.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.domain.model.PlaceNameInfo
import com.kenalan.app.domain.model.UserProfile
import com.kenalan.app.domain.model.WeatherInfo
import com.kenalan.app.ui.components.ColorCodeBadge
import com.kenalan.app.ui.components.KenalanErrorState
import com.kenalan.app.ui.components.KenalanLoadingState
import com.kenalan.app.ui.components.LocationStampCard
import com.kenalan.app.ui.components.SendPingSheet
import com.kenalan.app.ui.components.StampMapView
import com.kenalan.app.ui.theme.KenalanThemeTokens
import com.kenalan.app.util.DeviceLocationHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapTabScreen(
    currentUserId: String,
    currentProfile: UserProfile?,
    viewModel: MapTabViewModel,
    onOpenProfileTab: () -> Unit,
    onOpenStampThread: (LocationStamp) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchDeviceLocation(context)
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    fun triggerLocationRequest() {
        if (DeviceLocationHelper.hasLocationPermission(context)) {
            viewModel.fetchDeviceLocation(context)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val peopleNearby = uiState.peopleNearbyCount(currentUserId)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Map",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "$peopleNearby orang aktif di sekitarmu",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        if (currentProfile != null) {
                            ColorCodeBadge(
                                code = currentProfile.colorCode,
                                compact = true,
                                onClick = onOpenProfileTab,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::openCreateSheet,
                shape = RoundedCornerShape(999.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = {
                    Text(
                        text = "Stamp Location",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                KenalanLoadingState(
                    message = "Memuat Location Stamps…",
                    modifier = Modifier.padding(innerPadding)
                )
            }

            !uiState.errorMessage.isNullOrBlank() && uiState.stamps.isEmpty() -> {
                KenalanErrorState(
                    message = uiState.errorMessage.orEmpty(),
                    onRetry = viewModel::loadFeed,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 14.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "interactive_map") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(276.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    StampMapView(
                                        stamps = uiState.stamps,
                                        userCoords = uiState.userCoords,
                                        onStampClick = { stamp ->
                                            viewModel.inspectStampLocation(stamp)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                WeatherOverlayPill(
                                    weather = uiState.weather,
                                    areaInfo = uiState.areaInfo,
                                    isLoading = uiState.isLoadingContext,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .widthIn(max = 220.dp)
                                )

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val geoActive = uiState.userCoords != null
                                    Surface(
                                        onClick = { triggerLocationRequest() },
                                        enabled = !uiState.isLocating,
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (geoActive) {
                                            Color(0xFF0EA5E9)
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                        },
                                        shadowElevation = 4.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MyLocation,
                                                contentDescription = null,
                                                tint = if (geoActive) Color.White else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = when {
                                                    uiState.isLocating -> "Mencari…"
                                                    geoActive -> "Lokasi aktif"
                                                    else -> "Lokasiku"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (geoActive) Color.White else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { viewModel.setMapExpanded(true) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        shadowElevation = 4.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.size(34.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OpenInFull,
                                                contentDescription = "Perbesar peta",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (!uiState.locationError.isNullOrBlank()) {
                                val errorTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.RED)
                                Text(
                                    text = uiState.locationError.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = errorTokens.onContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            } else {
                                Text(
                                    text = "Geser buat jelajah peta. Ketuk pin buat buka detail stamp-nya.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    item(key = "feed_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Stamps Around You",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                                Text(
                                    text = "Postingan 24 jam terakhir di sekitarmu",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = viewModel::loadFeed) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Muat ulang feed",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (uiState.stamps.isEmpty()) {
                        item(key = "empty_feed") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "📍",
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Text(
                                    text = "Belum ada stamp aktif",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Semua stamp sudah hangus. Drop stamp pertama hari ini!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = viewModel::openCreateSheet,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Stamp Location",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.stamps, key = { it.id }) { stamp ->
                            LocationStampCard(
                                stamp = stamp,
                                isOwn = stamp.userId == currentUserId,
                                viewerCoords = uiState.userCoords,
                                onOpenThread = { onOpenStampThread(stamp) },
                                onOpenLocation = { viewModel.inspectStampLocation(stamp) },
                                onOpenProfile = {
                                    if (stamp.userId == currentUserId) {
                                        onOpenProfileTab()
                                    } else {
                                        onOpenUserProfile(stamp.userId)
                                    }
                                },
                                onSendPing = { viewModel.openPingDialog(stamp) },
                                onDelete = { viewModel.requestDeleteStamp(stamp) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isMapExpanded) {
        Dialog(
            onDismissRequest = { viewModel.setMapExpanded(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                StampMapView(
                    stamps = uiState.stamps,
                    userCoords = uiState.userCoords,
                    onStampClick = { stamp ->
                        viewModel.setMapExpanded(false)
                        viewModel.inspectStampLocation(stamp)
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    onClick = { viewModel.setMapExpanded(false) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup peta layar penuh"
                        )
                    }
                }
            }
        }
    }

    val inspected = uiState.inspectedStamp
    if (inspected != null) {
        StampLocationSheet(
            stamp = inspected,
            userCoords = uiState.userCoords,
            isLocating = uiState.isLocating,
            onRequestLocation = { triggerLocationRequest() },
            onDismiss = { viewModel.inspectStampLocation(null) }
        )
    }

    if (uiState.isCreateSheetOpen) {
        CreateStampSheet(
            message = uiState.draftMessage,
            locationLabel = uiState.draftLocationLabel,
            uploadedImageUrl = uiState.draftImageUrl,
            audience = uiState.draftAudience,
            isUploadingPhoto = uiState.isUploadingPhoto,
            isSubmitting = uiState.isSubmittingStamp,
            onMessageChange = viewModel::onDraftMessageChange,
            onLocationLabelChange = viewModel::onDraftLocationLabelChange,
            onPickPhoto = { uri -> viewModel.uploadDraftPhoto(context, uri) },
            onRemovePhoto = viewModel::removeDraftPhoto,
            onAudienceChange = viewModel::onDraftAudienceChange,
            onSubmit = viewModel::submitStamp,
            onDismiss = viewModel::dismissCreateSheet
        )
    }

    val pingTarget = uiState.pingTarget
    if (pingTarget != null) {
        SendPingSheet(
            targetName = pingTarget.author?.fullName?.ifBlank { "Pengguna" } ?: "Pengguna",
            targetMajor = pingTarget.author?.major.orEmpty(),
            targetAvatarUrl = pingTarget.author?.avatarUrl,
            targetColorCode = pingTarget.author?.colorCode ?: ColorCode.DEFAULT,
            message = uiState.pingMessage,
            isSending = uiState.isSendingPing,
            onMessageChange = viewModel::onPingMessageChange,
            onSubmit = viewModel::submitPing,
            onDismiss = viewModel::dismissPingDialog
        )
    }

    if (uiState.pendingDeleteStamp != null) {
        AlertDialog(
            onDismissRequest = { viewModel.requestDeleteStamp(null) },
            title = { Text("Hapus Location Stamp?") },
            text = { Text("Stamp beserta semua balasan di thread-nya akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDeleteStamp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.requestDeleteStamp(null) }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun WeatherOverlayPill(
    weather: WeatherInfo?,
    areaInfo: PlaceNameInfo?,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLoading && weather == null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Cuaca…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = weather?.emoji ?: "🌤️",
                    style = MaterialTheme.typography.labelLarge
                )
                val label = buildString {
                    if (weather != null) append("${weather.temperatureC.roundToInt()}°C")
                    val area = areaInfo?.areaName?.trim().orEmpty()
                    if (area.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append(area)
                    }
                }.ifBlank { "Area kampus" }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
