package com.ams.attendance.presentation.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.core.common.toFriendlyMessage
import com.ams.attendance.core.constants.AppConstants
import com.ams.attendance.core.utils.CapturedLocation
import com.ams.attendance.core.utils.QrPayloadCodec
import com.ams.attendance.core.utils.QrSessionPayload
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.TrendPoint
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.SessionRepository
import com.ams.attendance.domain.usecases.CalculateAttendancePercentageUseCase
import com.ams.attendance.domain.usecases.CheckSessionExpirationUseCase
import com.ams.attendance.domain.usecases.ComputeCourseStatsUseCase
import com.ams.attendance.domain.usecases.ComputeWeeklyTrendsUseCase
import com.ams.attendance.domain.usecases.EvaluateLocationEligibilityUseCase
import com.ams.attendance.domain.usecases.ValidateQrPayloadUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudentDataState(
    val user: User? = null,
    val courseStats: List<CourseAttendanceStat> = emptyList(),
    val records: List<AttendanceRecord> = emptyList(),
    val activeSessions: List<AttendanceSession> = emptyList(),
    val overallPercentage: Double = 0.0,
    val classesAttended: Int = 0,
    val classesMissed: Int = 0,
    val weeklyTrends: List<TrendPoint> = emptyList(),
    val monthlyTrends: List<TrendPoint> = emptyList()
)

sealed interface ScanFlowState {
    data object Scanning : ScanFlowState
    data class Decoded(
        val payload: QrSessionPayload,
        val matchedSession: AttendanceSession?,
        val locationStatusMessage: String? = null,
        val capturedLocation: CapturedLocation? = null,
        val isLocationEligible: Boolean? = null
    ) : ScanFlowState
    data object Submitting : ScanFlowState
    data class Success(val record: AttendanceRecord) : ScanFlowState
    data class Failure(val message: String) : ScanFlowState
}

class StudentViewModel(
    private val authRepository: AuthRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val calculatePercentage: CalculateAttendancePercentageUseCase = CalculateAttendancePercentageUseCase(),
    private val computeCourseStats: ComputeCourseStatsUseCase = ComputeCourseStatsUseCase(),
    private val computeTrends: ComputeWeeklyTrendsUseCase = ComputeWeeklyTrendsUseCase(),
    private val expirationUseCase: CheckSessionExpirationUseCase = CheckSessionExpirationUseCase(),
    private val validateQrPayload: ValidateQrPayloadUseCase = ValidateQrPayloadUseCase(),
    private val evaluateLocation: EvaluateLocationEligibilityUseCase = EvaluateLocationEligibilityUseCase()
) : ViewModel() {

    val dataState: StateFlow<StudentDataState> = combine(
        authRepository.currentUser,
        courseRepository.observeCourses(),
        sessionRepository.observeSessions(),
        attendanceRepository.observeAttendanceRecords()
    ) { user, allCourses, allSessions, allRecords ->
        if (user == null) {
            StudentDataState()
        } else {
            val myCourses = allCourses.filter { user.id in it.enrolledStudentIds }
            val myRecords = allRecords.filter { it.studentId == user.id }
                .sortedByDescending { it.markedAtMillis }
            val stats = computeCourseStats(myCourses, myRecords)
            val pct = calculatePercentage(myRecords)
            val enrolledIds = myCourses.map { it.id }.toSet()
            val openSessions = allSessions.filter {
                it.courseId in enrolledIds && !expirationUseCase.isExpired(it)
            }
            StudentDataState(
                user = user,
                courseStats = stats,
                records = myRecords,
                activeSessions = openSessions,
                overallPercentage = pct,
                classesAttended = myRecords.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE },
                classesMissed = myRecords.count { it.status == AttendanceStatus.ABSENT || it.status == AttendanceStatus.REJECTED },
                weeklyTrends = computeTrends.defaultWeeklyTrends(pct),
                monthlyTrends = computeTrends.defaultMonthlyTrends()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudentDataState())

    private val _scanState = MutableStateFlow<ScanFlowState>(ScanFlowState.Scanning)
    val scanState: StateFlow<ScanFlowState> = _scanState.asStateFlow()

    private val _lastLocation = MutableStateFlow<CapturedLocation?>(null)
    val lastLocation: StateFlow<CapturedLocation?> = _lastLocation.asStateFlow()

    fun updateLastLocation(location: CapturedLocation) {
        _lastLocation.value = location
    }

    fun simulateStandaloneLocation(withinCampus: Boolean) {
        val lat = if (withinCampus) AppConstants.DEFAULT_CAMPUS_LAT + 0.0003 else AppConstants.DEFAULT_CAMPUS_LAT + 0.0072
        val lng = if (withinCampus) AppConstants.DEFAULT_CAMPUS_LNG + 0.0002 else AppConstants.DEFAULT_CAMPUS_LNG + 0.0058
        _lastLocation.value = CapturedLocation(
            latitude = lat,
            longitude = lng,
            accuracyMeters = 10f,
            isLiveDeviceReading = false
        )
    }

    fun clearLastLocation() {
        _lastLocation.value = null
    }

    fun resetScanner() {
        _scanState.value = ScanFlowState.Scanning
    }

    fun onQrDetected(rawValue: String) {
        if (_scanState.value !is ScanFlowState.Scanning) return
        validateQrPayload(rawValue)
            .onSuccess { payload ->
                val matched = dataState.value.activeSessions.firstOrNull { it.id == payload.sessionId }
                val existingLoc = _lastLocation.value
                val locCheck = if (existingLoc != null && matched != null) {
                    evaluateLocation(matched, existingLoc.latitude, existingLoc.longitude)
                } else null
                _scanState.value = ScanFlowState.Decoded(
                    payload = payload,
                    matchedSession = matched,
                    capturedLocation = existingLoc,
                    locationStatusMessage = locCheck?.message,
                    isLocationEligible = locCheck?.isWithinRange
                )
            }
            .onFailure { err ->
                _scanState.value = ScanFlowState.Failure(err.toFriendlyMessage("Invalid QR code."))
            }
    }

    fun simulateScanActiveSession(session: AttendanceSession) {
        val payload = QrSessionPayload(
            version = AppConstants.QR_SCHEMA_VERSION,
            sessionId = session.id,
            courseCode = session.courseCode,
            token = session.sessionToken,
            issuedAtMillis = session.startTimeMillis,
            expiresAtMillis = session.endTimeMillis,
            requiresLocation = session.requiresLocation
        )
        val encoded = QrPayloadCodec.encode(payload)
        resetScanner()
        onQrDetected(encoded)
    }

    fun attachLocation(location: CapturedLocation) {
        _lastLocation.value = location
        val current = _scanState.value as? ScanFlowState.Decoded ?: return
        val session = current.matchedSession
        val check = if (session != null) {
            evaluateLocation(session, location.latitude, location.longitude)
        } else null
        _scanState.update {
            current.copy(
                capturedLocation = location,
                locationStatusMessage = check?.message ?: "Location captured.",
                isLocationEligible = check?.isWithinRange
            )
        }
    }

    fun attachSimulatedCampusLocation(withinCampus: Boolean = true) {
        val lat = if (withinCampus) AppConstants.DEFAULT_CAMPUS_LAT + 0.0002 else AppConstants.DEFAULT_CAMPUS_LAT + 0.0085
        val lng = if (withinCampus) AppConstants.DEFAULT_CAMPUS_LNG + 0.0001 else AppConstants.DEFAULT_CAMPUS_LNG + 0.0070
        attachLocation(
            CapturedLocation(
                latitude = lat,
                longitude = lng,
                accuracyMeters = 12f,
                isLiveDeviceReading = false
            )
        )
    }

    fun submitDecodedAttendance() {
        val decoded = _scanState.value as? ScanFlowState.Decoded ?: return
        val user = dataState.value.user ?: run {
            _scanState.value = ScanFlowState.Failure("Please sign in before submitting attendance.")
            return
        }
        viewModelScope.launch {
            _scanState.value = ScanFlowState.Submitting
            attendanceRepository.submitAttendance(
                sessionId = decoded.payload.sessionId,
                student = user,
                latitude = decoded.capturedLocation?.latitude,
                longitude = decoded.capturedLocation?.longitude,
                token = decoded.payload.token
            ).onSuccess { record ->
                _scanState.value = ScanFlowState.Success(record)
            }.onFailure { err ->
                _scanState.value = ScanFlowState.Failure(
                    err.toFriendlyMessage("Could not submit attendance.")
                )
            }
        }
    }
}
