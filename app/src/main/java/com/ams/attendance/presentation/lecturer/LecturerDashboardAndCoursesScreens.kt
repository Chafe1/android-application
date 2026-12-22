package com.ams.attendance.presentation.lecturer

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.AttendanceStatusChip
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.ConfirmActionDialog
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.HeroNavyBanner
import com.ams.attendance.core.design.components.InitialsAvatar
import com.ams.attendance.core.design.components.MetricCard
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.utils.DateTimeUtils
import com.example.R
import java.util.Locale

@Composable
fun LecturerDashboardScreen(
    viewModel: LecturerViewModel,
    onCreateSession: () -> Unit,
    onOpenQr: (String) -> Unit,
    onOpenMonitor: (String) -> Unit,
    onViewCourses: () -> Unit,
    onViewReports: () -> Unit,
    onCourseClick: (String) -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    onAiInsights: () -> Unit = {},
    onCampuses: () -> Unit = {},
    onCalendar: () -> Unit = {},
    activeTenantName: String? = null
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors
    var showLogoutDialog by remember { mutableStateOf(false) }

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
                        text = activeTenantName ?: "Lecturer Portal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = state.user?.fullName ?: "Lecturer",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Row {
                    IconButton(onClick = onNotifications) {
                        Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.cd_notifications))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(Icons.Rounded.Logout, contentDescription = "Log out")
                    }
                }
            }
        }

        item { DemoModeBanner() }

        item {
            HeroNavyBanner {
                Text(
                    text = state.user?.departmentName ?: "Department",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.navyMutedText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (state.activeSessions.size) {
                        0 -> "No classes open"
                        1 -> "1 class open now"
                        else -> "${state.activeSessions.size} classes open now"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Average turnout: ${String.format(Locale.US, "%.1f%%", state.todayAttendancePercentage)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.navyMutedText
                )
                Spacer(modifier = Modifier.height(14.dp))
                AMSPrimaryButton(
                    text = "Start a Class",
                    icon = Icons.Rounded.Add,
                    onClick = onCreateSession,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "lecturer_create_session_button"
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Courses",
                    value = state.courses.size.toString(),
                    icon = Icons.Rounded.Book,
                    modifier = Modifier.weight(1f),
                    onClick = onViewCourses
                )
                MetricCard(
                    title = "Students",
                    value = state.totalEnrolledStudents.toString(),
                    icon = Icons.Rounded.Groups,
                    accentColor = ext.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AssistChip(
                        onClick = onAiInsights,
                        label = { Text("Insights") },
                        leadingIcon = { Icon(Icons.Rounded.Insights, null, Modifier.size(18.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onCampuses,
                        label = { Text("Rooms") },
                        leadingIcon = { Icon(Icons.Rounded.Apartment, null, Modifier.size(18.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onCalendar,
                        label = { Text("Calendar") },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onViewReports,
                        label = { Text("Reports") },
                        leadingIcon = { Icon(Icons.Rounded.Analytics, null, Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("lecturer_quick_reports_button")
                    )
                }
            }
        }

        if (state.activeSessions.isNotEmpty()) {
            item { SectionHeader("Live Sessions") }
            items(state.activeSessions, key = { it.id }) { session ->
                val count = state.records.count { it.sessionId == session.id }
                AMSCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CodeBadge(session.courseCode)
                        StatusPill("LIVE • $count check-ins", ext.successContainer, ext.onSuccessContainer)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(session.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Expires ${DateTimeUtils.formatTime(session.endTimeMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AMSPrimaryButton(
                            text = "Show QR",
                            icon = Icons.Rounded.QrCode2,
                            onClick = { onOpenQr(session.id) },
                            modifier = Modifier.weight(1f),
                            testTag = "open_qr_${session.id}"
                        )
                        AMSSecondaryButton(
                            text = "Live Monitor",
                            onClick = { onOpenMonitor(session.id) },
                            modifier = Modifier.weight(1f),
                            testTag = "open_monitor_${session.id}"
                        )
                    }
                }
            }
        }

        item {
            SectionHeader("Assigned Courses", actionText = "View All", onActionClick = onViewCourses)
        }
        items(state.courses.take(3), key = { it.id }) { course ->
            AMSCard(onClick = { onCourseClick(course.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        CodeBadge(course.code)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(course.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${course.enrolledStudentIds.size} students • ${course.schedule}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { SectionHeader("Recent Activity") }
        items(state.records.take(4), key = { it.id }) { rec ->
            AMSCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rec.studentName} • ${rec.courseCode}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${DateTimeUtils.formatDateTime(rec.markedAtMillis)} • ${rec.verificationStatus.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AttendanceStatusChip(rec.status)
                }
            }
        }
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Log out?",
            message = "Return to sign-in screen?",
            confirmText = "Log Out",
            isDestructive = true,
            onConfirm = { showLogoutDialog = false; onLogout() },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
fun LecturerCoursesScreen(
    viewModel: LecturerViewModel,
    onCourseClick: (String) -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { AMSTopBar(title = "Assigned Courses", subtitle = "${state.courses.size} courses") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.courses.isEmpty()) {
                item { EmptyStateView("No assigned courses", "Assigned courses will appear here.") }
            } else {
                items(state.courses, key = { it.id }) { course ->
                    AMSCard(onClick = { onCourseClick(course.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CodeBadge(course.code)
                            Text(
                                "${course.enrolledStudentIds.size} Enrolled",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(course.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "${course.departmentName} • ${course.semesterName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${course.schedule} • ${course.room}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LecturerCourseDetailScreen(
    courseId: String,
    viewModel: LecturerViewModel,
    onBack: () -> Unit,
    onCreateSession: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val course = state.courses.firstOrNull { it.id == courseId }
    val enrolled = state.students.filter { course != null && it.id in course.enrolledStudentIds }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = course?.code ?: "Course Details",
                subtitle = course?.title,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (course == null) {
            EmptyStateView("Course not found", "Go back and select an assigned course.", Modifier.padding(innerPadding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AMSCard {
                    CodeBadge(course.code)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(course.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(course.description, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Room, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${course.room} • ${course.schedule}", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    AMSPrimaryButton(
                        text = "Start Attendance Session",
                        icon = Icons.Rounded.QrCode2,
                        onClick = onCreateSession,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item { SectionHeader("Enrolled Students (${enrolled.size})") }
            items(enrolled, key = { it.id }) { stu ->
                AMSCard(contentPadding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialsAvatar(fullName = stu.fullName, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stu.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(stu.institutionalId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(stu.departmentName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
