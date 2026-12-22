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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.AttendanceRingGauge
import com.ams.attendance.core.design.components.BarChartView
import com.ams.attendance.core.design.components.ChartBarDatum
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.LoadingStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.utils.ReportExporter
import com.ams.attendance.presentation.auth.FeedbackBanner
import java.util.Locale

@Composable
fun LecturerReportsScreen(
    viewModel: LecturerViewModel
) {
    val context = LocalContext.current
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var selectedPeriod by rememberSaveable { mutableStateOf("Weekly") }
    var selectedCourseId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var exportError by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPeriod, selectedCourseId) {
        val courseLabel = state.courses.firstOrNull { it.id == selectedCourseId }?.code ?: "All Assigned Courses"
        viewModel.loadReport(
            title = "$selectedPeriod Attendance Report",
            periodLabel = "$selectedPeriod • $courseLabel",
            courseId = selectedCourseId
        )
    }

    Scaffold(
        topBar = { AMSTopBar(title = "Reports") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Daily", "Weekly", "Course", "Student")) { p ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = { selectedPeriod = p },
                            label = { Text(p) }
                        )
                    }
                }
            }

            if (state.courses.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCourseId == null,
                                onClick = { selectedCourseId = null },
                                label = { Text("All Courses") }
                            )
                        }
                        items(state.courses, key = { it.id }) { c ->
                            FilterChip(
                                selected = selectedCourseId == c.id,
                                onClick = { selectedCourseId = if (selectedCourseId == c.id) null else c.id },
                                label = { Text(c.code) }
                            )
                        }
                    }
                }
            }

            exportMessage?.let { msg ->
                item { FeedbackBanner(msg, isError = exportError) }
            }

            val report = feedback.report
            if (feedback.isLoading && report == null) {
                item { LoadingStateView("Building report…") }
            } else if (report != null) {
                item {
                    AMSCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(report.title, style = MaterialTheme.typography.titleLarge)
                                Text(report.periodLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Total: ${report.totalRecords}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${report.presentCount} present · ${report.absentCount} absent",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AttendanceRingGauge(percentage = report.overallPercentage, label = "Rate", size = 90.dp, strokeWidth = 9.dp)
                        }
                    }
                }

                item {
                    AMSCard {
                        SectionHeader("Status Distribution")
                        Spacer(modifier = Modifier.height(12.dp))
                        val total = report.totalRecords.coerceAtLeast(1).toFloat()
                        BarChartView(
                            data = listOf(
                                ChartBarDatum("Present", report.presentCount * 100f / total, ext.success),
                                ChartBarDatum("Late", report.lateCount * 100f / total, ext.warning),
                                ChartBarDatum("Absent", report.absentCount * 100f / total, ext.danger),
                                ChartBarDatum("Pending", report.pendingCount * 100f / total, ext.info),
                                ChartBarDatum("Rejected", report.rejectedCount * 100f / total, ext.danger)
                            ),
                            height = 140.dp
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AMSPrimaryButton(
                            text = "Export PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            onClick = {
                                ReportExporter.exportPdf(
                                    context = context,
                                    fileName = "ams_report_${selectedPeriod.lowercase()}",
                                    reportTitle = report.title,
                                    subtitle = report.periodLabel,
                                    records = report.records
                                ).onSuccess { uri ->
                                    exportError = false
                                    exportMessage = "PDF generated. Opening share sheet…"
                                    ReportExporter.shareFile(context, uri, "application/pdf", "Share Attendance PDF")
                                }.onFailure {
                                    exportError = true
                                    exportMessage = "Could not export PDF report."
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "export_pdf_button"
                        )
                        AMSSecondaryButton(
                            text = "Export CSV",
                            icon = Icons.Rounded.Description,
                            onClick = {
                                ReportExporter.exportCsv(
                                    context = context,
                                    fileName = "ams_report_${selectedPeriod.lowercase()}",
                                    records = report.records
                                ).onSuccess { uri ->
                                    exportError = false
                                    exportMessage = "CSV generated. Opening share sheet…"
                                    ReportExporter.shareFile(context, uri, "text/csv", "Share Attendance CSV")
                                }.onFailure {
                                    exportError = true
                                    exportMessage = "Could not export CSV report."
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "export_csv_button"
                        )
                    }
                }

                item { SectionHeader("Needs Review (${report.flaggedStudents.size})") }
                if (report.flaggedStudents.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "All on track",
                            message = "Everyone is above 70%."
                        )
                    }
                } else {
                    items(report.flaggedStudents, key = { it.studentId }) { stu ->
                        AMSCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stu.studentName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${stu.studentNumber} • ${stu.missedClasses} missed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = String.format(Locale.US, "%.1f%%", stu.percentage),
                                    containerColor = ext.dangerContainer,
                                    contentColor = ext.onDangerContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
