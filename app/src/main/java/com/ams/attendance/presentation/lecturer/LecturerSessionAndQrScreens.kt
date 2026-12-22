package com.ams.attendance.presentation.lecturer

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.constants.AppConstants
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSearchBar
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AMSTextField
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.AttendanceRingGauge
import com.ams.attendance.core.design.components.AttendanceStatusChip
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.ConfirmActionDialog
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.components.VerificationBadge
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.design.typography.JetBrainsMono
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.core.utils.LocationHelper
import com.ams.attendance.core.utils.QrPayloadCodec
import com.ams.attendance.core.utils.QrSessionPayload
import com.ams.attendance.core.utils.SignedQrTokenPrototype
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.presentation.auth.FeedbackBanner
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CreateSessionScreen(
    viewModel: LecturerViewModel,
    onSessionCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    var selectedCourseId by rememberSaveable(state.courses) {
        mutableStateOf(state.courses.firstOrNull()?.id ?: "")
    }
    var title by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableIntStateOf(45) }
    var requiresLocation by rememberSaveable { mutableStateOf(true) }
    var allowedRadius by rememberSaveable { mutableIntStateOf(250) }
    var hallLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var hallLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var locationNote by rememberSaveable { mutableStateOf<String?>(null) }
    var isCapturingHall by remember { mutableStateOf(false) }
    var instructions by rememberSaveable { mutableStateOf("Scan before time runs out.") }

    val captureHallGps: () -> Unit = {
        scope.launch {
            isCapturingHall = true
            LocationHelper.fetchCurrentLocation(context)
                .onSuccess { loc ->
                    hallLat = loc.latitude
                    hallLng = loc.longitude
                    locationNote = "Room location saved"
                }
                .onFailure { err ->
                    locationNote = err.message ?: "GPS off · using campus center."
                }
            isCapturingHall = false
        }
    }

    val locPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) captureHallGps()
        else locationNote = "Location off · using campus center."
    }

    Scaffold(
        topBar = { AMSTopBar(title = "Start a Class") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Class", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.courses.forEach { course ->
                    FilterChip(
                        selected = selectedCourseId == course.id,
                        onClick = { selectedCourseId = course.id },
                        label = { Text(course.code) }
                    )
                }
            }

            AMSTextField(
                value = title,
                onValueChange = { title = it; viewModel.clearFeedback() },
                label = "Title",
                placeholder = "e.g., Week 5 Lecture",
                testTag = "create_session_title_input"
            )

            Text("How long?", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = duration == mins,
                        onClick = { duration = mins },
                        label = { Text("${mins}m") }
                    )
                }
            }

            AMSCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Check location", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Make sure students are nearby",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = requiresLocation, onCheckedChange = { requiresLocation = it })
                }
                if (requiresLocation) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Distance", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(50, 100, 150, 250, 500).forEach { meters ->
                            FilterChip(
                                selected = allowedRadius == meters,
                                onClick = { allowedRadius = meters },
                                label = { Text("${meters}m") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AMSSecondaryButton(
                        text = if (isCapturingHall) "Saving…" else "Use This Room",
                        icon = Icons.Rounded.MyLocation,
                        enabled = !isCapturingHall,
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) captureHallGps()
                            else locPermissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "lecturer_pin_hall_gps_button"
                    )
                    locationNote?.let { note ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AMSTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = "Note for students",
                singleLine = false,
                maxLines = 3
            )

            feedback.error?.let { FeedbackBanner(it, isError = true) }

            if (state.courses.isEmpty()) {
                FeedbackBanner(
                    "No courses are assigned to this lecturer yet. Sign in as an Admin on the web console to create or assign a course.",
                    isError = true
                )
            }

            AMSPrimaryButton(
                text = "Start & Show QR",
                icon = Icons.Rounded.QrCode2,
                loading = feedback.isLoading,
                enabled = state.courses.isNotEmpty() && selectedCourseId.isNotBlank() && title.isNotBlank(),
                onClick = {
                    viewModel.createSession(
                        courseId = selectedCourseId,
                        title = title,
                        durationMinutes = duration,
                        requiresLocation = requiresLocation,
                        instructions = instructions,
                        campusLatitude = hallLat,
                        campusLongitude = hallLng,
                        allowedRadiusMeters = allowedRadius.toDouble()
                    ) { created ->
                        title = ""
                        onSessionCreated(created.id)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "create_session_submit_button"
            )
        }
    }
}

@Composable
fun SessionQrDisplayScreen(
    sessionId: String,
    viewModel: LecturerViewModel,
    onBack: () -> Unit,
    onOpenMonitor: (String) -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val session = state.sessions.firstOrNull { it.id == sessionId }
    val ext = AMSThemeDefaults.colors
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showCloseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(sessionId) {
        while (true) {
            delay(1000)
            nowMillis = System.currentTimeMillis()
        }
    }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = session?.courseCode ?: "Class QR",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (session == null) {
            EmptyStateView("Not found", "Go back and try again.", Modifier.padding(innerPadding))
            return@Scaffold
        }

        val rotationWindow = SignedQrTokenPrototype.computeWindow(nowMillis)
        val rotationRemainingSec = SignedQrTokenPrototype.secondsRemainingInWindow(nowMillis)
        val currentSignature = remember(session.id, session.sessionToken, rotationWindow) {
            SignedQrTokenPrototype.signToken(session.id, session.sessionToken, rotationWindow)
        }

        val qrBitmap = remember(session.id, session.sessionToken, rotationWindow) {
            val payload = QrSessionPayload(
                version = AppConstants.QR_SCHEMA_VERSION,
                sessionId = session.id,
                courseCode = session.courseCode,
                token = session.sessionToken,
                issuedAtMillis = session.startTimeMillis,
                expiresAtMillis = session.endTimeMillis,
                requiresLocation = session.requiresLocation,
                rotationWindow = rotationWindow,
                signature = currentSignature
            )
            QrPayloadCodec.generateQrBitmap(QrPayloadCodec.encode(payload), sizePx = 680)
        }

        val remainingSec = if (session.isClosed) 0L else ((session.endTimeMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val isActive = !session.isClosed && remainingSec > 0L

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AMSCard(modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CodeBadge(session.courseCode)
                        StatusPill(
                            text = if (isActive) "ACTIVE" else "CLOSED",
                            containerColor = if (isActive) ext.successContainer else ext.dangerContainer,
                            contentColor = if (isActive) ext.onSuccessContainer else ext.onDangerContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(session.title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Text(
                        session.courseTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .size(256.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .border(2.dp, ext.cardBorder, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Session QR code for ${session.courseCode}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (isActive) MaterialTheme.colorScheme.primary else ext.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isActive) "Expires in ${DateTimeUtils.formatCountdown(remainingSec)}" else "Session Closed",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isActive) MaterialTheme.colorScheme.primary else ext.danger
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (isActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.infoContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = ext.onInfoContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New code in ${rotationRemainingSec}s",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                color = ext.onInfoContainer
                            )
                        }
                    }
                }
            }

            AMSPrimaryButton(
                text = "See Who Joined",
                onClick = { onOpenMonitor(session.id) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "qr_open_monitor_button"
            )

            if (isActive) {
                AMSSecondaryButton(
                    text = "End Class",
                    icon = Icons.Rounded.Close,
                    onClick = { showCloseDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "qr_close_session_button"
                )
            }
        }
    }

    if (showCloseDialog) {
        ConfirmActionDialog(
            title = "End class?",
            message = "Students won't be able to check in anymore.",
            confirmText = "End Class",
            isDestructive = true,
            onConfirm = {
                showCloseDialog = false
                viewModel.closeSession(sessionId)
            },
            onDismiss = { showCloseDialog = false }
        )
    }
}

@Composable
fun LiveAttendanceMonitorScreen(
    sessionId: String,
    viewModel: LecturerViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val session = state.sessions.firstOrNull { it.id == sessionId }
    val course = state.courses.firstOrNull { it.id == session?.courseId }
    val sessionRecords = state.records.filter { it.sessionId == sessionId }
    val ext = AMSThemeDefaults.colors

    var query by rememberSaveable { mutableStateOf("") }
    var correctionTarget by remember { mutableStateOf<AttendanceRecord?>(null) }

    val filtered = remember(sessionRecords, query) {
        if (query.isBlank()) sessionRecords
        else sessionRecords.filter {
            it.studentName.contains(query, ignoreCase = true) ||
                it.studentNumber.contains(query, ignoreCase = true)
        }
    }

    val totalEnrolled = course?.enrolledStudentIds?.size?.coerceAtLeast(1) ?: 1
    val presentCount = sessionRecords.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
    val pendingCount = sessionRecords.count { it.status == AttendanceStatus.PENDING }
    val absentEst = (totalEnrolled - sessionRecords.size).coerceAtLeast(0)
    val rate = (presentCount.toDouble() / totalEnrolled.toDouble()) * 100.0

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Live Class",
                subtitle = session?.courseCode,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            feedback.message?.let { msg ->
                item { FeedbackBanner(msg, isError = false) }
            }
            item {
                AMSCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Turnout", style = MaterialTheme.typography.titleMedium)
                            Text("Total: $totalEnrolled", style = MaterialTheme.typography.bodySmall)
                            Text("Here: $presentCount", style = MaterialTheme.typography.bodySmall, color = ext.success)
                            Text("Pending: $pendingCount", style = MaterialTheme.typography.bodySmall, color = ext.info)
                            Text("Missing: $absentEst", style = MaterialTheme.typography.bodySmall, color = ext.danger)
                        }
                        AttendanceRingGauge(percentage = rate, label = "Live", size = 90.dp, strokeWidth = 9.dp)
                    }
                }
            }
            item {
                AMSSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search students…"
                )
            }
            item { SectionHeader("Checked In (${filtered.size})") }
            if (filtered.isEmpty()) {
                item { EmptyStateView("No check-ins yet", "Students will appear as they scan.") }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.studentName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${rec.studentNumber} • ${DateTimeUtils.formatTime(rec.markedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AttendanceStatusChip(rec.status)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(rec.verificationStatus)
                            TextButton(onClick = { correctionTarget = rec }) {
                                Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }
                    }
                }
            }
        }
    }

    correctionTarget?.let { target ->
        var proposed by remember { mutableStateOf(AttendanceStatus.PRESENT) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { correctionTarget = null },
            title = { Text("Request Change") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.studentName} (${target.courseCode})", style = MaterialTheme.typography.titleSmall)
                    Text("Now: ${target.status.label}", style = MaterialTheme.typography.bodySmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.ABSENT)) { st ->
                            FilterChip(
                                selected = proposed == st,
                                onClick = { proposed = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    AMSTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = "Reason",
                        placeholder = "Short note…",
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestCorrection(target.id, proposed, reason)
                        correctionTarget = null
                    }
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { correctionTarget = null }) { Text("Cancel") }
            },
            shape = RoundedCornerShape(22.dp)
        )
    }
}
