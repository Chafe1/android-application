package com.ams.attendance.presentation.lecturer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.core.common.toFriendlyMessage
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceReportSummary
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.CorrectionRequest
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.CreateSessionRequest
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.repositories.AdminRepository
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.ReportRepository
import com.ams.attendance.domain.repositories.SessionRepository
import com.ams.attendance.domain.usecases.CalculateAttendancePercentageUseCase
import com.ams.attendance.domain.usecases.CheckSessionExpirationUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LecturerDataState(
    val user: User? = null,
    val courses: List<Course> = emptyList(),
    val students: List<User> = emptyList(),
    val sessions: List<AttendanceSession> = emptyList(),
    val activeSessions: List<AttendanceSession> = emptyList(),
    val records: List<AttendanceRecord> = emptyList(),
    val corrections: List<CorrectionRequest> = emptyList(),
    val totalEnrolledStudents: Int = 0,
    val todayAttendancePercentage: Double = 0.0
)

data class LecturerUiFeedback(
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val report: AttendanceReportSummary? = null
)

class LecturerViewModel(
    private val authRepository: AuthRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val adminRepository: AdminRepository,
    private val reportRepository: ReportRepository,
    private val calculatePercentage: CalculateAttendancePercentageUseCase = CalculateAttendancePercentageUseCase(),
    private val expirationUseCase: CheckSessionExpirationUseCase = CheckSessionExpirationUseCase()
) : ViewModel() {

    private data class BaseStreams(
        val user: User?,
        val courses: List<Course>,
        val students: List<User>,
        val sessions: List<AttendanceSession>,
        val records: List<AttendanceRecord>
    )

    val dataState: StateFlow<LecturerDataState> = combine(
        combine(
            authRepository.currentUser,
            courseRepository.observeCourses(),
            adminRepository.observeStudents(),
            sessionRepository.observeSessions(),
            attendanceRepository.observeAttendanceRecords()
        ) { user, courses, students, sessions, records ->
            BaseStreams(user, courses, students, sessions, records)
        },
        attendanceRepository.observeCorrections()
    ) { base, corrections ->
        val user = base.user
        if (user == null) {
            LecturerDataState()
        } else {
            val myCourses = base.courses.filter { it.lecturerId == user.id }
            val mySessions = base.sessions.filter { it.lecturerId == user.id }
                .sortedByDescending { it.startTimeMillis }
            val myActive = mySessions.filter { !expirationUseCase.isExpired(it) }
            val myRecords = base.records.filter { it.lecturerId == user.id }
                .sortedByDescending { it.markedAtMillis }
            val enrolledUnique = myCourses.flatMap { it.enrolledStudentIds }.toSet().size

            LecturerDataState(
                user = user,
                courses = myCourses,
                students = base.students,
                sessions = mySessions,
                activeSessions = myActive,
                records = myRecords,
                corrections = corrections,
                totalEnrolledStudents = enrolledUnique,
                todayAttendancePercentage = calculatePercentage(myRecords)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LecturerDataState())

    private val _feedback = MutableStateFlow(LecturerUiFeedback())
    val feedback: StateFlow<LecturerUiFeedback> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.update { it.copy(message = null, error = null) }
    }

    fun createSession(
        courseId: String,
        title: String,
        durationMinutes: Int,
        requiresLocation: Boolean,
        instructions: String,
        campusLatitude: Double? = null,
        campusLongitude: Double? = null,
        allowedRadiusMeters: Double = 250.0,
        onCreated: (AttendanceSession) -> Unit
    ) {
        val lecturer = dataState.value.user ?: return
        viewModelScope.launch {
            _feedback.update { it.copy(isLoading = true, error = null, message = null) }
            sessionRepository.createSession(
                CreateSessionRequest(
                    courseId = courseId,
                    title = title,
                    durationMinutes = durationMinutes,
                    requiresLocation = requiresLocation,
                    instructions = instructions,
                    campusLatitude = campusLatitude,
                    campusLongitude = campusLongitude,
                    allowedRadiusMeters = allowedRadiusMeters
                ),
                lecturer = lecturer
            ).onSuccess { session ->
                _feedback.update { it.copy(isLoading = false, message = "Session created.") }
                onCreated(session)
            }.onFailure { err ->
                _feedback.update { it.copy(isLoading = false, error = err.toFriendlyMessage()) }
            }
        }
    }

    fun closeSession(sessionId: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(isLoading = true, error = null, message = null) }
            sessionRepository.closeSession(sessionId)
                .onSuccess {
                    _feedback.update { it.copy(isLoading = false, message = "Session closed.") }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isLoading = false, error = err.toFriendlyMessage()) }
                }
        }
    }

    fun requestCorrection(
        recordId: String,
        proposedStatus: AttendanceStatus,
        reason: String
    ) {
        val lecturer = dataState.value.user ?: return
        viewModelScope.launch {
            attendanceRepository.requestCorrection(
                recordId = recordId,
                proposedStatus = proposedStatus,
                reason = reason,
                requestedBy = lecturer.fullName
            ).onSuccess {
                _feedback.update { it.copy(message = "Correction request logged for audit review.") }
            }.onFailure { err ->
                _feedback.update { it.copy(error = err.toFriendlyMessage()) }
            }
        }
    }

    fun loadReport(title: String, periodLabel: String, courseId: String? = null) {
        val lecturer = dataState.value.user ?: return
        viewModelScope.launch {
            _feedback.update { it.copy(isLoading = true, error = null) }
            reportRepository.buildReport(
                title = title,
                periodLabel = periodLabel,
                courseId = courseId,
                lecturerId = lecturer.id
            ).onSuccess { summary ->
                _feedback.update { it.copy(isLoading = false, report = summary) }
            }.onFailure { err ->
                _feedback.update { it.copy(isLoading = false, error = err.toFriendlyMessage()) }
            }
        }
    }
}
