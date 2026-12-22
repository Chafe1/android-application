package com.ams.attendance.presentation.shared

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
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.constants.ApiConfig
import com.ams.attendance.core.constants.AppConstants
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.ConfirmActionDialog
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.design.theme.ThemeMode
import com.ams.attendance.core.utils.BiometricHelper
import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.core.utils.LocalizationStrings
import com.ams.attendance.domain.models.NotificationType
import com.ams.attendance.presentation.auth.AuthViewModel

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onBack: () -> Unit
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Notifications",
                subtitle = "${notifications.count { !it.isRead }} unread",
                onBack = onBack,
                actions = {
                    if (notifications.any { !it.isRead }) {
                        IconButton(onClick = { viewModel.markAllAsRead() }) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all as read")
                        }
                    }
                }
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
            if (notifications.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "All caught up",
                        message = "No new alerts right now."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { item ->
                    val (icon, tint) = when (item.type) {
                        NotificationType.SESSION_CREATED -> Icons.Rounded.QrCode2 to MaterialTheme.colorScheme.primary
                        NotificationType.ATTENDANCE_RECORDED -> Icons.Rounded.CheckCircle to ext.success
                        NotificationType.ATTENDANCE_REJECTED -> Icons.Rounded.ErrorOutline to ext.danger
                        NotificationType.ATTENDANCE_WARNING -> Icons.Rounded.Warning to ext.warning
                        NotificationType.COURSE_UPDATE,
                        NotificationType.SESSION_CLOSED -> Icons.Rounded.Info to ext.info
                    }
                    AMSCard(
                        onClick = { if (!item.isRead) viewModel.markAsRead(item.id) },
                        containerColor = if (item.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        contentPadding = 14.dp
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold))
                                    if (!item.isRead) {
                                        StatusPill("New", ext.infoContainer, ext.onInfoContainer)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(DateTimeUtils.formatDateTime(item.timestampMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    authViewModel: AuthViewModel,
    settingsViewModel: SettingsViewModel,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onOpenEnterprise: (() -> Unit)? = null,
    onOpenCalendar: (() -> Unit)? = null,
    onOpenAuditLogs: (() -> Unit)? = null,
    activeTenantName: String? = null
) {
    val context = LocalContext.current
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val notifEnabled by settingsViewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val language by settingsViewModel.language.collectAsStateWithLifecycle()
    val biometricEnabled by settingsViewModel.biometricLockEnabled.collectAsStateWithLifecycle()
    val labels = remember(language) { LocalizationStrings.forLanguage(language) }
    val bioStatus = remember(context) { BiometricHelper.checkAvailability(context) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { AMSTopBar(title = labels.settings, subtitle = activeTenantName, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            user?.let { u ->
                item {
                    AMSCard {
                        Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                        Text("${u.role.label} • ${u.institutionalId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                AMSCard {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { settingsViewModel.setThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }

            item {
                AMSCard {
                    Text("Preferences", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Class reminders & alerts", style = MaterialTheme.typography.titleSmall)
                                Text("Updates when sessions open", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = notifEnabled, onCheckedChange = { settingsViewModel.setNotificationsEnabled(it) })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Fingerprint, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("App lock", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (bioStatus.canAuthenticateNow) "Use fingerprint or face to unlock"
                                    else "Demo unlock available on this device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { settingsViewModel.setBiometricLockEnabled(it) }
                        )
                    }
                }
            }

            if (onOpenEnterprise != null || onOpenCalendar != null || onOpenAuditLogs != null) {
                item {
                    AMSCard(contentPadding = 4.dp) {
                        onOpenEnterprise?.let { open ->
                            TextButton(
                                onClick = open,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Business, null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("School & Branding", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        onOpenCalendar?.let { open ->
                            HorizontalDivider()
                            TextButton(
                                onClick = open,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(labels.calendar, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        onOpenAuditLogs?.let { open ->
                            HorizontalDivider()
                            TextButton(
                                onClick = open,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.History, null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Activity Log", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }

            item {
                AMSCard {
                    Text("Language", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LocalizationStrings.supportedLanguages) { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { settingsViewModel.setLanguage(lang) },
                                label = { Text(lang) }
                            )
                        }
                    }
                }
            }

            item {
                AMSCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PrivacyTip, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacy & About", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Your location is only checked when you mark attendance. All sample data stays on this device in demo mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Version ${AppConstants.APP_VERSION}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                AMSCard(contentPadding = 4.dp) {
                    TextButton(
                        onClick = onChangePassword,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Change Password", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    HorizontalDivider()
                    TextButton(
                        onClick = { showLogoutDialog = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Logout, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Log Out", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Log out?",
            message = "You will return to the sign-in screen.",
            confirmText = "Log Out",
            isDestructive = true,
            onConfirm = { showLogoutDialog = false; authViewModel.logout(onLogout) },
            onDismiss = { showLogoutDialog = false }
        )
    }
}
