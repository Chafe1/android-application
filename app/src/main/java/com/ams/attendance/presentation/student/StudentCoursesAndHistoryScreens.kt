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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.ams.attendance.core.design.components.BarChartView
import com.ams.attendance.core.design.components.ChartBarDatum
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.ConfirmActionDialog
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.HorizontalPercentageRow
import com.ams.attendance.core.design.components.InitialsAvatar
import com.ams.attendance.core.design.components.UserAvatar
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.components.TrendLineChart
import com.ams.attendance.core.design.components.VerificationBadge
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.presentation.auth.AuthViewModel
import java.util.Locale

@Composable
fun StudentCoursesScreen(
    viewModel: StudentViewModel,
    onCourseClick: (String) -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val ext = AMSThemeDefaults.colors

    val filtered = remember(state.courseStats, query) {
        if (query.isBlank()) state.courseStats
        else state.courseStats.filter {
            it.course.code.contains(query, ignoreCase = true) ||
                it.course.title.contains(query, ignoreCase = true) ||
                it.course.lecturerName.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = { AMSTopBar(title = "Courses", subtitle = "${state.courseStats.size} classes") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AMSSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search classes…",
                    testTag = "student_course_search"
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No classes found",
                        message = "Try another search."
                    )
                }
            } else {
                items(filtered, key = { it.course.id }) { stat ->
                    val statusColor = when {
                        stat.attendancePercentage >= AppConstants.ATTENDANCE_GOOD_THRESHOLD -> ext.successContainer to ext.onSuccessContainer
                        stat.attendancePercentage >= AppConstants.ATTENDANCE_WARNING_THRESHOLD -> ext.warningContainer to ext.onWarningContainer
                        else -> ext.dangerContainer to ext.onDangerContainer
                    }
                    val statusText = when {
                        stat.attendancePercentage >= AppConstants.ATTENDANCE_GOOD_THRESHOLD -> "Good Standing"
                        stat.attendancePercentage >= AppConstants.ATTENDANCE_WARNING_THRESHOLD -> "Watch"
                        else -> "At Risk"
                    }
                    AMSCard(onClick = { onCourseClick(stat.course.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CodeBadge(stat.course.code)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${stat.course.creditHours} Credits",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(statusText, statusColor.first, statusColor.second)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(stat.course.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(stat.course.lecturerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stat.course.schedule, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalPercentageRow(
                            label = "Attendance",
                            subtitle = "${stat.attendedCount} present · ${stat.absentCount} missed",
                            percentage = stat.attendancePercentage
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentCourseDetailScreen(
    courseId: String,
    viewModel: StudentViewModel,
    onBack: () -> Unit,
    onScanQr: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val stat = state.courseStats.firstOrNull { it.course.id == courseId }
    val records = state.records.filter { it.courseId == courseId }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = stat?.course?.code ?: "Course Detail",
                subtitle = stat?.course?.title,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (stat == null) {
            EmptyStateView(
                title = "Course not found",
                message = "Return to your course list and try again.",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AMSCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CodeBadge(stat.course.code)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stat.course.title, style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stat.course.lecturerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AttendanceRingGauge(percentage = stat.attendancePercentage, label = "Rate", size = 76.dp, strokeWidth = 8.dp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stat.course.schedule, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Room, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stat.course.room, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    AMSPrimaryButton(
                        text = "Scan QR",
                        onClick = onScanQr,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item { SectionHeader("History (${records.size})") }
            if (records.isEmpty()) {
                item { EmptyStateView("No records yet", "Nothing logged yet.") }
            } else {
                items(records, key = { it.id }) { rec ->
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(DateTimeUtils.formatDate(rec.markedAtMillis), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${DateTimeUtils.formatTime(rec.markedAtMillis)} • ${rec.verificationStatus.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AttendanceStatusChip(rec.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentHistoryScreen(
    viewModel: StudentViewModel
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf<AttendanceStatus?>(null) }
    var selectedCourseCode by rememberSaveable { mutableStateOf<String?>(null) }
    var inspectedRecord by remember { mutableStateOf<AttendanceRecord?>(null) }

    val courseCodes = remember(state.courseStats) { state.courseStats.map { it.course.code } }
    val filtered = remember(state.records, query, selectedStatus, selectedCourseCode) {
        state.records.filter { rec ->
            (selectedStatus == null || rec.status == selectedStatus) &&
                (selectedCourseCode == null || rec.courseCode == selectedCourseCode) &&
                (query.isBlank() ||
                    rec.courseCode.contains(query, ignoreCase = true) ||
                    rec.courseTitle.contains(query, ignoreCase = true) ||
                    rec.lecturerName.contains(query, ignoreCase = true))
        }
    }

    Scaffold(
        topBar = { AMSTopBar(title = "History", subtitle = "${filtered.size} items") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AMSSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search history…",
                    testTag = "history_search_input"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text("All Statuses") }
                        )
                    }
                    items(AttendanceStatus.entries) { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = if (selectedStatus == status) null else status },
                            label = { Text(status.label) }
                        )
                    }
                }
            }
            if (courseCodes.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCourseCode == null,
                                onClick = { selectedCourseCode = null },
                                label = { Text("All Courses") }
                            )
                        }
                        items(courseCodes) { code ->
                            FilterChip(
                                selected = selectedCourseCode == code,
                                onClick = { selectedCourseCode = if (selectedCourseCode == code) null else code },
                                label = { Text(code) }
                            )
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Nothing found",
                        message = "Try clearing filters."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    AMSCard(onClick = { inspectedRecord = rec }, contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CodeBadge(rec.courseCode)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(DateTimeUtils.formatDate(rec.markedAtMillis), style = MaterialTheme.typography.bodySmall)
                            }
                            AttendanceStatusChip(rec.status)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rec.courseTitle, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "${rec.lecturerName} • ${DateTimeUtils.formatTime(rec.markedAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        VerificationBadge(rec.verificationStatus)
                    }
                }
            }
        }
    }

    inspectedRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { inspectedRecord = null },
            title = { Text("${rec.courseCode} Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(rec.courseTitle, style = MaterialTheme.typography.titleSmall)
                    Text("Lecturer: ${rec.lecturerName}", style = MaterialTheme.typography.bodySmall)
                    Text("When: ${DateTimeUtils.formatDateTime(rec.markedAtMillis)}", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${rec.status.label}", style = MaterialTheme.typography.bodySmall)
                    Text("Check: ${rec.verificationStatus.label}", style = MaterialTheme.typography.bodySmall)
                    if (!rec.note.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(rec.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedRecord = null }) { Text("Close") }
            },
            shape = RoundedCornerShape(22.dp)
        )
    }
}

@Composable
fun StudentStatisticsScreen(
    viewModel: StudentViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    Scaffold(
        topBar = { AMSTopBar(title = "Stats", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AMSCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Overall", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${state.classesAttended} attended · ${state.classesMissed} missed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AttendanceRingGauge(percentage = state.overallPercentage, label = "Overall", size = 96.dp, strokeWidth = 10.dp)
                    }
                }
            }
            item {
                AMSCard {
                    SectionHeader("By Class")
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.courseStats.forEach { stat ->
                            HorizontalPercentageRow(
                                label = "${stat.course.code} — ${stat.course.title}",
                                subtitle = "${stat.attendedCount} present · ${stat.absentCount} missed",
                                percentage = stat.attendancePercentage
                            )
                        }
                    }
                }
            }
            item {
                AMSCard {
                    SectionHeader("Weekly Trend")
                    Spacer(modifier = Modifier.height(12.dp))
                    TrendLineChart(
                        data = state.weeklyTrends.map {
                            ChartBarDatum(it.label, it.percentage.toFloat(), MaterialTheme.colorScheme.primary)
                        },
                        lineColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
            item {
                AMSCard {
                    SectionHeader("Monthly Attendance")
                    Spacer(modifier = Modifier.height(12.dp))
                    BarChartView(
                        data = state.monthlyTrends.map {
                            val color = if (it.percentage >= 85.0) ext.success else MaterialTheme.colorScheme.primary
                            ChartBarDatum(it.label, it.percentage.toFloat(), color)
                        },
                        height = 150.dp
                    )
                }
            }
        }
    }
}

@Composable
fun StudentProfileScreen(
    authViewModel: AuthViewModel,
    onChangePassword: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    var showEditDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { AMSTopBar(title = "Student Profile") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AMSCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(fullName = user?.fullName ?: "Student", avatarUrl = user?.avatarUrl, size = 64.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user?.fullName ?: "Student", style = MaterialTheme.typography.titleLarge)
                            Text(user?.institutionalId ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(user?.departmentName ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileInfoRow("Email", user?.email ?: "")
                    ProfileInfoRow("Phone", user?.phone ?: "")
                    ProfileInfoRow("Program", user?.program ?: "B.Sc. Computer Science")
                    ProfileInfoRow("Semester", user?.semesterName ?: "First Semester 2026/2027")
                    Spacer(modifier = Modifier.height(12.dp))
                    AMSSecondaryButton(
                        text = "Edit Profile & Photo",
                        icon = Icons.Rounded.Edit,
                        onClick = { showEditDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "profile_edit_button"
                    )
                }
            }
            item {
                AMSCard(contentPadding = 4.dp) {
                    ProfileActionRow(
                        label = "Change Password",
                        icon = Icons.Rounded.Lock,
                        onClick = onChangePassword
                    )
                    HorizontalDivider()
                    ProfileActionRow(
                        label = "Preferences & Theme",
                        icon = Icons.Rounded.Settings,
                        onClick = onSettings
                    )
                    HorizontalDivider()
                    ProfileActionRow(
                        label = "Log Out",
                        icon = Icons.Rounded.Logout,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showLogoutDialog = true }
                    )
                }
            }
        }
    }

    if (showEditDialog && user != null) {
        var name by remember { mutableStateOf(user!!.fullName) }
        var phone by remember { mutableStateOf(user!!.phone) }
        var avatarUrl by remember { mutableStateOf(user!!.avatarUrl ?: "") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile & Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AMSTextField(value = name, onValueChange = { name = it }, label = "Full Name", leadingIcon = Icons.Rounded.Person)
                    AMSTextField(value = phone, onValueChange = { phone = it }, label = "Phone Number", leadingIcon = Icons.Rounded.LocationOn)
                    AMSTextField(value = avatarUrl, onValueChange = { avatarUrl = it }, label = "Profile Image URL (https://...)", leadingIcon = Icons.Rounded.Edit)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200" }) {
                            Text("Preset 1", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=200" }) {
                            Text("Preset 2", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { avatarUrl = "" }) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !authState.isLoading,
                    onClick = { authViewModel.updateProfile(name, phone, avatarUrl.ifBlank { null }) { showEditDialog = false } }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
            shape = RoundedCornerShape(22.dp)
        )
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Log out?",
            message = "You'll return to sign in.",
            confirmText = "Log Out",
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                authViewModel.logout(onLogout)
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun ProfileActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        }
    }
}
