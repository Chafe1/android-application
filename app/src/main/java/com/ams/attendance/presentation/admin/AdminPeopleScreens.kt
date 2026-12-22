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
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSSearchBar
import com.ams.attendance.core.design.components.AMSTextField
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.InitialsAvatar
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.presentation.auth.FeedbackBanner

@Composable
fun AdminStudentsScreen(viewModel: AdminViewModel) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var query by rememberSaveable { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(state.students, query) {
        if (query.isBlank()) state.students
        else state.students.filter {
            it.fullName.contains(query, true) ||
                it.institutionalId.contains(query, true) ||
                it.departmentName.contains(query, true)
        }
    }

    Scaffold(
        topBar = { AMSTopBar(title = "Students", subtitle = "${state.students.size}") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingUser = null; showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("admin_add_student_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add student")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            feedback.message?.let { item { FeedbackBanner(it, isError = false) } }
            feedback.error?.let { item { FeedbackBanner(it, isError = true) } }
            item {
                AMSSearchBar(query = query, onQueryChange = { query = it }, placeholder = "Search students…")
            }
            if (filtered.isEmpty()) {
                item { EmptyStateView("No students found", "Try another search.") }
            } else {
                items(filtered, key = { it.id }) { stu ->
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialsAvatar(stu.fullName, size = 44.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stu.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(stu.institutionalId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "${stu.departmentName} • ${stu.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingUser = stu; showDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit student")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (stu.isActive) "Active" else "Deactivated",
                                containerColor = if (stu.isActive) ext.successContainer else ext.dangerContainer,
                                contentColor = if (stu.isActive) ext.onSuccessContainer else ext.onDangerContainer
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Active", style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = stu.isActive,
                                    onCheckedChange = { viewModel.toggleUserActive(stu.id) }
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }

    if (showDialog) {
        val defaultDept = state.departments.firstOrNull()
        var name by remember { mutableStateOf(editingUser?.fullName ?: "") }
        var email by remember { mutableStateOf(editingUser?.email ?: "") }
        var instId by remember { mutableStateOf(editingUser?.institutionalId ?: "STU/2026/0301") }
        var deptId by remember { mutableStateOf(editingUser?.departmentId ?: defaultDept?.id ?: "dept_cs") }
        var phone by remember { mutableStateOf(editingUser?.phone ?: "+234 800 555 0100") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingUser == null) "Add Student" else "Edit Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AMSTextField(value = name, onValueChange = { name = it }, label = "Full Name")
                    AMSTextField(value = email, onValueChange = { email = it }, label = "Email")
                    AMSTextField(value = instId, onValueChange = { instId = it }, label = "Student ID")
                    AMSTextField(value = phone, onValueChange = { phone = it }, label = "Phone")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.departments.forEach { d ->
                            FilterChip(
                                selected = deptId == d.id,
                                onClick = { deptId = d.id },
                                label = { Text(d.code) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val deptName = state.departments.firstOrNull { it.id == deptId }?.name ?: "Computer Science"
                    viewModel.upsertStudent(
                        User(
                            id = editingUser?.id ?: "",
                            fullName = name.trim(),
                            email = email.trim(),
                            role = UserRole.STUDENT,
                            institutionalId = instId.trim(),
                            phone = phone.trim(),
                            departmentId = deptId,
                            departmentName = deptName,
                            program = "B.Sc. $deptName",
                            semesterName = state.semesters.firstOrNull { it.isActive }?.name ?: "First Semester",
                            isActive = editingUser?.isActive ?: true
                        )
                    )
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(22.dp)
        )
    }
}

@Composable
fun AdminLecturersScreen(viewModel: AdminViewModel) {
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var query by rememberSaveable { mutableStateOf("") }
    var editingLecturer by remember { mutableStateOf<User?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var assignTarget by remember { mutableStateOf<User?>(null) }

    val filtered = remember(state.lecturers, query) {
        if (query.isBlank()) state.lecturers
        else state.lecturers.filter {
            it.fullName.contains(query, true) || it.departmentName.contains(query, true)
        }
    }

    Scaffold(
        topBar = { AMSTopBar(title = "Lecturers", subtitle = "${state.lecturers.size}") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingLecturer = null; showEditDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("admin_add_lecturer_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add lecturer")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            feedback.message?.let { item { FeedbackBanner(it, isError = false) } }
            feedback.error?.let { item { FeedbackBanner(it, isError = true) } }
            item {
                AMSSearchBar(query = query, onQueryChange = { query = it }, placeholder = "Search lecturers…")
            }
            items(filtered, key = { it.id }) { lec ->
                val assignedCount = state.courses.count { it.lecturerId == lec.id }
                AMSCard(contentPadding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        InitialsAvatar(lec.fullName, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lec.fullName, style = MaterialTheme.typography.titleSmall)
                            Text("${lec.institutionalId} • $assignedCount courses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(lec.departmentName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingLecturer = lec; showEditDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit lecturer")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (lec.isActive) "Active" else "Inactive",
                            containerColor = if (lec.isActive) ext.successContainer else ext.dangerContainer,
                            contentColor = if (lec.isActive) ext.onSuccessContainer else ext.onDangerContainer
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { assignTarget = lec }) {
                                Icon(Icons.Rounded.Book, null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Assign Course")
                            }
                            Switch(
                                checked = lec.isActive,
                                onCheckedChange = { viewModel.toggleUserActive(lec.id) }
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }

    if (showEditDialog) {
        val defaultDept = state.departments.firstOrNull()
        var name by remember { mutableStateOf(editingLecturer?.fullName ?: "") }
        var email by remember { mutableStateOf(editingLecturer?.email ?: "") }
        var instId by remember { mutableStateOf(editingLecturer?.institutionalId ?: "LEC/NEW/099") }
        var deptId by remember { mutableStateOf(editingLecturer?.departmentId ?: defaultDept?.id ?: "dept_cs") }
        var phone by remember { mutableStateOf(editingLecturer?.phone ?: "+234 800 555 0999") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (editingLecturer == null) "Add Lecturer" else "Edit Lecturer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AMSTextField(value = name, onValueChange = { name = it }, label = "Full Name")
                    AMSTextField(value = email, onValueChange = { email = it }, label = "Email")
                    AMSTextField(value = instId, onValueChange = { instId = it }, label = "Staff ID")
                    AMSTextField(value = phone, onValueChange = { phone = it }, label = "Phone")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.departments.forEach { d ->
                            FilterChip(selected = deptId == d.id, onClick = { deptId = d.id }, label = { Text(d.code) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val deptName = state.departments.firstOrNull { it.id == deptId }?.name ?: "Computer Science"
                    viewModel.upsertLecturer(
                        User(
                            id = editingLecturer?.id ?: "",
                            fullName = name.trim(),
                            email = email.trim(),
                            role = UserRole.LECTURER,
                            institutionalId = instId.trim(),
                            phone = phone.trim(),
                            departmentId = deptId,
                            departmentName = deptName,
                            isActive = editingLecturer?.isActive ?: true
                        )
                    )
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(22.dp)
        )
    }

    assignTarget?.let { lec ->
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text("Assign Course to ${lec.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.courses.forEach { course ->
                        AMSCard(
                            onClick = {
                                viewModel.assignLecturerToCourse(course.id, lec.id)
                                assignTarget = null
                            },
                            contentPadding = 10.dp
                        ) {
                            Text("${course.code} — ${course.title}", style = MaterialTheme.typography.titleSmall)
                            Text("Current: ${course.lecturerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { assignTarget = null }) { Text("Close") } },
            shape = RoundedCornerShape(22.dp)
        )
    }
}
