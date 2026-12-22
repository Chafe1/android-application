package com.ams.attendance.presentation.enterprise

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSTextField
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.CodeBadge
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.design.typography.JetBrainsMono
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.domain.models.CalendarEventType
import com.ams.attendance.domain.models.Classroom

@Composable
fun CampusManagementScreen(
    viewModel: EnterpriseViewModel,
    onBack: () -> Unit
) {
    val tenant by viewModel.activeTenant.collectAsStateWithLifecycle()
    val campuses by viewModel.campuses.collectAsStateWithLifecycle()
    val classrooms by viewModel.classrooms.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    var editingRoom by remember { mutableStateOf<Classroom?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Campuses & Rooms",
                subtitle = tenant.shortName,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (campuses.isNotEmpty()) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add classroom")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Campuses (${campuses.size})") }

            items(campuses, key = { it.id }) { campus ->
                AMSCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Apartment, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(campus.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "${campus.city} · ${campus.buildingCount} buildings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CodeBadge(campus.code)
                    }
                }
            }

            item { SectionHeader("Rooms (${classrooms.size})") }

            if (classrooms.isEmpty()) {
                item { EmptyStateView("No classrooms found", "Tap + to register a lecture hall or lab.") }
            } else {
                items(classrooms, key = { it.id }) { room ->
                    val (bg, fg) = when (room.status) {
                        "In Session" -> ext.infoContainer to ext.onInfoContainer
                        "Maintenance" -> ext.warningContainer to ext.onWarningContainer
                        else -> ext.successContainer to ext.onSuccessContainer
                    }
                    AMSCard(
                        onClick = { editingRoom = room },
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.MeetingRoom, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${room.building} • ${room.roomNumber}", style = MaterialTheme.typography.titleSmall)
                            }
                            StatusPill(room.status, bg, fg)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "${room.campusName} · ${room.capacity} seats",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog || editingRoom != null) {
        val target = editingRoom
        val defaultCampus = campuses.find { it.id == target?.campusId } ?: campuses.firstOrNull()
        var building by remember(target) { mutableStateOf(target?.building ?: "") }
        var roomNumber by remember(target) { mutableStateOf(target?.roomNumber ?: "") }
        var capacityStr by remember(target) { mutableStateOf((target?.capacity ?: 60).toString()) }
        var nfcUid by remember(target) { mutableStateOf(target?.nfcTagUid ?: "04:8F:12:44:9A:20:80") }
        var status by remember(target) { mutableStateOf(target?.status ?: "Available") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingRoom = null },
            title = { Text(if (target == null) "Add Classroom" else "Edit Classroom") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AMSTextField(value = building, onValueChange = { building = it }, label = "Building")
                    AMSTextField(value = roomNumber, onValueChange = { roomNumber = it }, label = "Room Number")
                    AMSTextField(value = capacityStr, onValueChange = { capacityStr = it.filter(Char::isDigit) }, label = "Capacity")
                    AMSTextField(value = nfcUid, onValueChange = { nfcUid = it }, label = "NFC Tag UID")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Available", "In Session", "Maintenance")) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = defaultCampus != null && building.isNotBlank() && roomNumber.isNotBlank(),
                    onClick = {
                        defaultCampus?.let { cmp ->
                            viewModel.saveClassroom(
                                existingId = target?.id ?: "",
                                campus = cmp,
                                building = building,
                                roomNumber = roomNumber,
                                capacity = capacityStr.toIntOrNull() ?: 60,
                                nfcTagUid = nfcUid,
                                status = status
                            )
                        }
                        showAddDialog = false
                        editingRoom = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingRoom = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AcademicCalendarScreen(
    viewModel: EnterpriseViewModel,
    onBack: () -> Unit
) {
    val tenant by viewModel.activeTenant.collectAsStateWithLifecycle()
    val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
    var selectedType by rememberSaveable { mutableStateOf<CalendarEventType?>(null) }
    val filtered = remember(events, selectedType) {
        if (selectedType == null) events else events.filter { it.type == selectedType }
    }
    val ext = AMSThemeDefaults.colors

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Calendar",
                subtitle = tenant.shortName,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("All") })
                    }
                    items(CalendarEventType.entries) { type ->
                        FilterChip(selected = selectedType == type, onClick = { selectedType = type }, label = { Text(type.label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateView("No events", "Nothing in this filter.") }
            } else {
                items(filtered, key = { it.id }) { ev ->
                    val (bg, fg) = when (ev.type) {
                        CalendarEventType.EXAM -> ext.dangerContainer to ext.onDangerContainer
                        CalendarEventType.DEADLINE -> ext.warningContainer to ext.onWarningContainer
                        CalendarEventType.HOLIDAY -> ext.successContainer to ext.onSuccessContainer
                        else -> ext.infoContainer to ext.onInfoContainer
                    }
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(ev.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                            StatusPill(ev.type.label, bg, fg)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ev.dateLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogsScreen(
    viewModel: EnterpriseViewModel,
    onBack: () -> Unit
) {
    val tenant by viewModel.activeTenant.collectAsStateWithLifecycle()
    val logs by viewModel.auditLogs.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Activity Log",
                subtitle = "${tenant.shortName} • ${logs.size} events",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                DemoModeBanner("Recent activity for ${tenant.shortName}.")
            }
            if (logs.isEmpty()) {
                item { EmptyStateView("Nothing yet", "Recent actions will appear here.") }
            } else {
                items(logs, key = { it.id }) { entry ->
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(entry.action, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                            }
                            Text(
                                DateTimeUtils.formatTime(entry.timestampMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "${entry.actorName} (${entry.actorRole})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EnterpriseConsoleScreen(
    viewModel: EnterpriseViewModel,
    onBack: () -> Unit
) {
    val activeTenant by viewModel.activeTenant.collectAsStateWithLifecycle()
    val tenants by viewModel.tenants.collectAsStateWithLifecycle()
    val integrations by viewModel.integrations.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Schools & Tools",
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
                DemoModeBanner("Preview · Each school stays separate.")
            }

            item { SectionHeader("Schools") }

            items(tenants, key = { it.id }) { tenant ->
                val isSelected = tenant.id == activeTenant.id
                AMSCard(
                    onClick = { viewModel.switchTenant(tenant.id) },
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(tenant.primaryHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tenant.code, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tenant.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(tenant.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active tenant", tint = ext.success)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(tenant.primaryHex))
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(tenant.secondaryHex))
                        )
                        Text(
                            "${tenant.subscriptionTier} • ${tenant.activeCampuses} campuses",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                val usage = (activeTenant.activeStudents.toFloat() / activeTenant.maxStudents.coerceAtLeast(1)).coerceIn(0f, 1f)
                AMSCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Business, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Plan", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(activeTenant.subscriptionTier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { usage },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${activeTenant.activeStudents} / ${activeTenant.maxStudents} seats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { SectionHeader("Connected Apps (${integrations.size})") }

            items(integrations, key = { it.id }) { item ->
                AMSCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Hub, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                        }
                        StatusPill(item.status, ext.infoContainer, ext.onInfoContainer)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
