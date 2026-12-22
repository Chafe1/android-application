package com.ams.attendance.presentation.student

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AttendanceRingGauge
import com.ams.attendance.core.design.components.AttendanceStatusChip
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.HeroNavyBanner
import com.ams.attendance.core.design.components.MetricCard
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.core.utils.LocalizationStrings
import com.example.R

@Composable
fun StudentDashboardScreen(
    viewModel: StudentViewModel,
    onScanQr: () -> Unit,
    onCheckLocation: () -> Unit,
    onViewCourses: () -> Unit,
    onViewHistory: () -> Unit,
    onViewStats: () -> Unit,
    onCourseClick: (String) -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onDigitalId: () -> Unit = {},
    onTimetable: () -> Unit = {},
    onBadges: () -> Unit = {},
    onAiInsights: () -> Unit = {},
    onAiAssistant: () -> Unit = {},
    activeTenantName: String? = null,
    language: String = "English"
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val user = state.user
    val ext = AMSThemeDefaults.colors
    val labels = LocalizationStrings.forLanguage(language)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTenantName ?: user?.departmentName ?: "Student Portal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${labels.helloGreeting}, ${user?.fullName?.substringBefore(" ") ?: "Student"}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Row {
                    IconButton(
                        onClick = onNotifications,
                        modifier = Modifier.testTag("student_notifications_button")
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.cd_notifications))
                    }
                    IconButton(
                        onClick = onSettings,
                        modifier = Modifier.testTag("student_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                }
            }
        }

        item { DemoModeBanner() }

        item {
            HeroNavyBanner {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = user?.institutionalId ?: "STUDENT",
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = user?.semesterName ?: "Current Semester",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.courseStats.size} classes this term",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.navyMutedText
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        AMSPrimaryButton(
                            text = "Check In with QR",
                            icon = Icons.Rounded.QrCodeScanner,
                            onClick = onScanQr,
                            testTag = "student_quick_scan_button"
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    AttendanceRingGauge(
                        percentage = state.overallPercentage,
                        label = "Overall",
                        size = 104.dp,
                        strokeWidth = 10.dp,
                        trackColor = Color.White.copy(alpha = 0.18f),
                        textColor = Color.White,
                        subtitleColor = ext.navyMutedText
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Attended",
                    value = state.classesAttended.toString(),
                    icon = Icons.Rounded.CheckCircle,
                    accentColor = ext.success,
                    modifier = Modifier.weight(1f),
                    onClick = onViewHistory
                )
                MetricCard(
                    title = "Missed",
                    value = state.classesMissed.toString(),
                    icon = Icons.Rounded.Cancel,
                    accentColor = ext.danger,
                    modifier = Modifier.weight(1f),
                    onClick = onViewHistory
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AMSSecondaryButton(
                        text = labels.timetable,
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = onTimetable,
                        modifier = Modifier.weight(1f),
                        testTag = "student_quick_timetable_button"
                    )
                    AMSSecondaryButton(
                        text = labels.digitalId,
                        icon = Icons.Rounded.Badge,
                        onClick = onDigitalId,
                        modifier = Modifier.weight(1f),
                        testTag = "student_quick_id_button"
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        AssistChip(
                            onClick = onCheckLocation,
                            label = { Text(labels.location) },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, null, Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("student_quick_location_button")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onBadges,
                            label = { Text(labels.badges) },
                            leadingIcon = { Icon(Icons.Rounded.EmojiEvents, null, Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onViewStats,
                            label = { Text("Stats") },
                            leadingIcon = { Icon(Icons.Rounded.Analytics, null, Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("student_quick_stats_button")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onAiAssistant,
                            label = { Text(labels.aiAssistant) },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onAiInsights,
                            label = { Text(labels.aiInsights) },
                            leadingIcon = { Icon(Icons.Rounded.Insights, null, Modifier.size(18.dp)) }
                        )
                    }
                }
            }
        }

        if (state.activeSessions.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Open for Check-In",
                    actionText = "Scan",
                    onActionClick = onScanQr
                )
            }
            items(state.activeSessions, key = { it.id }) { session ->
                AMSCard(
                    onClick = {
                        viewModel.simulateScanActiveSession(session)
                        onScanQr()
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CodeBadge(session.courseCode)
                        StatusPill(
                            text = "LIVE",
                            containerColor = ext.successContainer,
                            contentColor = ext.onSuccessContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(session.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ends ${DateTimeUtils.formatTime(session.endTimeMillis)} • ${session.lecturerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (session.requiresLocation) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Location check requested on submission",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Your Classes",
                actionText = "See All",
                onActionClick = onViewCourses
            )
        }
        items(state.courseStats.take(3), key = { it.course.id }) { stat ->
            AMSCard(onClick = { onCourseClick(stat.course.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CodeBadge(stat.course.code)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stat.course.room,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(stat.course.title, style = MaterialTheme.typography.titleMedium)
                        Text(stat.course.schedule, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AttendanceRingGauge(
                        percentage = stat.attendancePercentage,
                        label = "Rate",
                        size = 56.dp,
                        strokeWidth = 6.dp
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Recent Activity",
                actionText = "See All",
                onActionClick = onViewHistory
            )
        }
        if (state.records.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No attendance recorded yet",
                    message = "Scan your first lecture QR code to start tracking your record."
                )
            }
        } else {
            items(state.records.take(4), key = { it.id }) { rec ->
                AMSCard(onClick = onViewHistory, contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rec.courseCode} • ${rec.courseTitle}", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                "${DateTimeUtils.formatDateTime(rec.markedAtMillis)} • ${rec.verificationStatus.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        AttendanceStatusChip(rec.status)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
