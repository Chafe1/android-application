package com.ams.attendance.domain.repositories

import com.ams.attendance.core.design.theme.ThemeMode
import com.ams.attendance.domain.models.AdminDashboardSummary
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceReportSummary
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.CorrectionRequest
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.CreateSessionRequest
import com.ams.attendance.domain.models.Department
import com.ams.attendance.domain.models.NotificationItem
import com.ams.attendance.domain.models.RolePermission
import com.ams.attendance.domain.models.Semester
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interfaces decoupling presentation/domain logic from data sources.
 * Swap Mock implementations for Retrofit/FastAPI implementations without rewriting UI.
 */
interface AuthRepository {
    val currentUser: StateFlow<User?>
    suspend fun login(emailOrId: String, password: String): Result<User>
    suspend fun logout()
    suspend fun requestPasswordReset(email: String): Result<String>
    suspend fun resetPassword(code: String, newPassword: String): Result<String>
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String>
    suspend fun updateProfile(fullName: String, phone: String, avatarUrl: String? = null): Result<User>
}

interface CourseRepository {
    fun observeCourses(): Flow<List<Course>>
    suspend fun getCourses(): Result<List<Course>>
    suspend fun getCoursesForStudent(studentId: String): Result<List<Course>>
    suspend fun getCoursesForLecturer(lecturerId: String): Result<List<Course>>
    suspend fun getCourseById(courseId: String): Result<Course>
}

interface SessionRepository {
    fun observeSessions(): Flow<List<AttendanceSession>>
    suspend fun getActiveSessions(): Result<List<AttendanceSession>>
    suspend fun getSessionById(sessionId: String): Result<AttendanceSession>
    suspend fun createSession(request: CreateSessionRequest, lecturer: User): Result<AttendanceSession>
    suspend fun closeSession(sessionId: String): Result<AttendanceSession>
}

interface AttendanceRepository {
    fun observeAttendanceRecords(): Flow<List<AttendanceRecord>>
    fun observeCorrections(): Flow<List<CorrectionRequest>>
    suspend fun submitAttendance(
        sessionId: String,
        student: User,
        latitude: Double?,
        longitude: Double?,
        token: String? = null
    ): Result<AttendanceRecord>
    suspend fun getAttendanceHistory(): Result<List<AttendanceRecord>>
    suspend fun getStudentAttendance(studentId: String): Result<List<AttendanceRecord>>
    suspend fun getSessionAttendance(sessionId: String): Result<List<AttendanceRecord>>
    suspend fun requestCorrection(
        recordId: String,
        proposedStatus: AttendanceStatus,
        reason: String,
        requestedBy: String
    ): Result<CorrectionRequest>
    suspend fun resolveCorrection(correctionId: String, approved: Boolean): Result<CorrectionRequest>
}

interface ReportRepository {
    suspend fun buildReport(
        title: String,
        periodLabel: String,
        courseId: String? = null,
        studentId: String? = null,
        lecturerId: String? = null
    ): Result<AttendanceReportSummary>
}

interface NotificationRepository {
    fun observeNotificationsFor(user: User): Flow<List<NotificationItem>>
    suspend fun markAsRead(notificationId: String)
    suspend fun markAllAsRead(user: User)
}

interface AdminRepository {
    fun observeStudents(): Flow<List<User>>
    fun observeLecturers(): Flow<List<User>>
    fun observeDepartments(): Flow<List<Department>>
    fun observeSemesters(): Flow<List<Semester>>
    suspend fun getDashboardSummary(): Result<AdminDashboardSummary>
    suspend fun getRolePermissions(): Result<List<RolePermission>>

    suspend fun upsertStudent(student: User): Result<User>
    suspend fun toggleUserActive(userId: String): Result<User>
    suspend fun upsertLecturer(lecturer: User): Result<User>
    suspend fun assignLecturerToCourse(courseId: String, lecturerId: String): Result<Course>
    suspend fun upsertDepartment(department: Department): Result<Department>
    suspend fun upsertCourse(course: Course): Result<Course>
    suspend fun upsertSemester(semester: Semester): Result<Semester>
    suspend fun setActiveSemester(semesterId: String): Result<Semester>
}

interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val onboardingCompleted: Flow<Boolean>
    val rememberedEmail: Flow<String>
    val notificationsEnabled: Flow<Boolean>
    val language: Flow<String>
    val biometricLockEnabled: Flow<Boolean>
    val classReminderCourseIds: Flow<Set<String>>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setRememberedEmail(email: String)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setLanguage(language: String)
    suspend fun setBiometricLockEnabled(enabled: Boolean)
    suspend fun toggleClassReminder(courseId: String)
}
