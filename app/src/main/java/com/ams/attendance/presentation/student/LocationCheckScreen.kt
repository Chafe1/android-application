package com.ams.attendance.presentation.student

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.constants.AppConstants
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.design.typography.JetBrainsMono
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.core.utils.LocationHelper
import com.ams.attendance.domain.usecases.EvaluateLocationEligibilityUseCase
import com.example.R
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LocationCheckScreen(
    viewModel: StudentViewModel,
    onBack: () -> Unit,
    onScanQr: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val capturedLocation by viewModel.lastLocation.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors
    val evaluator = remember { EvaluateLocationEligibilityUseCase() }

    var hasLocationPermission by remember {
        mutableStateOf(hasForegroundLocationPermission(context))
    }
    var isGpsEnabled by remember {
        mutableStateOf(LocationHelper.isLocationEnabled(context))
    }
    var isLoadingGps by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Refresh permission and GPS toggle state when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocationPermission = hasForegroundLocationPermission(context)
                isGpsEnabled = LocationHelper.isLocationEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val fetchGps: () -> Unit = {
        scope.launch {
            isLoadingGps = true
            statusMessage = null
            LocationHelper.fetchCurrentLocation(context)
                .onSuccess { loc ->
                    viewModel.updateLastLocation(loc)
                    statusMessage = "Location updated."
                }
                .onFailure { err ->
                    statusMessage = err.message ?: "Couldn't get location. Turn on GPS and try again."
                }
            isLoadingGps = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        isGpsEnabled = LocationHelper.isLocationEnabled(context)
        if (granted && isGpsEnabled) {
            fetchGps()
        } else if (!granted) {
            statusMessage = "Location permission is off."
        }
    }

    val primarySession = dataState.activeSessions.firstOrNull { it.requiresLocation }
        ?: dataState.activeSessions.firstOrNull()
    val anchorLat = primarySession?.campusLatitude ?: AppConstants.DEFAULT_CAMPUS_LAT
    val anchorLng = primarySession?.campusLongitude ?: AppConstants.DEFAULT_CAMPUS_LNG
    val radiusMeters = primarySession?.allowedRadiusMeters ?: AppConstants.DEFAULT_GEOFENCE_RADIUS_METERS

    val distanceToAnchor = capturedLocation?.let {
        LocationHelper.distanceMeters(it.latitude, it.longitude, anchorLat, anchorLng)
    }
    val withinAnchor = distanceToAnchor != null && distanceToAnchor <= radiusMeters

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Location",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Campus Area Card
            item {
                AMSCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Campus Area", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = primarySession?.let { "${it.courseCode} · ${radiusMeters.roundToInt()} m" }
                                    ?: "${radiusMeters.roundToInt()} m radius",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = when {
                                capturedLocation == null -> "No Fix"
                                withinAnchor -> "In Range"
                                else -> "Outside"
                            },
                            containerColor = when {
                                capturedLocation == null -> MaterialTheme.colorScheme.surfaceVariant
                                withinAnchor -> ext.successContainer
                                else -> ext.warningContainer
                            },
                            contentColor = when {
                                capturedLocation == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                withinAnchor -> ext.onSuccessContainer
                                else -> ext.onWarningContainer
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    GeofenceRadarCanvas(
                        distanceMeters = distanceToAnchor,
                        allowedRadiusMeters = radiusMeters,
                        isWithinRange = withinAnchor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (capturedLocation == null) {
                                "Not checked yet"
                            } else if (capturedLocation!!.isLiveDeviceReading) {
                                "Live GPS"
                            } else {
                                "Demo location"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = distanceToAnchor?.let { "~${it.roundToInt()} m away" } ?: "—",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = when {
                                distanceToAnchor == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                withinAnchor -> ext.success
                                else -> ext.warning
                            }
                        )
                    }
                }
            }

            // Capture Controls
            item {
                AMSPrimaryButton(
                    text = if (isLoadingGps) "Checking…" else "Check Location",
                    icon = Icons.Rounded.MyLocation,
                    loading = isLoadingGps,
                    onClick = {
                        if (!hasLocationPermission) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else if (!isGpsEnabled) {
                            statusMessage = "Turn on GPS in Settings first."
                        } else {
                            fetchGps()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "location_capture_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AMSSecondaryButton(
                        text = "On Campus",
                        icon = Icons.Rounded.LocationOn,
                        onClick = {
                            viewModel.simulateStandaloneLocation(withinCampus = true)
                            statusMessage = "Demo: placed on campus."
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "location_demo_inside_button"
                    )
                    AMSSecondaryButton(
                        text = "Off Campus",
                        icon = Icons.Rounded.Warning,
                        onClick = {
                            viewModel.simulateStandaloneLocation(withinCampus = false)
                            statusMessage = "Demo: placed off campus."
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "location_demo_outside_button"
                    )
                }
            }

            statusMessage?.let { msg ->
                item {
                    Surface(
                        color = ext.infoContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.onInfoContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Permission & GPS Device Status Card
            item {
                AMSCard {
                    SectionHeader("Status")
                    Spacer(modifier = Modifier.height(10.dp))
                    DeviceStatusRow(
                        icon = if (hasLocationPermission) Icons.Rounded.Security else Icons.Rounded.Warning,
                        title = "Permission",
                        statusText = if (hasLocationPermission) "On" else "Off",
                        isOk = hasLocationPermission
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DeviceStatusRow(
                        icon = if (isGpsEnabled) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                        title = "GPS",
                        statusText = if (isGpsEnabled) "On" else "Off",
                        isOk = isGpsEnabled
                    )
                    if (!isGpsEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        AMSSecondaryButton(
                            text = "Open Settings",
                            icon = Icons.Rounded.Settings,
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "open_location_settings_button"
                        )
                    }
                }
            }

            // Active Classes
            item {
                SectionHeader("Live Classes")
            }
            if (dataState.activeSessions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No live classes",
                        message = "Open classes will show up here."
                    )
                }
            } else {
                items(dataState.activeSessions, key = { it.id }) { session ->
                    val check = evaluator(session, capturedLocation?.latitude, capturedLocation?.longitude)
                    val (pillBg, pillFg, pillLabel) = when {
                        !session.requiresLocation -> Triple(ext.infoContainer, ext.onInfoContainer, "Optional")
                        capturedLocation == null -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "Not checked")
                        check.isWithinRange -> Triple(ext.successContainer, ext.onSuccessContainer, "~${check.distanceMeters.roundToInt()} m")
                        else -> Triple(ext.warningContainer, ext.onWarningContainer, "~${check.distanceMeters.roundToInt()} m · Far")
                    }
                    AMSCard(
                        onClick = {
                            viewModel.simulateScanActiveSession(session)
                            onScanQr()
                        },
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CodeBadge(session.courseCode)
                            StatusPill(pillLabel, pillBg, pillFg)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(session.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = session.lecturerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun GeofenceRadarCanvas(
    distanceMeters: Double?,
    allowedRadiusMeters: Double,
    isWithinRange: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = AMSThemeDefaults.colors
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val border = ext.cardBorder
    val pinColor = when {
        distanceMeters == null -> MaterialTheme.colorScheme.onSurfaceVariant
        isWithinRange -> ext.success
        else -> ext.warning
    }

    // Normalize pin distance to 0f..0.88f of radar radius
    val targetRatio = if (distanceMeters == null || allowedRadiusMeters <= 0.0) {
        0f
    } else {
        val ratio = (distanceMeters / (allowedRadiusMeters * 1.6)).toFloat()
        ratio.coerceIn(0.08f, 0.9f)
    }
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 550),
        label = "radar_pin_ratio"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceVariant.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = (minOf(size.width, size.height) / 2f) - 18.dp.toPx()
            val fenceR = maxR * 0.625f // Allowed radius ring sits clearly inside outer radar

            // Outer reference ring
            drawCircle(
                color = border,
                radius = maxR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Soft geofence zone fill
            drawCircle(
                color = primary.copy(alpha = 0.12f),
                radius = fenceR,
                center = center
            )
            // Dashed geofence perimeter
            drawCircle(
                color = primary,
                radius = fenceR,
                center = center,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )
            // Inner guide ring
            drawCircle(
                color = primary.copy(alpha = 0.25f),
                radius = fenceR * 0.5f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Lecture hall center anchor dot
            drawCircle(color = primary, radius = 7.dp.toPx(), center = center)
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = center)

            // Student position pin (placed along a clean NE angle for readability)
            if (distanceMeters != null) {
                val angle = -Math.PI / 5.0
                val pinDist = maxR * animatedRatio
                val pinOffset = Offset(
                    x = center.x + (cos(angle) * pinDist).toFloat(),
                    y = center.y + (sin(angle) * pinDist).toFloat()
                )
                // Connecting line from hall center to student
                drawLine(
                    color = pinColor.copy(alpha = 0.65f),
                    start = center,
                    end = pinOffset,
                    strokeWidth = 2.dp.toPx()
                )
                // Halo + pin
                drawCircle(color = pinColor.copy(alpha = 0.22f), radius = 14.dp.toPx(), center = pinOffset)
                drawCircle(color = pinColor, radius = 7.dp.toPx(), center = pinOffset)
                drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = pinOffset)
            }
        }
        // Subtle legend inside top-left
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(primary)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text("Hall", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(pinColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text("You", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DeviceStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    statusText: String,
    isOk: Boolean
) {
    val ext = AMSThemeDefaults.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isOk) ext.success else ext.warning,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        StatusPill(
            text = statusText,
            containerColor = if (isOk) ext.successContainer else ext.warningContainer,
            contentColor = if (isOk) ext.onSuccessContainer else ext.onWarningContainer
        )
    }
}

private fun hasForegroundLocationPermission(context: android.content.Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
}
