package com.ams.attendance.presentation.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.core.common.toFriendlyMessage
import com.ams.attendance.domain.models.AdminDashboardSummary
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.CorrectionRequest
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.Department
import com.ams.attendance.domain.models.RolePermission
import com.ams.attendance.domain.models.Semester
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.repositories.AdminRepository
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.SessionRepository
import com.ams.attendance.domain.usecases.CalculateAttendancePercentageUseCase
import com.ams.attendance.domain.usecases.CheckSessionExpirationUseCase
import com.ams.attendance.domain.usecases.ComputeCourseStatsUseCase
import com.ams.attendance.domain.usecases.ComputeWeeklyTrendsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDataState(
    val students: List<User> = emptyList(),
    val lecturers: List<User> = emptyList(),
    val departments: List<Department> = emptyList(),
    val semesters: List<Semester> = emptyList(),
    val courses: List<Course> = emptyList(),
    val records: List<AttendanceRecord> = emptyList(),
    val corrections: List<CorrectionRequest> = emptyList(),
    val summary: AdminDashboardSummary? = null,
    val rolePermissions: List<RolePermission> = emptyList()
)

data class AdminFeedback(
    val message: String? = null,
    val error: String? = null
)

class AdminViewModel(
    private val adminRepository: AdminRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val computeCourseStats: ComputeCourseStatsUseCase = ComputeCourseStatsUseCase(),
    private val computeTrends: ComputeWeeklyTrendsUseCase = ComputeWeeklyTrendsUseCase(),
    private val calculatePercentage: CalculateAttendancePercentageUseCase = CalculateAttendancePercentageUseCase(),
    private val expirationUseCase: CheckSessionExpirationUseCase = CheckSessionExpirationUseCase()
) : ViewModel() {

    private val _permissions = MutableStateFlow<List<RolePermission>>(emptyList())

    private data class DirectorySlice(
        val students: List<User>,
        val lecturers: List<User>,
        val departments: List<Department>,
        val semesters: List<Semester>,
        val courses: List<Course>
    )

    val dataState: StateFlow<AdminDataState> = combine(
        combine(
            adminRepository.observeStudents(),
            adminRepository.observeLecturers(),
            adminRepository.observeDepartments(),
            adminRepository.observeSemesters(),
            courseRepository.observeCourses()
        ) { stu, lec, dept, sem, crs ->
            DirectorySlice(stu, lec, dept, sem, crs)
        },
        combine(
            sessionRepository.observeSessions(),
            attendanceRepository.observeAttendanceRecords(),
            attendanceRepository.observeCorrections(),
            _permissions
        ) { sessions, records, corrections, perms ->
            listOf(sessions, records, corrections, perms)
        }
    ) { dir, ops ->
        @Suppress("UNCHECKED_CAST")
        val sessions = ops[0] as List<com.ams.attendance.domain.models.AttendanceSession>
        @Suppress("UNCHECKED_CAST")
        val records = ops[1] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val corrections = ops[2] as List<CorrectionRequest>
        @Suppress("UNCHECKED_CAST")
        val perms = ops[3] as List<RolePermission>

        val summary = AdminDashboardSummary(
            totalStudents = dir.students.size,
            totalLecturers = dir.lecturers.size,
            totalDepartments = dir.departments.size,
            totalCourses = dir.courses.size,
            activeSessions = sessions.count { !expirationUseCase.isExpired(it) },
            averageAttendancePercentage = calculatePercentage(records),
            departmentComparisons = dir.departments,
            monthlyTrends = computeTrends.defaultMonthlyTrends(),
            courseStats = computeCourseStats(dir.courses, records),
            suspiciousCount = records.count { it.isSuspicious }
        )

        AdminDataState(
            students = dir.students,
            lecturers = dir.lecturers,
            departments = dir.departments,
            semesters = dir.semesters,
            courses = dir.courses,
            records = records.sortedByDescending { it.markedAtMillis },
            corrections = corrections.sortedByDescending { it.requestedAtMillis },
            summary = summary,
            rolePermissions = perms
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminDataState())

    private val _feedback = MutableStateFlow(AdminFeedback())
    val feedback: StateFlow<AdminFeedback> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            adminRepository.getRolePermissions().onSuccess { _permissions.value = it }
        }
    }

    fun clearFeedback() {
        _feedback.value = AdminFeedback()
    }

    fun upsertStudent(student: User) = viewModelScope.launch {
        adminRepository.upsertStudent(student)
            .onSuccess { _feedback.update { AdminFeedback(message = "Student record saved.") } }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun upsertLecturer(lecturer: User) = viewModelScope.launch {
        adminRepository.upsertLecturer(lecturer)
            .onSuccess { _feedback.update { AdminFeedback(message = "Lecturer record saved.") } }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun toggleUserActive(userId: String) = viewModelScope.launch {
        adminRepository.toggleUserActive(userId)
            .onSuccess { u ->
                val stateLabel = if (u.isActive) "activated" else "deactivated"
                _feedback.update { AdminFeedback(message = "${u.fullName} $stateLabel.") }
            }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun assignLecturerToCourse(courseId: String, lecturerId: String) = viewModelScope.launch {
        adminRepository.assignLecturerToCourse(courseId, lecturerId)
            .onSuccess { c ->
                _feedback.update { AdminFeedback(message = "Assigned ${c.lecturerName} to ${c.code}.") }
            }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun upsertDepartment(department: Department) = viewModelScope.launch {
        adminRepository.upsertDepartment(department)
            .onSuccess { _feedback.update { AdminFeedback(message = "Department saved.") } }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun upsertCourse(course: Course) = viewModelScope.launch {
        adminRepository.upsertCourse(course)
            .onSuccess { _feedback.update { AdminFeedback(message = "Course saved.") } }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun upsertSemester(semester: Semester) = viewModelScope.launch {
        adminRepository.upsertSemester(semester)
            .onSuccess { _feedback.update { AdminFeedback(message = "Semester saved.") } }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun setActiveSemester(semesterId: String) = viewModelScope.launch {
        adminRepository.setActiveSemester(semesterId)
            .onSuccess { s -> _feedback.update { AdminFeedback(message = "${s.name} is now active.") } }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }

    fun resolveCorrection(correctionId: String, approved: Boolean) = viewModelScope.launch {
        attendanceRepository.resolveCorrection(correctionId, approved)
            .onSuccess {
                _feedback.update {
                    AdminFeedback(message = if (approved) "Correction approved and applied." else "Correction declined.")
                }
            }
            .onFailure { e -> _feedback.update { AdminFeedback(error = e.toFriendlyMessage()) } }
    }
}
