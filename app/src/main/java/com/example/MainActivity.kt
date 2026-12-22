package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.app.AMSApplication
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSSecondaryButton
import com.ams.attendance.core.design.theme.AMSTheme
import com.ams.attendance.core.utils.BiometricHelper
import com.ams.attendance.navigation.AppNavigation
import com.ams.attendance.presentation.admin.AdminViewModel
import com.ams.attendance.presentation.auth.AuthViewModel
import com.ams.attendance.presentation.enterprise.EnterpriseViewModel
import com.ams.attendance.presentation.intelligence.IntelligenceViewModel
import com.ams.attendance.presentation.lecturer.LecturerViewModel
import com.ams.attendance.presentation.shared.NotificationsViewModel
import com.ams.attendance.presentation.shared.SettingsViewModel
import com.ams.attendance.presentation.student.StudentViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as AMSApplication).container

        setContent {
            val authViewModel = remember {
                AuthViewModel(container.authRepository, container.preferencesRepository)
            }
            val studentViewModel = remember {
                StudentViewModel(
                    container.authRepository,
                    container.courseRepository,
                    container.sessionRepository,
                    container.attendanceRepository
                )
            }
            val lecturerViewModel = remember {
                LecturerViewModel(
                    container.authRepository,
                    container.courseRepository,
                    container.sessionRepository,
                    container.attendanceRepository,
                    container.adminRepository,
                    container.reportRepository
                )
            }
            val adminViewModel = remember {
                AdminViewModel(
                    container.adminRepository,
                    container.courseRepository,
                    container.sessionRepository,
                    container.attendanceRepository
                )
            }
            val notificationsViewModel = remember {
                NotificationsViewModel(
                    container.authRepository,
                    container.notificationRepository
                )
            }
            val settingsViewModel = remember {
                SettingsViewModel(container.preferencesRepository)
            }
            val intelligenceViewModel = remember {
                IntelligenceViewModel(
                    container.authRepository,
                    container.courseRepository,
                    container.sessionRepository,
                    container.attendanceRepository,
                    container.adminRepository,
                    container.aiRepository
                )
            }
            val enterpriseViewModel = remember {
                EnterpriseViewModel(container.enterpriseRepository)
            }

            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val biometricEnabled by settingsViewModel.biometricLockEnabled.collectAsStateWithLifecycle()
            val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
            var isUnlocked by remember { mutableStateOf(false) }
            var bioMessage by remember { mutableStateOf<String?>(null) }
            val context = LocalContext.current

            AMSTheme(themeMode = themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        authViewModel = authViewModel,
                        studentViewModel = studentViewModel,
                        lecturerViewModel = lecturerViewModel,
                        adminViewModel = adminViewModel,
                        notificationsViewModel = notificationsViewModel,
                        settingsViewModel = settingsViewModel,
                        intelligenceViewModel = intelligenceViewModel,
                        enterpriseViewModel = enterpriseViewModel
                    )

                    if (biometricEnabled && currentUser != null && !isUnlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AMSCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Rounded.Fingerprint,
                                        contentDescription = "Biometric Lock",
                                        modifier = Modifier.size(56.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Locked",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        bioMessage ?: "Unlock to continue",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    AMSPrimaryButton(
                                        text = "Unlock",
                                        icon = Icons.Rounded.Fingerprint,
                                        onClick = {
                                            BiometricHelper.authenticate(
                                                context = context,
                                                onSuccess = {
                                                    bioMessage = null
                                                    isUnlocked = true
                                                },
                                                onError = { err -> bioMessage = err }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    AMSSecondaryButton(
                                        text = "Demo Unlock",
                                        onClick = {
                                            bioMessage = null
                                            isUnlocked = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
