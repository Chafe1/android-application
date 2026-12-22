package com.ams.attendance.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.presentation.admin.AdminAcademicsScreen
import com.ams.attendance.presentation.admin.AdminAttendanceAuditScreen
import com.ams.attendance.presentation.admin.AdminDashboardScreen
import com.ams.attendance.presentation.admin.AdminLecturersScreen
import com.ams.attendance.presentation.admin.AdminPermissionsScreen
import com.ams.attendance.presentation.admin.AdminStudentsScreen
import com.ams.attendance.presentation.admin.AdminViewModel
import com.ams.attendance.presentation.auth.AuthViewModel
import com.ams.attendance.presentation.auth.ChangePasswordScreen
import com.ams.attendance.presentation.auth.ForgotPasswordScreen
import com.ams.attendance.presentation.auth.LoginScreen
import com.ams.attendance.presentation.auth.OnboardingScreen
import com.ams.attendance.presentation.auth.ResetPasswordScreen
import com.ams.attendance.presentation.auth.SplashScreen
import com.ams.attendance.presentation.enterprise.AcademicCalendarScreen
import com.ams.attendance.presentation.enterprise.AuditLogsScreen
import com.ams.attendance.presentation.enterprise.CampusManagementScreen
import com.ams.attendance.presentation.enterprise.EnterpriseConsoleScreen
import com.ams.attendance.presentation.enterprise.EnterpriseViewModel
import com.ams.attendance.presentation.intelligence.AiCampusAssistantScreen
import com.ams.attendance.presentation.intelligence.AiInsightsScreen
import com.ams.attendance.presentation.intelligence.IntelligenceViewModel
import com.ams.attendance.presentation.lecturer.CreateSessionScreen
import com.ams.attendance.presentation.lecturer.LecturerCourseDetailScreen
import com.ams.attendance.presentation.lecturer.LecturerCoursesScreen
import com.ams.attendance.presentation.lecturer.LecturerDashboardScreen
import com.ams.attendance.presentation.lecturer.LecturerReportsScreen
import com.ams.attendance.presentation.lecturer.LecturerViewModel
import com.ams.attendance.presentation.lecturer.LiveAttendanceMonitorScreen
import com.ams.attendance.presentation.lecturer.SessionQrDisplayScreen
import com.ams.attendance.presentation.shared.NotificationsScreen
import com.ams.attendance.presentation.shared.NotificationsViewModel
import com.ams.attendance.presentation.shared.SettingsScreen
import com.ams.attendance.presentation.shared.SettingsViewModel
import com.ams.attendance.presentation.student.BadgesScreen
import com.ams.attendance.presentation.student.DigitalIdScreen
import com.ams.attendance.presentation.student.LocationCheckScreen
import com.ams.attendance.presentation.student.QrScannerScreen
import com.ams.attendance.presentation.student.StudentCourseDetailScreen
import com.ams.attendance.presentation.student.StudentCoursesScreen
import com.ams.attendance.presentation.student.StudentDashboardScreen
import com.ams.attendance.presentation.student.StudentHistoryScreen
import com.ams.attendance.presentation.student.StudentProfileScreen
import com.ams.attendance.presentation.student.StudentStatisticsScreen
import com.ams.attendance.presentation.student.StudentViewModel
import com.ams.attendance.presentation.student.TimetableScreen

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    studentViewModel: StudentViewModel,
    lecturerViewModel: LecturerViewModel,
    adminViewModel: AdminViewModel,
    notificationsViewModel: NotificationsViewModel,
    settingsViewModel: SettingsViewModel,
    intelligenceViewModel: IntelligenceViewModel,
    enterpriseViewModel: EnterpriseViewModel,
    navController: NavHostController = rememberNavController()
) {
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val activeTenant by enterpriseViewModel.activeTenant.collectAsStateWithLifecycle()
    val language by settingsViewModel.language.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val navItems = currentUser?.let { RoleNavigation.itemsFor(it.role) } ?: emptyList()
    val topLevelRoutes = navItems.map { it.route }.toSet()
    val showRoleNavChrome = currentUser != null && currentRoute in topLevelRoutes

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToLoginResetStack: () -> Unit = {
        navController.navigate(Routes.LOGIN) {
            popUpTo(0) { inclusive = true }
        }
    }

    // Prevent blank white screens if the session expires or logs out while on a role-guarded route.
    val publicRoutes = setOf(
        Routes.SPLASH,
        Routes.ONBOARDING,
        Routes.LOGIN,
        Routes.FORGOT_PASSWORD,
        Routes.RESET_PASSWORD
    )
    androidx.compose.runtime.LaunchedEffect(currentUser, currentRoute) {
        if (currentUser == null && currentRoute != null && currentRoute !in publicRoutes) {
            navigateToLoginResetStack()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showRoleNavChrome && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showRoleNavChrome && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SPLASH
                    ) {
                        // Entry & Auth
                        composable(Routes.SPLASH) {
                            SplashScreen(
                                onFinished = {
                                    val dest = when {
                                        currentUser != null -> RoleNavigation.startRouteFor(currentUser!!.role)
                                        else -> Routes.ONBOARDING
                                    }
                                    navController.navigate(dest) {
                                        popUpTo(Routes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.ONBOARDING) {
                            OnboardingScreen(
                                onComplete = {
                                    authViewModel.completeOnboarding()
                                    navController.navigate(Routes.LOGIN) {
                                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.LOGIN) {
                            LoginScreen(
                                viewModel = authViewModel,
                                onLoginSuccess = { user ->
                                    val target = RoleNavigation.startRouteFor(user.role)
                                    navController.navigate(target) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                    }
                                },
                                onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) }
                            )
                        }

                        composable(Routes.FORGOT_PASSWORD) {
                            ForgotPasswordScreen(
                                viewModel = authViewModel,
                                onBack = { navController.popBackStack() },
                                onCodeSent = { navController.navigate(Routes.RESET_PASSWORD) }
                            )
                        }

                        composable(Routes.RESET_PASSWORD) {
                            ResetPasswordScreen(
                                viewModel = authViewModel,
                                onBack = { navController.popBackStack() },
                                onDone = {
                                    navController.navigate(Routes.LOGIN) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.CHANGE_PASSWORD) {
                            ChangePasswordScreen(
                                viewModel = authViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Student destinations (guarded by role)
                        composable(Routes.STUDENT_DASHBOARD) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                StudentDashboardScreen(
                                    viewModel = studentViewModel,
                                    onScanQr = { navController.navigate(Routes.STUDENT_SCANNER) },
                                    onCheckLocation = { navController.navigate(Routes.STUDENT_LOCATION) },
                                    onViewCourses = { navigateToTopLevel(Routes.STUDENT_COURSES) },
                                    onViewHistory = { navigateToTopLevel(Routes.STUDENT_HISTORY) },
                                    onViewStats = { navController.navigate(Routes.STUDENT_STATS) },
                                    onCourseClick = { id -> navController.navigate(Routes.studentCourseDetail(id)) },
                                    onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                    onSettings = { navController.navigate(Routes.SETTINGS) },
                                    onDigitalId = { navController.navigate(Routes.STUDENT_DIGITAL_ID) },
                                    onTimetable = { navController.navigate(Routes.STUDENT_TIMETABLE) },
                                    onBadges = { navController.navigate(Routes.STUDENT_BADGES) },
                                    onAiInsights = { navController.navigate(Routes.AI_INSIGHTS) },
                                    onAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                    activeTenantName = activeTenant.name,
                                    language = language
                                )
                            }
                        }
                        composable(Routes.STUDENT_LOCATION) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                LocationCheckScreen(
                                    viewModel = studentViewModel,
                                    onBack = { navController.popBackStack() },
                                    onScanQr = { navController.navigate(Routes.STUDENT_SCANNER) }
                                )
                            }
                        }
                        composable(Routes.STUDENT_COURSES) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                StudentCoursesScreen(
                                    viewModel = studentViewModel,
                                    onCourseClick = { id -> navController.navigate(Routes.studentCourseDetail(id)) }
                                )
                            }
                        }
                        composable(
                            route = Routes.STUDENT_COURSE_DETAIL,
                            arguments = listOf(navArgument("courseId") { type = NavType.StringType; defaultValue = "" })
                        ) { entry ->
                            if (currentUser?.role == UserRole.STUDENT) {
                                val courseId = entry.arguments?.getString("courseId").orEmpty()
                                StudentCourseDetailScreen(
                                    courseId = courseId,
                                    viewModel = studentViewModel,
                                    onBack = { navController.popBackStack() },
                                    onScanQr = { navController.navigate(Routes.STUDENT_SCANNER) }
                                )
                            }
                        }
                        composable(Routes.STUDENT_SCANNER) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                QrScannerScreen(
                                    viewModel = studentViewModel,
                                    onBack = { navController.popBackStack() },
                                    onDone = { navigateToTopLevel(Routes.STUDENT_DASHBOARD) }
                                )
                            }
                        }
                        composable(Routes.STUDENT_HISTORY) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                StudentHistoryScreen(viewModel = studentViewModel)
                            }
                        }
                        composable(Routes.STUDENT_STATS) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                StudentStatisticsScreen(
                                    viewModel = studentViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                        composable(Routes.STUDENT_PROFILE) {
                            if (currentUser?.role == UserRole.STUDENT) {
                                StudentProfileScreen(
                                    authViewModel = authViewModel,
                                    onChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                                    onSettings = { navController.navigate(Routes.SETTINGS) },
                                    onLogout = navigateToLoginResetStack
                                )
                            }
                        }

                        // Lecturer destinations (guarded by role)
                        composable(Routes.LECTURER_DASHBOARD) {
                            if (currentUser?.role == UserRole.LECTURER) {
                                LecturerDashboardScreen(
                                    viewModel = lecturerViewModel,
                                    onCreateSession = { navigateToTopLevel(Routes.LECTURER_CREATE_SESSION) },
                                    onOpenQr = { id -> navController.navigate(Routes.lecturerSessionQr(id)) },
                                    onOpenMonitor = { id -> navController.navigate(Routes.lecturerLiveMonitor(id)) },
                                    onViewCourses = { navigateToTopLevel(Routes.LECTURER_COURSES) },
                                    onViewReports = { navigateToTopLevel(Routes.LECTURER_REPORTS) },
                                    onCourseClick = { id -> navController.navigate(Routes.lecturerCourseDetail(id)) },
                                    onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                    onSettings = { navController.navigate(Routes.SETTINGS) },
                                    onLogout = { authViewModel.logout(navigateToLoginResetStack) },
                                    onAiInsights = { navController.navigate(Routes.AI_INSIGHTS) },
                                    onCampuses = { navController.navigate(Routes.CAMPUS_MANAGEMENT) },
                                    onCalendar = { navController.navigate(Routes.ACADEMIC_CALENDAR) },
                                    activeTenantName = activeTenant.name
                                )
                            }
                        }
                        composable(Routes.LECTURER_COURSES) {
                            if (currentUser?.role == UserRole.LECTURER) {
                                LecturerCoursesScreen(
                                    viewModel = lecturerViewModel,
                                    onCourseClick = { id -> navController.navigate(Routes.lecturerCourseDetail(id)) }
                                )
                            }
                        }
                        composable(
                            route = Routes.LECTURER_COURSE_DETAIL,
                            arguments = listOf(navArgument("courseId") { type = NavType.StringType; defaultValue = "" })
                        ) { entry ->
                            if (currentUser?.role == UserRole.LECTURER) {
                                val courseId = entry.arguments?.getString("courseId").orEmpty()
                                LecturerCourseDetailScreen(
                                    courseId = courseId,
                                    viewModel = lecturerViewModel,
                                    onBack = { navController.popBackStack() },
                                    onCreateSession = { navigateToTopLevel(Routes.LECTURER_CREATE_SESSION) }
                                )
                            }
                        }
                        composable(Routes.LECTURER_CREATE_SESSION) {
                            if (currentUser?.role == UserRole.LECTURER) {
                                CreateSessionScreen(
                                    viewModel = lecturerViewModel,
                                    onSessionCreated = { sessionId ->
                                        navController.navigate(Routes.lecturerSessionQr(sessionId))
                                    }
                                )
                            }
                        }
                        composable(
                            route = Routes.LECTURER_SESSION_QR,
                            arguments = listOf(navArgument("sessionId") { type = NavType.StringType; defaultValue = "" })
                        ) { entry ->
                            if (currentUser?.role == UserRole.LECTURER) {
                                val sessionId = entry.arguments?.getString("sessionId").orEmpty()
                                SessionQrDisplayScreen(
                                    sessionId = sessionId,
                                    viewModel = lecturerViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenMonitor = { id -> navController.navigate(Routes.lecturerLiveMonitor(id)) }
                                )
                            }
                        }
                        composable(
                            route = Routes.LECTURER_LIVE_MONITOR,
                            arguments = listOf(navArgument("sessionId") { type = NavType.StringType; defaultValue = "" })
                        ) { entry ->
                            if (currentUser?.role == UserRole.LECTURER) {
                                val sessionId = entry.arguments?.getString("sessionId").orEmpty()
                                LiveAttendanceMonitorScreen(
                                    sessionId = sessionId,
                                    viewModel = lecturerViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                        composable(Routes.LECTURER_REPORTS) {
                            if (currentUser?.role == UserRole.LECTURER) {
                                LecturerReportsScreen(viewModel = lecturerViewModel)
                            }
                        }

                        // Admin & HR Manager destinations (guarded by role)
                        composable(Routes.ADMIN_DASHBOARD) {
                            if (currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.HR_MANAGER) {
                                AdminDashboardScreen(
                                    viewModel = adminViewModel,
                                    onStudents = { navigateToTopLevel(Routes.ADMIN_STUDENTS) },
                                    onLecturers = { navigateToTopLevel(Routes.ADMIN_LECTURERS) },
                                    onAcademics = { navigateToTopLevel(Routes.ADMIN_ACADEMICS) },
                                    onAudit = { navigateToTopLevel(Routes.ADMIN_ATTENDANCE) },
                                    onPermissions = { navController.navigate(Routes.ADMIN_PERMISSIONS) },
                                    onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                    onSettings = { navController.navigate(Routes.SETTINGS) },
                                    onLogout = { authViewModel.logout(navigateToLoginResetStack) },
                                    onAiInsights = { navController.navigate(Routes.AI_INSIGHTS) },
                                    onCampuses = { navController.navigate(Routes.CAMPUS_MANAGEMENT) },
                                    onCalendar = { navController.navigate(Routes.ACADEMIC_CALENDAR) },
                                    onAuditLogs = { navController.navigate(Routes.AUDIT_LOGS) },
                                    onEnterprise = { navController.navigate(Routes.ENTERPRISE_CONSOLE) },
                                    activeTenantName = activeTenant.name
                                )
                            }
                        }
                        composable(Routes.ADMIN_STUDENTS) {
                            if (currentUser?.role == UserRole.ADMIN) {
                                AdminStudentsScreen(viewModel = adminViewModel)
                            }
                        }
                        composable(Routes.ADMIN_LECTURERS) {
                            if (currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.HR_MANAGER) {
                                AdminLecturersScreen(viewModel = adminViewModel)
                            }
                        }
                        composable(Routes.ADMIN_ACADEMICS) {
                            if (currentUser?.role == UserRole.ADMIN) {
                                AdminAcademicsScreen(viewModel = adminViewModel)
                            }
                        }
                        composable(Routes.ADMIN_ATTENDANCE) {
                            if (currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.HR_MANAGER) {
                                AdminAttendanceAuditScreen(viewModel = adminViewModel)
                            }
                        }
                        composable(Routes.ADMIN_PERMISSIONS) {
                            if (currentUser?.role == UserRole.ADMIN) {
                                AdminPermissionsScreen(
                                    viewModel = adminViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        // Shared destinations
                        composable(Routes.NOTIFICATIONS) {
                            NotificationsScreen(
                                viewModel = notificationsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                authViewModel = authViewModel,
                                settingsViewModel = settingsViewModel,
                                onChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                                onLogout = navigateToLoginResetStack,
                                onBack = { navController.popBackStack() },
                                onOpenEnterprise = { navController.navigate(Routes.ENTERPRISE_CONSOLE) },
                                onOpenCalendar = { navController.navigate(Routes.ACADEMIC_CALENDAR) },
                                onOpenAuditLogs = { navController.navigate(Routes.AUDIT_LOGS) },
                                activeTenantName = activeTenant.shortName
                            )
                        }

                        // Campus Life, NFC & Security
                        composable(Routes.STUDENT_DIGITAL_ID) {
                            DigitalIdScreen(
                                viewModel = studentViewModel,
                                activeTenant = activeTenant,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.STUDENT_TIMETABLE) {
                            TimetableScreen(
                                settingsViewModel = settingsViewModel,
                                onScanQr = { navController.navigate(Routes.STUDENT_SCANNER) },
                                onOpenLocation = { navController.navigate(Routes.STUDENT_LOCATION) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.STUDENT_BADGES) {
                            BadgesScreen(
                                viewModel = studentViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Intelligence & AI
                        composable(Routes.AI_INSIGHTS) {
                            AiInsightsScreen(
                                viewModel = intelligenceViewModel,
                                onOpenAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.AI_ASSISTANT) {
                            AiCampusAssistantScreen(
                                viewModel = intelligenceViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Enterprise & Campus Management
                        composable(Routes.CAMPUS_MANAGEMENT) {
                            CampusManagementScreen(
                                viewModel = enterpriseViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ACADEMIC_CALENDAR) {
                            AcademicCalendarScreen(
                                viewModel = enterpriseViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.AUDIT_LOGS) {
                            AuditLogsScreen(
                                viewModel = enterpriseViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ENTERPRISE_CONSOLE) {
                            EnterpriseConsoleScreen(
                                viewModel = enterpriseViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
