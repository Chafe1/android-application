package com.ams.attendance.presentation.student

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.AttendanceStatusChip
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.VerificationBadge
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.core.utils.LocationHelper
import com.example.R
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@Composable
fun QrScannerScreen(
    viewModel: StudentViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (!granted) {
            locationMessage = "Location off · check-in may need review."
        } else {
            scope.launch {
                isFetchingLocation = true
                LocationHelper.fetchCurrentLocation(context)
                    .onSuccess { loc ->
                        viewModel.attachLocation(loc)
                        locationMessage = null
                    }
                    .onFailure { err ->
                        locationMessage = err.message ?: "Couldn't read GPS."
                    }
                isFetchingLocation = false
            }
        }
    }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Scan QR",
                onBack = {
                    viewModel.resetScanner()
                    onBack()
                }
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

            when (val current = scanState) {
                is ScanFlowState.Scanning -> {
                    item {
                        if (hasCameraPermission) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black)
                            ) {
                                CameraQrPreview(
                                    onQrCodeDetected = { raw -> viewModel.onQrDetected(raw) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                // Crisp targeting frame
                                Box(
                                    modifier = Modifier
                                        .size(190.dp)
                                        .align(Alignment.Center)
                                        .border(
                                            BorderStroke(2.5.dp, Color(0xFF5B92FF)),
                                            RoundedCornerShape(20.dp)
                                        )
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 14.dp)
                                ) {
                                    Text(
                                        text = "Point at the class QR",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        } else {
                            AMSCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Rounded.CameraAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Turn on camera", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Needed to scan class QR codes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    AMSPrimaryButton(
                                        text = "Allow Camera",
                                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                        testTag = "request_camera_permission_button"
                                    )
                                }
                            }
                        }
                    }

                    // Emulator-friendly demo simulation section
                    if (dataState.activeSessions.isNotEmpty()) {
                        item {
                            Text(
                                text = "Or tap a live class",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(dataState.activeSessions, key = { it.id }) { session ->
                            AMSCard(
                                onClick = { viewModel.simulateScanActiveSession(session) },
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CodeBadge(session.courseCode)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Demo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(session.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${session.lecturerName} • Ends ${DateTimeUtils.formatTime(session.endTimeMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Rounded.QrCodeScanner, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                is ScanFlowState.Decoded -> {
                    item {
                        AMSCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CodeBadge(current.payload.courseCode)
                                Text(
                                    text = "Ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.success
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = current.matchedSession?.title ?: current.payload.courseCode,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = current.matchedSession?.lecturerName ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Open until ${DateTimeUtils.formatTime(current.payload.expiresAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        AMSCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (current.payload.requiresLocation) Icons.Rounded.LocationOn else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (current.payload.requiresLocation) MaterialTheme.colorScheme.primary else ext.success
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (current.payload.requiresLocation) "Location check" else "Location not needed",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            if (current.capturedLocation != null) {
                                Surface(
                                    color = if (current.isLocationEligible == false) ext.warningContainer else ext.successContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (current.capturedLocation.isLiveDeviceReading) "Live GPS" else "Demo location",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (current.isLocationEligible == false) ext.onWarningContainer else ext.onSuccessContainer
                                        )
                                        current.locationStatusMessage?.let {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (current.isLocationEligible == false) ext.onWarningContainer else ext.onSuccessContainer
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (!locationMessage.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.GpsOff, null, tint = ext.warning, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(locationMessage!!, style = MaterialTheme.typography.bodySmall, color = ext.warning)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            if (current.payload.requiresLocation) {
                                AMSSecondaryButton(
                                    text = if (isFetchingLocation) "Checking…" else "Use My Location",
                                    icon = Icons.Rounded.MyLocation,
                                    enabled = !isFetchingLocation,
                                    onClick = {
                                        if (!hasLocationPermission) {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        } else {
                                            scope.launch {
                                                isFetchingLocation = true
                                                LocationHelper.fetchCurrentLocation(context)
                                                    .onSuccess {
                                                        viewModel.attachLocation(it)
                                                        locationMessage = null
                                                    }
                                                    .onFailure { err ->
                                                        locationMessage = err.message ?: "GPS off."
                                                    }
                                                isFetchingLocation = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "capture_gps_button"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AMSSecondaryButton(
                                        text = "On Campus",
                                        onClick = { viewModel.attachSimulatedCampusLocation(withinCampus = true) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "simulate_location_in_button"
                                    )
                                    AMSSecondaryButton(
                                        text = "Off Campus",
                                        onClick = { viewModel.attachSimulatedCampusLocation(withinCampus = false) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "simulate_location_out_button"
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AMSPrimaryButton(
                            text = "Check In",
                            icon = Icons.Rounded.CheckCircle,
                            onClick = { viewModel.submitDecodedAttendance() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "submit_attendance_button"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AMSSecondaryButton(
                            text = "Scan Again",
                            onClick = { viewModel.resetScanner() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is ScanFlowState.Submitting -> {
                    item {
                        AMSCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Checking you in…", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                is ScanFlowState.Success -> {
                    item {
                        AMSCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.success,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("You're checked in", style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "${current.record.courseCode} · ${current.record.courseTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AttendanceStatusChip(current.record.status)
                                    VerificationBadge(current.record.verificationStatus)
                                }
                                current.record.note?.let {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                AMSPrimaryButton(
                                    text = "Done",
                                    onClick = {
                                        viewModel.resetScanner()
                                        onDone()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "scan_done_button"
                                )
                            }
                        }
                    }
                }

                is ScanFlowState.Failure -> {
                    item {
                        AMSCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ext.danger,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Couldn't check in", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    current.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                AMSPrimaryButton(
                                    text = "Try Again",
                                    onClick = { viewModel.resetScanner() },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "scan_retry_button"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraQrPreview(
    onQrCodeDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val detectedFlag = remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null && !detectedFlag.value) {
                            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                            barcodeScanner.process(input)
                                .addOnSuccessListener { barcodes ->
                                    val qr = barcodes.firstOrNull {
                                        it.format == Barcode.FORMAT_QR_CODE && !it.rawValue.isNullOrBlank()
                                    }
                                    val raw = qr?.rawValue
                                    if (raw != null && !detectedFlag.value) {
                                        detectedFlag.value = true
                                        onQrCodeDetected(raw)
                                    }
                                }
                                .addOnCompleteListener { imageProxy.close() }
                        } else {
                            imageProxy.close()
                        }
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
