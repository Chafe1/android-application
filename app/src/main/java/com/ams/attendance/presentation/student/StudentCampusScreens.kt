package com.ams.attendance.presentation.student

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.design.typography.JetBrainsMono
import com.ams.attendance.core.utils.QrPayloadCodec
import com.ams.attendance.core.utils.SignedQrTokenPrototype
import com.ams.attendance.data.mock.EnterpriseMockData
import com.ams.attendance.domain.models.UniversityTenant
import com.ams.attendance.domain.usecases.ComputeAchievementBadgesUseCase
import com.ams.attendance.presentation.shared.SettingsViewModel
import kotlinx.coroutines.delay

@Composable
fun DigitalIdScreen(
    viewModel: StudentViewModel,
    activeTenant: UniversityTenant,
    onBack: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val user = state.user
    val ext = AMSThemeDefaults.colors
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowMillis = System.currentTimeMillis()
        }
    }

    val rotationWindow = SignedQrTokenPrototype.computeWindow(nowMillis)
    val rotationLeft = SignedQrTokenPrototype.secondsRemainingInWindow(nowMillis)
    val tenantPrimary = Color(activeTenant.primaryHex)
    val tenantAccent = Color(activeTenant.secondaryHex)

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Digital Student ID",
                subtitle = activeTenant.shortName,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DemoModeBanner("Preview ID card · Verification updates every 30 seconds.")

            if (user == null) {
                EmptyStateView("Not signed in", "Sign in as a student to display your digital identity.")
                return@Column
            }

            val idSig = remember(user.institutionalId, activeTenant.code, rotationWindow) {
                SignedQrTokenPrototype.signToken(activeTenant.code, user.institutionalId, rotationWindow)
            }
            val qrBitmap = remember(user.institutionalId, activeTenant.code, rotationWindow) {
                val content = "AMSID|${activeTenant.code}|${user.institutionalId}|$rotationWindow|$idSig"
                QrPayloadCodec.generateQrBitmap(content, sizePx = 560)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(tenantPrimary, tenantPrimary.copy(alpha = 0.88f), tenantAccent)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.School, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    activeTenant.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    "OFFICIAL DIGITAL STUDENT CARD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = Color(0xFF5EEAD4))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                user.fullName.split(" ").take(2).joinToString("") { it.take(1) }.uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                user.fullName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                user.departmentName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                user.program ?: "B.Sc. Computer Science",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("STUDENT ID", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Text(
                                user.institutionalId,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("SEMESTER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Text(
                                user.semesterName ?: "Spring 2027",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Rotating digital ID QR code",
                                modifier = Modifier.size(180.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Rotates in ${rotationLeft}s • Sig ${idSig}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = Color(0xFF0B1B3B)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("ACTIVE", ext.successContainer, ext.onSuccessContainer)
                    }
                }
            }

            AMSCard(contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Badge, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Card Details", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("School: ${activeTenant.shortName}", style = MaterialTheme.typography.bodySmall)
                Text("Email: ${user.email}", style = MaterialTheme.typography.bodySmall)
                Text("Attendance: ${String.format("%.1f%%", state.overallPercentage)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TimetableScreen(
    settingsViewModel: SettingsViewModel,
    onScanQr: () -> Unit,
    onOpenLocation: () -> Unit,
    onBack: () -> Unit
) {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    var selectedDay by rememberSaveable { mutableStateOf("Mon") }
    val reminderIds by settingsViewModel.classReminderCourseIds.collectAsStateWithLifecycle()
    val allSlots = remember { EnterpriseMockData.defaultTimetableSlots() }
    val daySlots = remember(selectedDay) { allSlots.filter { it.dayOfWeek == selectedDay } }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Timetable",
                subtitle = if (reminderIds.isEmpty()) null else "${reminderIds.size} reminder(s)",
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
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(days) { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(day) }
                        )
                    }
                }
            }

            if (daySlots.isEmpty()) {
                item {
                    EmptyStateView("No classes scheduled", "Enjoy your study day on $selectedDay.")
                }
            } else {
                items(daySlots, key = { it.id }) { slot ->
                    val enabled = slot.courseId in reminderIds
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CodeBadge(slot.courseCode)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "${slot.startTime} – ${slot.endTime}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(slot.courseTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            "${slot.lecturerName} • ${slot.room} (${slot.campusName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (enabled) "Reminder on" else "Remind me",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { settingsViewModel.toggleClassReminder(slot.courseId) }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AMSSecondaryButton(
                                text = "Scan QR",
                                icon = Icons.Rounded.QrCodeScanner,
                                onClick = onScanQr,
                                modifier = Modifier.weight(1f)
                            )
                            AMSSecondaryButton(
                                text = "Location",
                                icon = Icons.Rounded.LocationOn,
                                onClick = onOpenLocation,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BadgesScreen(
    viewModel: StudentViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors
    val badges = remember(state.overallPercentage, state.records, state.courseStats) {
        ComputeAchievementBadgesUseCase()(state.overallPercentage, state.records, state.courseStats)
    }
    val unlockedCount = badges.count { it.unlocked }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Badges",
                subtitle = "$unlockedCount / ${badges.size} earned",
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
            item {
                AMSCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = ext.warning,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Milestones", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${String.format("%.1f%%", state.overallPercentage)} · $unlockedCount/${badges.size} earned",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { SectionHeader("All Badges") }

            items(badges, key = { it.id }) { badge ->
                AMSCard(
                    containerColor = if (badge.unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (badge.unlocked) ext.successContainer else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (badge.unlocked) ext.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(badge.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                StatusPill(
                                    text = if (badge.unlocked) "Unlocked" else "Locked",
                                    containerColor = if (badge.unlocked) ext.successContainer else ext.infoContainer,
                                    contentColor = if (badge.unlocked) ext.onSuccessContainer else ext.onInfoContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                badge.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { badge.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (badge.unlocked) ext.success else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(badge.progressLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
