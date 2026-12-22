package com.ams.attendance.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.School
import androidx.compose.ui.graphics.vector.ImageVector
import com.ams.attendance.domain.models.UserRole

data class RoleNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

object RoleNavigation {
    val studentItems = listOf(
        RoleNavItem(Routes.STUDENT_DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_student_home"),
        RoleNavItem(Routes.STUDENT_COURSES, "Courses", Icons.Filled.Book, Icons.Outlined.Book, "nav_student_courses"),
        RoleNavItem(Routes.STUDENT_SCANNER, "Scan", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner, "nav_student_scan"),
        RoleNavItem(Routes.STUDENT_HISTORY, "History", Icons.Filled.History, Icons.Outlined.History, "nav_student_history"),
        RoleNavItem(Routes.STUDENT_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_student_profile")
    )

    val lecturerItems = listOf(
        RoleNavItem(Routes.LECTURER_DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_lecturer_home"),
        RoleNavItem(Routes.LECTURER_COURSES, "Courses", Icons.Filled.Book, Icons.Outlined.Book, "nav_lecturer_courses"),
        RoleNavItem(Routes.LECTURER_CREATE_SESSION, "Session", Icons.Filled.QrCode2, Icons.Outlined.QrCode2, "nav_lecturer_session"),
        RoleNavItem(Routes.LECTURER_REPORTS, "Reports", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_lecturer_reports")
    )

    val adminItems = listOf(
        RoleNavItem(Routes.ADMIN_DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_admin_home"),
        RoleNavItem(Routes.ADMIN_STUDENTS, "Students", Icons.Filled.School, Icons.Outlined.School, "nav_admin_students"),
        RoleNavItem(Routes.ADMIN_LECTURERS, "Lecturers", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_admin_lecturers"),
        RoleNavItem(Routes.ADMIN_ACADEMICS, "Academics", Icons.Filled.Book, Icons.Outlined.Book, "nav_admin_academics"),
        RoleNavItem(Routes.ADMIN_ATTENDANCE, "Audit", Icons.Filled.FactCheck, Icons.Outlined.FactCheck, "nav_admin_audit")
    )

    val hrItems = listOf(
        RoleNavItem(Routes.ADMIN_DASHBOARD, "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_hr_home"),
        RoleNavItem(Routes.ADMIN_LECTURERS, "Staff", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_hr_staff"),
        RoleNavItem(Routes.ADMIN_ATTENDANCE, "Reports", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_hr_reports")
    )

    fun itemsFor(role: UserRole): List<RoleNavItem> = when (role) {
        UserRole.STUDENT -> studentItems
        UserRole.LECTURER -> lecturerItems
        UserRole.ADMIN -> adminItems
        UserRole.HR_MANAGER -> hrItems
    }

    fun startRouteFor(role: UserRole): String = when (role) {
        UserRole.STUDENT -> Routes.STUDENT_DASHBOARD
        UserRole.LECTURER -> Routes.LECTURER_DASHBOARD
        UserRole.ADMIN -> Routes.ADMIN_DASHBOARD
        UserRole.HR_MANAGER -> Routes.ADMIN_DASHBOARD
    }
}
