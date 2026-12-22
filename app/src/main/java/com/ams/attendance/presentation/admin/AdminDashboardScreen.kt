package com.ams.attendance.presentation.admin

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AttendanceRingGauge
import com.ams.attendance.core.design.components.BarChartView
import com.ams.attendance.core.design.components.ChartBarDatum
import com.ams.attendance.core.design.components.ConfirmActionDialog
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.HeroNavyBanner
import com.ams.attendance.core.design.components.HorizontalPercentageRow
import com.ams.attendance.core.design.components.MetricCard
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.TrendLineChart
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.example.R

@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onStudents: () -> Unit,
    onLecturers: () -> Unit,
    onAcademics: () -> Unit,
    onAudit: () -> Unit,
    onPermissions: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    onAiInsights: () -> Unit = {},
    onCampuses: () -> Unit = {},
    onCalendar: () -> Unit = {},
    onAuditLogs: () -> Unit = {},
    onEnterprise: () -> Unit = {},
    activeTenantName: String? = null
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val summary = state.summary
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
                        text = activeTenantName ?: "School Registry",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Overview",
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

        if (summary != null) {
            item {
                HeroNavyBanner {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Campus Attendance", style = MaterialTheme.typography.labelMedium, color = ext.navyMutedText)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${summary.activeSessions} open now",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                if (summary.suspiciousCount > 0) "${summary.suspiciousCount} to review" else "Everything looks good",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (summary.suspiciousCount > 0) Color(0xFFFDB022) else ext.navyMutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        AttendanceRingGauge(
                            percentage = summary.averageAttendancePercentage,
                            label = "Avg",
                            size = 94.dp,
                            strokeWidth = 10.dp,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            textColor = Color.White,
                            subtitleColor = ext.navyMutedText
                        )
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard("Students", summary.totalStudents.toString(), icon = Icons.Rounded.School, modifier = Modifier.weight(1f), onClick = onStudents)
                    MetricCard("Lecturers", summary.totalLecturers.toString(), icon = Icons.Rounded.Groups, accentColor = ext.success, modifier = Modifier.weight(1f), onClick = onLecturers)
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard("Courses", summary.totalCourses.toString(), icon = Icons.Rounded.Book, accentColor = ext.info, modifier = Modifier.weight(1f), onClick = onAcademics)
                    MetricCard("Needs Review", summary.suspiciousCount.toString(), icon = Icons.Rounded.Warning, accentColor = ext.danger, modifier = Modifier.weight(1f), onClick = onAudit)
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
                            label = { Text("Campuses") },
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
                            onClick = onAuditLogs,
                            label = { Text("Activity") },
                            leadingIcon = { Icon(Icons.Rounded.History, null, Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onEnterprise,
                            label = { Text("Schools") },
                            leadingIcon = { Icon(Icons.Rounded.Business, null, Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onPermissions,
                            label = { Text("Roles") },
                            leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, null, Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("admin_permissions_button")
                        )
                    }
                }
            }

            item {
                AMSCard {
                    SectionHeader("Monthly Attendance Trend")
                    Spacer(modifier = Modifier.height(12.dp))
                    TrendLineChart(
                        data = summary.monthlyTrends.map { ChartBarDatum(it.label, it.percentage.toFloat()) },
                        lineColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item {
                AMSCard {
                    SectionHeader("Department Comparison")
                    Spacer(modifier = Modifier.height(12.dp))
                    BarChartView(
                        data = summary.departmentComparisons.map {
                            val color = when {
                                it.averageAttendance >= 85 -> ext.success
                                it.averageAttendance >= 78 -> MaterialTheme.colorScheme.primary
                                else -> ext.warning
                            }
                            ChartBarDatum(it.code, it.averageAttendance.toFloat(), color)
                        },
                        height = 150.dp
                    )
                }
            }

            item {
                AMSCard {
                    SectionHeader("Course Attendance Statistics")
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        summary.courseStats.forEach { stat ->
                            HorizontalPercentageRow(
                                label = "${stat.course.code} • ${stat.course.title}",
                                subtitle = "${stat.course.lecturerName} • ${stat.totalSessions} records",
                                percentage = stat.attendancePercentage
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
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
