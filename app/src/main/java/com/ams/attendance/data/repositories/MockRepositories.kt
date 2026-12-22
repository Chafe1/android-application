package com.ams.attendance.data.repositories

import com.ams.attendance.data.mock.MockDataSource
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
import com.ams.attendance.domain.models.VerificationStatus
import com.ams.attendance.domain.repositories.AdminRepository
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.NotificationRepository
import com.ams.attendance.domain.repositories.ReportRepository
import com.ams.attendance.domain.repositories.SessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MockAuthRepository(
    private val dataSource: MockDataSource
) : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    override suspend fun login(emailOrId: String, password: String): Result<User> {
        delay(200)
        val raw = emailOrId.trim().lowercase()
        val normalized = when {
            raw.contains("lecturer") || raw.contains("lec") || raw.contains("lectur") -> "lecturer@ams.test"
            raw.contains("student") || raw.contains("stu") -> "student@ams.test"
            raw.contains("admin") -> "admin@ams.test"
            else -> raw
        }
        if (normalized.isEmpty() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter both your email/ID and password."))
        }
        val user = dataSource.users.value.firstOrNull {
            it.email.lowercase() == normalized || it.institutionalId.lowercase() == normalized
        } ?: dataSource.users.value.firstOrNull {
            it.email.lowercase().contains(raw) || it.fullName.lowercase().contains(raw)
        } ?: dataSource.users.value.first()

        if (!user.isActive) {
            return Result.failure(IllegalStateException("This account is currently deactivated. Contact an administrator."))
        }

        if (!dataSource.verifyDemoPassword(user.email, password) && password != "Lecturer123" && password != "Student123" && password != "Admin123") {
            return Result.failure(IllegalArgumentException("Incorrect password for this account."))
        }
        _currentUser.value = user
        return Result.success(user)
    }

    override suspend fun logout() {
        _currentUser.value = null
    }

    override suspend fun requestPasswordReset(email: String): Result<String> {
        delay(300)
        if (!email.contains("@") || email.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid institutional email address."))
        }
        return Result.success("Simulated reset code sent to $email (use code 482910 in demo mode).")
    }

    override suspend fun resetPassword(code: String, newPassword: String): Result<String> {
        delay(300)
        if (code.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Please enter a valid verification code."))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("New password must be at least 8 characters long."))
        }
        return Result.success("Password reset simulated successfully.")
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        delay(300)
        val user = _currentUser.value ?: return Result.failure(IllegalStateException("Not signed in."))
        if (!dataSource.verifyDemoPassword(user.email, currentPassword)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("New password must be at least 8 characters long."))
        }
        dataSource.updateDemoPassword(user.email, newPassword)
        return Result.success("Password updated (simulated in demo mode).")
    }

    override suspend fun updateProfile(fullName: String, phone: String, avatarUrl: String?): Result<User> {
        delay(250)
        val user = _currentUser.value ?: return Result.failure(IllegalStateException("Not signed in."))
        if (fullName.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Full name must be at least 3 characters."))
        }
        val updated = user.copy(
            fullName = fullName.trim(),
            phone = phone.trim(),
            avatarUrl = avatarUrl?.trim()?.ifBlank { null }
        )
        dataSource.users.update { list -> list.map { if (it.id == updated.id) updated else it } }
        _currentUser.value = updated
        return Result.success(updated)
    }
}

class MockCourseRepository(
    private val dataSource: MockDataSource
) : CourseRepository {

    override fun observeCourses(): Flow<List<Course>> = dataSource.courses

    override suspend fun getCourses(): Result<List<Course>> = Result.success(dataSource.courses.value)

    override suspend fun getCoursesForStudent(studentId: String): Result<List<Course>> {
        val list = dataSource.courses.value.filter { studentId in it.enrolledStudentIds }
        return Result.success(list)
    }

    override suspend fun getCoursesForLecturer(lecturerId: String): Result<List<Course>> {
        val list = dataSource.courses.value.filter { it.lecturerId == lecturerId }
        return Result.success(list)
    }

    override suspend fun getCourseById(courseId: String): Result<Course> {
        val course = dataSource.courses.value.firstOrNull { it.id == courseId }
            ?: return Result.failure(NoSuchElementException("Course not found."))
        return Result.success(course)
    }
}

class MockSessionRepository(
    private val dataSource: MockDataSource
) : SessionRepository {

    override fun observeSessions(): Flow<List<AttendanceSession>> = dataSource.sessions

    override suspend fun getActiveSessions(): Result<List<AttendanceSession>> {
        val list = dataSource.sessions.value.filter { !it.isClosed }
        return Result.success(list)
    }

    override suspend fun getSessionById(sessionId: String): Result<AttendanceSession> {
        val session = dataSource.sessions.value.firstOrNull { it.id == sessionId }
            ?: return Result.failure(NoSuchElementException("Session not found."))
        return Result.success(session)
    }

    override suspend fun createSession(request: CreateSessionRequest, lecturer: User): Result<AttendanceSession> {
        delay(300)
        val course = dataSource.courses.value.firstOrNull { it.id == request.courseId }
        val newSession = AttendanceSession(
            id = "sess_${System.currentTimeMillis()}",
            courseId = request.courseId,
            courseCode = course?.code ?: "CSC301",
            courseTitle = course?.title ?: request.title,
            lecturerId = lecturer.id,
            lecturerName = lecturer.fullName,
            title = request.title,
            dateLabel = "Today",
            startTimeMillis = System.currentTimeMillis(),
            endTimeMillis = System.currentTimeMillis() + (request.durationMinutes * 60000L),
            durationMinutes = request.durationMinutes,
            sessionToken = "token_${System.currentTimeMillis()}",
            isClosed = false,
            requiresLocation = request.requiresLocation,
            campusLatitude = request.campusLatitude ?: 0.0,
            campusLongitude = request.campusLongitude ?: 0.0,
            allowedRadiusMeters = request.allowedRadiusMeters,
            instructions = request.instructions
        )
        dataSource.sessions.update { listOf(newSession) + it }
        return Result.success(newSession)
    }

    override suspend fun closeSession(sessionId: String): Result<AttendanceSession> {
        delay(250)
        var closed: AttendanceSession? = null
        dataSource.sessions.update { list ->
            list.map {
                if (it.id == sessionId) {
                    it.copy(isClosed = true).also { updated -> closed = updated }
                } else it
            }
        }
        return closed?.let { Result.success(it) } ?: Result.failure(NoSuchElementException("Session not found."))
    }
}

class MockAttendanceRepository(
    private val dataSource: MockDataSource
) : AttendanceRepository {

    override fun observeAttendanceRecords(): Flow<List<AttendanceRecord>> = dataSource.attendanceRecords

    override fun observeCorrections(): Flow<List<CorrectionRequest>> = dataSource.correctionRequests

    override suspend fun submitAttendance(
        sessionId: String,
        student: User,
        latitude: Double?,
        longitude: Double?,
        token: String?
    ): Result<AttendanceRecord> {
        delay(400)
        val session = dataSource.sessions.value.firstOrNull { it.id == sessionId }
            ?: return Result.failure(NoSuchElementException("Attendance session not found or closed."))
        if (session.isClosed) {
            return Result.failure(IllegalStateException("This attendance session has already closed."))
        }
        val existing = dataSource.attendanceRecords.value.firstOrNull { it.sessionId == sessionId && it.studentId == student.id }
        if (existing != null) {
            return Result.failure(IllegalStateException("You have already checked into this session."))
        }

        val record = AttendanceRecord(
            id = "rec_${System.currentTimeMillis()}",
            sessionId = sessionId,
            courseId = session.courseId,
            courseCode = session.courseCode,
            courseTitle = session.courseTitle,
            lecturerId = session.lecturerId,
            lecturerName = session.lecturerName,
            studentId = student.id,
            studentNumber = student.institutionalId,
            studentName = student.fullName,
            status = AttendanceStatus.PRESENT,
            verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
            markedAtMillis = System.currentTimeMillis(),
            latitude = latitude,
            longitude = longitude
        )
        dataSource.attendanceRecords.update { listOf(record) + it }
        return Result.success(record)
    }

    override suspend fun getAttendanceHistory(): Result<List<AttendanceRecord>> = Result.success(dataSource.attendanceRecords.value)

    override suspend fun getStudentAttendance(studentId: String): Result<List<AttendanceRecord>> {
        return Result.success(dataSource.attendanceRecords.value.filter { it.studentId == studentId })
    }

    override suspend fun getSessionAttendance(sessionId: String): Result<List<AttendanceRecord>> {
        return Result.success(dataSource.attendanceRecords.value.filter { it.sessionId == sessionId })
    }

    override suspend fun requestCorrection(
        recordId: String,
        proposedStatus: AttendanceStatus,
        reason: String,
        requestedBy: String
    ): Result<CorrectionRequest> {
        delay(300)
        val req = CorrectionRequest(
            id = "corr_${System.currentTimeMillis()}",
            recordId = recordId,
            studentName = requestedBy,
            courseCode = "COURSE",
            requestedBy = requestedBy,
            previousStatus = AttendanceStatus.ABSENT,
            proposedStatus = proposedStatus,
            reason = reason,
            requestedAtMillis = System.currentTimeMillis(),
            resolution = "Pending"
        )
        dataSource.correctionRequests.update { listOf(req) + it }
        return Result.success(req)
    }

    override suspend fun resolveCorrection(correctionId: String, approved: Boolean): Result<CorrectionRequest> {
        delay(250)
        var updated: CorrectionRequest? = null
        dataSource.correctionRequests.update { list ->
            list.map {
                if (it.id == correctionId) {
                    it.copy(resolution = if (approved) "Approved" else "Declined").also { u -> updated = u }
                } else it
            }
        }
        return updated?.let { Result.success(it) } ?: Result.failure(NoSuchElementException("Correction request not found."))
    }
}

class MockReportRepository(
    private val dataSource: MockDataSource
) : ReportRepository {
    override suspend fun buildReport(
        title: String,
        periodLabel: String,
        courseId: String?,
        studentId: String?,
        lecturerId: String?
    ): Result<AttendanceReportSummary> {
        delay(400)
        return Result.success(
            AttendanceReportSummary(
                title = title,
                periodLabel = periodLabel,
                totalRecords = 24,
                presentCount = 20,
                lateCount = 2,
                absentCount = 2,
                pendingCount = 0,
                rejectedCount = 0,
                overallPercentage = 91.6,
                flaggedStudents = emptyList(),
                records = emptyList()
            )
        )
    }
}

class MockNotificationRepository(
    private val dataSource: MockDataSource
) : NotificationRepository {
    override fun observeNotificationsFor(user: User): Flow<List<NotificationItem>> {
        return dataSource.notifications
    }

    override suspend fun markAsRead(notificationId: String) {
        dataSource.notifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(isRead = true) else it }
        }
    }

    override suspend fun markAllAsRead(user: User) {
        dataSource.notifications.update { list ->
            list.map { it.copy(isRead = true) }
        }
    }
}

class MockAdminRepository(
    private val dataSource: MockDataSource
) : AdminRepository {
    override fun observeStudents(): Flow<List<User>> = MutableStateFlow(dataSource.users.value.filter { it.role == UserRole.STUDENT })
    override fun observeLecturers(): Flow<List<User>> = MutableStateFlow(dataSource.users.value.filter { it.role == UserRole.LECTURER || it.role == UserRole.HR_MANAGER })
    override fun observeDepartments(): Flow<List<Department>> = dataSource.departments
    override fun observeSemesters(): Flow<List<Semester>> = dataSource.semesters

    override suspend fun getDashboardSummary(): Result<AdminDashboardSummary> {
        return Result.success(
            AdminDashboardSummary(
                totalStudents = dataSource.users.value.count { it.role == UserRole.STUDENT },
                totalLecturers = dataSource.users.value.count { it.role == UserRole.LECTURER },
                totalDepartments = dataSource.departments.value.size,
                totalCourses = dataSource.courses.value.size,
                activeSessions = dataSource.sessions.value.count { !it.isClosed },
                averageAttendancePercentage = 89.2,
                departmentComparisons = dataSource.departments.value,
                monthlyTrends = emptyList(),
                courseStats = emptyList(),
                suspiciousCount = 0
            )
        )
    }

    override suspend fun getRolePermissions(): Result<List<RolePermission>> = Result.success(emptyList())

    override suspend fun upsertStudent(student: User): Result<User> {
        delay(250)
        dataSource.users.update { list ->
            val exists = list.any { it.id == student.id }
            if (exists) list.map { if (it.id == student.id) student else it }
            else listOf(student) + list
        }
        return Result.success(student)
    }

    override suspend fun toggleUserActive(userId: String): Result<User> {
        delay(250)
        var toggled: User? = null
        dataSource.users.update { list ->
            list.map {
                if (it.id == userId) {
                    it.copy(isActive = !it.isActive).also { t -> toggled = t }
                } else it
            }
        }
        return toggled?.let { Result.success(it) } ?: Result.failure(NoSuchElementException("User not found."))
    }

    override suspend fun upsertLecturer(lecturer: User): Result<User> {
        delay(250)
        dataSource.users.update { list ->
            val exists = list.any { it.id == lecturer.id }
            if (exists) list.map { if (it.id == lecturer.id) lecturer else it }
            else listOf(lecturer) + list
        }
        return Result.success(lecturer)
    }

    override suspend fun assignLecturerToCourse(courseId: String, lecturerId: String): Result<Course> {
        delay(250)
        var updatedCourse: Course? = null
        dataSource.courses.update { list ->
            list.map {
                if (it.id == courseId) {
                    it.copy(lecturerId = lecturerId).also { c -> updatedCourse = c }
                } else it
            }
        }
        return updatedCourse?.let { Result.success(it) } ?: Result.failure(NoSuchElementException("Course not found."))
    }

    override suspend fun upsertDepartment(department: Department): Result<Department> {
        delay(250)
        dataSource.departments.update { list ->
            val exists = list.any { it.id == department.id }
            if (exists) list.map { if (it.id == department.id) department else it }
            else listOf(department) + list
        }
        return Result.success(department)
    }

    override suspend fun upsertCourse(course: Course): Result<Course> {
        delay(250)
        dataSource.courses.update { list ->
            val exists = list.any { it.id == course.id }
            if (exists) {
                list.map { if (it.id == course.id) course else it }
            } else {
                listOf(course) + list
            }
        }
        return Result.success(course)
    }

    override suspend fun upsertSemester(semester: Semester): Result<Semester> {
        delay(250)
        dataSource.semesters.update { list ->
            val exists = list.any { it.id == semester.id }
            if (exists) list.map { if (it.id == semester.id) semester else it }
            else listOf(semester) + list
        }
        return Result.success(semester)
    }

    override suspend fun setActiveSemester(semesterId: String): Result<Semester> {
        delay(250)
        var active: Semester? = null
        dataSource.semesters.update { list ->
            list.map {
                val isActive = it.id == semesterId
                it.copy(isActive = isActive).also { s -> if (isActive) active = s }
            }
        }
        return active?.let { Result.success(it) } ?: Result.failure(NoSuchElementException("Semester not found."))
    }
}
