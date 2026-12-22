package com.ams.attendance.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSearchBar
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.components.AMSTextField
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.AttendanceStatusChip
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.components.VerificationBadge
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.Department
import com.ams.attendance.domain.models.Semester
import com.ams.attendance.presentation.auth.FeedbackBanner

@Composable
fun AdminAcademicsScreen(viewModel: AdminViewModel) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDeptDialog by remember { mutableStateOf(false) }
    var editingDept by remember { mutableStateOf<Department?>(null) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showSemesterDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { AMSTopBar(title = "Academics") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> { editingDept = null; showDeptDialog = true }
                        1 -> { editingCourse = null; showCourseDialog = true }
                        else -> showSemesterDialog = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add item")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Departments") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Courses") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Semesters") })
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                feedback.message?.let { item { FeedbackBanner(it, isError = false) } }
                when (selectedTab) {
                    0 -> {
                        items(state.departments, key = { it.id }) { dept ->
                            AMSCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CodeBadge(dept.code)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(dept.name, style = MaterialTheme.typography.titleMedium)
                                    }
                                    IconButton(onClick = { editingDept = dept; showDeptDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit department")
                                    }
                                }
                                Text("HOD: ${dept.headOfDepartment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "${dept.studentCount} students • ${dept.lecturerCount} lecturers • ${dept.courseCount} courses",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    1 -> {
                        items(state.courses, key = { it.id }) { course ->
                            AMSCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CodeBadge(course.code)
                                    IconButton(onClick = { editingCourse = course; showCourseDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit course")
                                    }
                                }
                                Text(course.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${course.creditHours} credits • ${course.departmentName} • ${course.lecturerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    else -> {
                        items(state.semesters, key = { it.id }) { sem ->
                            AMSCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sem.name, style = MaterialTheme.typography.titleMedium)
                                        Text(sem.academicYear, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("${sem.startDate} → ${sem.endDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (sem.isActive) {
                                        StatusPill("Active Term", ext.successContainer, ext.onSuccessContainer)
                                    } else {
                                        TextButton(onClick = { viewModel.setActiveSemester(sem.id) }) {
                                            Text("Set Active")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(64.dp)) }
            }
        }
    }

    if (showDeptDialog) {
        var code by remember { mutableStateOf(editingDept?.code ?: "") }
        var name by remember { mutableStateOf(editingDept?.name ?: "") }
        var hod by remember { mutableStateOf(editingDept?.headOfDepartment ?: "") }
        AlertDialog(
            onDismissRequest = { showDeptDialog = false },
            title = { Text(if (editingDept == null) "Add Department" else "Edit Department") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AMSTextField(value = code, onValueChange = { code = it }, label = "Code (e.g., PHY)")
                    AMSTextField(value = name, onValueChange = { name = it }, label = "Department Name")
                    AMSTextField(value = hod, onValueChange = { hod = it }, label = "Head of Department")
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.upsertDepartment(
                        Department(
                            id = editingDept?.id ?: "",
                            code = code.trim().uppercase(),
                            name = name.trim(),
                            headOfDepartment = hod.trim().ifBlank { "TBD" },
                            studentCount = editingDept?.studentCount ?: 0,
                            lecturerCount = editingDept?.lecturerCount ?: 0,
                            courseCount = editingDept?.courseCount ?: 0,
                            averageAttendance = editingDept?.averageAttendance ?: 85.0
                        )
                    )
                    showDeptDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDeptDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(22.dp)
        )
    }

    if (showCourseDialog) {
        var code by remember { mutableStateOf(editingCourse?.code ?: "") }
        var title by remember { mutableStateOf(editingCourse?.title ?: "") }
        var credits by remember { mutableStateOf((editingCourse?.creditHours ?: 3).toString()) }
        var deptId by remember { mutableStateOf(editingCourse?.departmentId ?: state.departments.firstOrNull()?.id ?: "dept_cs") }
        var lecturerId by remember { mutableStateOf(editingCourse?.lecturerId ?: state.lecturers.firstOrNull()?.id ?: "lec_01") }
        AlertDialog(
            onDismissRequest = { showCourseDialog = false },
            title = { Text(if (editingCourse == null) "Add Course" else "Edit Course") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AMSTextField(value = code, onValueChange = { code = it }, label = "Course Code")
                    AMSTextField(value = title, onValueChange = { title = it }, label = "Course Title")
                    AMSTextField(value = credits, onValueChange = { credits = it }, label = "Credit Hours")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.departments.forEach { d ->
                            FilterChip(selected = deptId == d.id, onClick = { deptId = d.id }, label = { Text(d.code) })
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.lecturers.forEach { l ->
                            FilterChip(
                                selected = lecturerId == l.id,
                                onClick = { lecturerId = l.id },
                                label = { Text(l.fullName.substringAfter(" ").take(12)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val dept = state.departments.firstOrNull { it.id == deptId }
                    val lec = state.lecturers.firstOrNull { it.id == lecturerId }
                    val activeSem = state.semesters.firstOrNull { it.isActive }
                    viewModel.upsertCourse(
                        Course(
                            id = editingCourse?.id ?: "",
                            code = code.trim().uppercase(),
                            title = title.trim(),
                            description = editingCourse?.description ?: "University course managed by Academic Registry.",
                            creditHours = credits.toIntOrNull()?.coerceIn(1, 6) ?: 3,
                            departmentId = deptId,
                            departmentName = dept?.name ?: "Computer Science",
                            semesterId = activeSem?.id ?: "sem_2026_1",
                            semesterName = activeSem?.name ?: "First Semester",
                            lecturerId = lecturerId,
                            lecturerName = lec?.fullName ?: "TBD",
                            schedule = editingCourse?.schedule ?: "Tue & Thu • 10:00 – 11:30",
                            room = editingCourse?.room ?: "Main Hall 101",
                            enrolledStudentIds = editingCourse?.enrolledStudentIds ?: listOf("stu_01")
                        )
                    )
                    showCourseDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCourseDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(22.dp)
        )
    }

    if (showSemesterDialog) {
        var year by remember { mutableStateOf("2026/2027") }
        var name by remember { mutableStateOf("Second Semester (Spring)") }
        var start by remember { mutableStateOf("2027-02-01") }
        var end by remember { mutableStateOf("2027-06-15") }
        AlertDialog(
            onDismissRequest = { showSemesterDialog = false },
            title = { Text("Add Academic Semester") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AMSTextField(value = year, onValueChange = { year = it }, label = "Academic Year")
                    AMSTextField(value = name, onValueChange = { name = it }, label = "Semester Name")
                    AMSTextField(value = start, onValueChange = { start = it }, label = "Start Date (YYYY-MM-DD)")
                    AMSTextField(value = end, onValueChange = { end = it }, label = "End Date (YYYY-MM-DD)")
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.upsertSemester(
                        Semester(id = "", academicYear = year, name = name, startDate = start, endDate = end, isActive = false)
                    )
                    showSemesterDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showSemesterDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(22.dp)
        )
    }
}

@Composable
fun AdminAttendanceAuditScreen(viewModel: AdminViewModel) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var query by rememberSaveable { mutableStateOf("") }
    var suspiciousOnly by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(state.records, query, suspiciousOnly) {
        state.records.filter { rec ->
            (!suspiciousOnly || rec.isSuspicious) &&
                (query.isBlank() ||
                    rec.courseCode.contains(query, true) ||
                    rec.studentName.contains(query, true) ||
                    rec.lecturerName.contains(query, true))
        }
    }

    Scaffold(
        topBar = { AMSTopBar(title = "Audit") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            feedback.message?.let { item { FeedbackBanner(it, isError = false) } }

            item { SectionHeader("Requests (${state.corrections.size})") }
            items(state.corrections, key = { it.id }) { cor ->
                AMSCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CodeBadge(cor.courseCode)
                        StatusPill(
                            text = cor.resolution,
                            containerColor = when (cor.resolution) {
                                "Approved" -> ext.successContainer
                                "Declined" -> ext.dangerContainer
                                else -> ext.warningContainer
                            },
                            contentColor = when (cor.resolution) {
                                "Approved" -> ext.onSuccessContainer
                                "Declined" -> ext.onDangerContainer
                                else -> ext.onWarningContainer
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${cor.studentName}: ${cor.previousStatus.label} → ${cor.proposedStatus.label}", style = MaterialTheme.typography.titleSmall)
                    Text("Requested by ${cor.requestedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Reason: ${cor.reason}", style = MaterialTheme.typography.bodySmall)
                    if (cor.resolution == "Pending") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AMSPrimaryButton(
                                text = "Approve",
                                onClick = { viewModel.resolveCorrection(cor.id, true) },
                                modifier = Modifier.weight(1f)
                            )
                            AMSSecondaryButton(
                                text = "Decline",
                                onClick = { viewModel.resolveCorrection(cor.id, false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item { SectionHeader("Records (${filtered.size})") }
            item {
                AMSSearchBar(query = query, onQueryChange = { query = it }, placeholder = "Search…")
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !suspiciousOnly, onClick = { suspiciousOnly = false }, label = { Text("All") })
                    FilterChip(selected = suspiciousOnly, onClick = { suspiciousOnly = true }, label = { Text("Flagged") })
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateView("Nothing found", "Try clearing filters.") }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.studentName} • ${rec.courseCode}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${rec.lecturerName} • ${DateTimeUtils.formatDateTime(rec.markedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AttendanceStatusChip(rec.status)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        VerificationBadge(rec.verificationStatus)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPermissionsScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    Scaffold(
        topBar = { AMSTopBar(title = "Roles", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.rolePermissions, key = { it.role.name }) { rp ->
                AMSCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(rp.role.label, style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(rp.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    rp.permissions.forEach { perm ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = ext.success)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(perm, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
