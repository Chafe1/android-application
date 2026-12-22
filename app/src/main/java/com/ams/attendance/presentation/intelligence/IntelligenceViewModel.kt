package com.ams.attendance.presentation.intelligence

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.domain.models.AiChatMessage
import com.ams.attendance.domain.models.AiSummaryInsight
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.StudentRiskAssessment
import com.ams.attendance.domain.models.SuspiciousPatternAlert
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.domain.repositories.AdminRepository
import com.ams.attendance.domain.repositories.AiRepository
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.SessionRepository
import com.ams.attendance.domain.usecases.CalculateAttendancePercentageUseCase
import com.ams.attendance.domain.usecases.ComputeCourseStatsUseCase
import com.ams.attendance.domain.usecases.DetectSuspiciousPatternsUseCase
import com.ams.attendance.domain.usecases.PredictStudentRiskUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class IntelligenceUiState(
    val user: User? = null,
    val overallPercentage: Double = 0.0,
    val activeSessionCount: Int = 0,
    val courseStats: List<CourseAttendanceStat> = emptyList(),
    val records: List<AttendanceRecord> = emptyList(),
    val riskAssessments: List<StudentRiskAssessment> = emptyList(),
    val suspiciousAlerts: List<SuspiciousPatternAlert> = emptyList(),
    val isLiveAiEnabled: Boolean = false
)

class IntelligenceViewModel(
    private val authRepository: AuthRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val adminRepository: AdminRepository,
    private val aiRepository: AiRepository,
    private val calculatePercentage: CalculateAttendancePercentageUseCase = CalculateAttendancePercentageUseCase(),
    private val computeCourseStats: ComputeCourseStatsUseCase = ComputeCourseStatsUseCase(),
    private val predictRisk: PredictStudentRiskUseCase = PredictStudentRiskUseCase(),
    private val detectPatterns: DetectSuspiciousPatternsUseCase = DetectSuspiciousPatternsUseCase()
) : ViewModel() {

    val uiState: StateFlow<IntelligenceUiState> = combine(
        authRepository.currentUser,
        courseRepository.observeCourses(),
        sessionRepository.observeSessions(),
        attendanceRepository.observeAttendanceRecords(),
        adminRepository.observeStudents()
    ) { user, courses, sessions, records, students ->
        if (user == null) {
            IntelligenceUiState(isLiveAiEnabled = aiRepository.isLiveAiEnabled)
        } else {
            val scopedCourses = when (user.role) {
                UserRole.STUDENT -> courses.filter { user.id in it.enrolledStudentIds }
                UserRole.LECTURER -> courses.filter { it.lecturerId == user.id }
                UserRole.ADMIN, UserRole.HR_MANAGER -> courses
            }
            val scopedCourseIds = scopedCourses.map { it.id }.toSet()
            val scopedRecords = when (user.role) {
                UserRole.STUDENT -> records.filter { it.studentId == user.id }
                UserRole.LECTURER -> records.filter { it.courseId in scopedCourseIds }
                UserRole.ADMIN, UserRole.HR_MANAGER -> records
            }
            val scopedStudents = when (user.role) {
                UserRole.STUDENT -> students.filter { it.id == user.id }.ifEmpty { listOf(user) }
                UserRole.LECTURER -> students.filter { stu -> scopedRecords.any { it.studentId == stu.id } }
                UserRole.ADMIN, UserRole.HR_MANAGER -> students
            }
            IntelligenceUiState(
                user = user,
                overallPercentage = calculatePercentage(scopedRecords),
                activeSessionCount = sessions.count { !it.isClosed && it.courseId in scopedCourseIds },
                courseStats = computeCourseStats(scopedCourses, scopedRecords),
                records = scopedRecords,
                riskAssessments = predictRisk(scopedStudents, scopedRecords),
                suspiciousAlerts = detectPatterns(scopedRecords),
                isLiveAiEnabled = aiRepository.isLiveAiEnabled
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IntelligenceUiState())

    private val _summary = MutableStateFlow<AiSummaryInsight?>(null)
    val summary: StateFlow<AiSummaryInsight?> = _summary.asStateFlow()

    private val _isGeneratingSummary = MutableStateFlow(false)
    val isGeneratingSummary: StateFlow<Boolean> = _isGeneratingSummary.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                isFromUser = false,
                text = "Hello! I'm the AMS Campus Assistant (placeholder mode). Ask about attendance risk, QR/NFC check-in, campus geofence, or achievement badges.",
                timestampMillis = System.currentTimeMillis(),
                isPlaceholder = true
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    fun generateSummary() {
        val state = uiState.value
        val user = state.user ?: return
        viewModelScope.launch {
            _isGeneratingSummary.value = true
            aiRepository.generateAttendanceSummary(
                user = user,
                overallPercentage = state.overallPercentage,
                courseStats = state.courseStats,
                records = state.records,
                riskAssessments = state.riskAssessments
            ).onSuccess { _summary.value = it }
            _isGeneratingSummary.value = false
        }
    }

    fun sendChatMessage(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val state = uiState.value
        val user = state.user ?: return

        val userMsg = AiChatMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isFromUser = true,
            text = trimmed,
            timestampMillis = System.currentTimeMillis(),
            isPlaceholder = false
        )
        _chatMessages.update { it + userMsg }

        viewModelScope.launch {
            _isSendingChat.value = true
            aiRepository.askCampusAssistant(
                question = trimmed,
                user = user,
                overallPercentage = state.overallPercentage,
                activeSessionCount = state.activeSessionCount,
                courseStats = state.courseStats
            ).onSuccess { reply ->
                _chatMessages.update { it + reply }
            }
            _isSendingChat.value = false
        }
    }
}
