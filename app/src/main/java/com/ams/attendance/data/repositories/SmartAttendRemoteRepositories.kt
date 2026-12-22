package com.ams.attendance.data.repositories

import com.ams.attendance.core.utils.DateTimeUtils
import com.ams.attendance.data.remote.AdminCreateUserRequest
import com.ams.attendance.data.remote.AdminUpdateUserRequest
import com.ams.attendance.data.remote.AttendanceSessionDto
import com.ams.attendance.data.remote.BackendAttendanceRecordDto
import com.ams.attendance.data.remote.CheckInRequest
import com.ams.attendance.data.remote.CloseSessionRequest
import com.ams.attendance.data.remote.CorrectionRequestDto
import com.ams.attendance.data.remote.CourseDto
import com.ams.attendance.data.remote.CreateBackendSessionRequest
import com.ams.attendance.data.remote.CreateCorrectionBody
import com.ams.attendance.data.remote.CreateCourseRequest
import com.ams.attendance.data.remote.CreateDepartmentRequest
import com.ams.attendance.data.remote.CreateFacultyRequest
import com.ams.attendance.data.remote.EmployeeAttendanceDto
import com.ams.attendance.data.remote.EmployeeCheckInRequest
import com.ams.attendance.data.remote.EmployeeDto
import com.ams.attendance.data.remote.ReviewCorrectionBody
import com.ams.attendance.data.remote.ScheduleDto
import com.ams.attendance.data.remote.SessionQrResponse
import com.ams.attendance.data.remote.SmartAttendApi
import com.ams.attendance.data.remote.SmartAttendApiException
import com.ams.attendance.data.remote.SmartAttendDateParser
import com.ams.attendance.data.remote.SmartAttendNetworkClient
import com.ams.attendance.data.remote.SmartAttendSessionContext
import com.ams.attendance.data.remote.SyncBatchRequest
import com.ams.attendance.data.remote.SyncItemRequest
import com.ams.attendance.domain.models.AcademicCalendarEvent
import com.ams.attendance.domain.models.AdminDashboardSummary
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceReportSummary
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.AuditLogEntry
import com.ams.attendance.domain.models.CalendarEventType
import com.ams.attendance.domain.models.Campus
import com.ams.attendance.domain.models.Classroom
import com.ams.attendance.domain.models.CorrectionRequest
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.CreateSessionRequest
import com.ams.attendance.domain.models.Department
import com.ams.attendance.domain.models.ExternalIntegrationItem
import com.ams.attendance.domain.models.NotificationItem
import com.ams.attendance.domain.models.NotificationType
import com.ams.attendance.domain.models.RolePermission
import com.ams.attendance.domain.models.Semester
import com.ams.attendance.domain.models.StudentRiskItem
import com.ams.attendance.domain.models.TrendPoint
import com.ams.attendance.domain.models.UniversityTenant
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.domain.models.VerificationStatus
import com.ams.attendance.domain.repositories.AdminRepository
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.EnterpriseRepository
import com.ams.attendance.domain.repositories.NotificationRepository
import com.ams.attendance.domain.repositories.ReportRepository
import com.ams.attendance.domain.repositories.SessionRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt

private fun mapBackendStatus(raw: String): AttendanceStatus = when (raw.lowercase()) {
    "present", "excused" -> AttendanceStatus.PRESENT
    "late" -> AttendanceStatus.LATE
    "absent" -> AttendanceStatus.ABSENT
    "rejected" -> AttendanceStatus.REJECTED
    else -> AttendanceStatus.PENDING
}

private fun mapDomainStatusToBackend(status: AttendanceStatus): String = when (status) {
    AttendanceStatus.PRESENT -> "present"
    AttendanceStatus.LATE -> "late"
    AttendanceStatus.ABSENT, AttendanceStatus.REJECTED -> "absent"
    AttendanceStatus.PENDING -> "excused"
}

private fun mapVerificationStatus(dto: BackendAttendanceRecordDto): VerificationStatus {
    return when {
        !dto.correction_reason.isNullOrBlank() -> VerificationStatus.MANUAL_CORRECTION
        dto.location_verified == false -> VerificationStatus.FLAGGED_LOCATION
        dto.method == "offline_sync" -> VerificationStatus.AWAITING_SERVER
        else -> VerificationStatus.SIMULATED_VERIFIED
    }
}

private fun formatDayOfWeek(day: Int): String = when (day) {
    0 -> "Sun"
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    else -> "Day $day"
}

/**
 * Coordinates refreshing all role-permitted SmartAttend REST resources after login/restore
 * and clearing cached state on logout.
 */
class SmartAttendDataSync(
    private val api: SmartAttendApi,
    private val sessionContext: SmartAttendSessionContext,
    val courseRepo: RemoteCourseRepository,
    val sessionRepo: RemoteSessionRepository,
    val attendanceRepo: RemoteAttendanceRepository,
    val notificationRepo: RemoteNotificationRepository,
    val adminRepo: RemoteAdminRepository,
    val enterpriseRepo: RemoteEnterpriseRepository
) {
    suspend fun refreshFor(user: User) = coroutineScope {
        val role = user.role
        // Prime directory maps first so courses/sessions/records resolve profile IDs -> user IDs
        if (role == UserRole.ADMIN || role == UserRole.LECTURER || role == UserRole.HR_MANAGER) {
            runCatching { adminRepo.refreshDirectories(role) }
        }
        val coursesJob = async { runCatching { courseRepo.refresh(user) } }
        val sessionsJob = async { runCatching { sessionRepo.refresh() } }
        val notifJob = async { runCatching { notificationRepo.refresh(user) } }
        val enterpriseJob = async { runCatching { enterpriseRepo.refresh(role) } }

        coursesJob.await()
        sessionsJob.await()
        notifJob.await()
        enterpriseJob.await()

        // Attendance depends on session IDs (for lecturers) and directory IDs
        runCatching { attendanceRepo.refresh(user, sessionRepo.currentSessions()) }
        runCatching { attendanceRepo.flushOfflineQueue(user) }
    }

    fun clearAll() {
        courseRepo.clear()
        sessionRepo.clear()
        attendanceRepo.clear()
        notificationRepo.clear()
        adminRepo.clear()
        enterpriseRepo.clear()
    }
}

// ---------------------------------------------------------------------------
// Course Repository
// ---------------------------------------------------------------------------

class RemoteCourseRepository(
    private val api: SmartAttendApi,
    private val sessionContext: SmartAttendSessionContext
) : CourseRepository {

    private val coursesFlow = MutableStateFlow<List<Course>>(emptyList())

    override fun observeCourses(): Flow<List<Course>> = coursesFlow.asStateFlow()

    suspend fun refresh(currentUser: User? = null): List<Course> {
        val courseDtos = api.listCourses().items
        val schedulesByCourse = runCatching { api.listSchedules().items }
            .getOrDefault(emptyList())
            .groupBy { it.course_id }
        val enrollmentsByCourse = runCatching { api.listEnrollments().items }
            .getOrDefault(emptyList())
            .filter { it.status == "active" }
            .groupBy { it.course_id }

        val mapped = courseDtos.map { dto ->
            mapCourse(
                dto = dto,
                schedules = schedulesByCourse[dto.id].orEmpty(),
                enrolledStudentIds = enrollmentsByCourse[dto.id]
                    .orEmpty()
                    .map { enr -> sessionContext.studentIdToUserId[enr.student_id] ?: enr.student_id }
                    .let { ids ->
                        // Ensure the signed-in student matches their backend-scoped course list
                        if (currentUser?.role == UserRole.STUDENT && currentUser.id !in ids) {
                            ids + currentUser.id
                        } else ids
                    }
            )
        }
        coursesFlow.value = mapped
        return mapped
    }

    override suspend fun getCourses(): Result<List<Course>> = runCatching {
        refresh()
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun getCoursesForStudent(studentId: String): Result<List<Course>> =
        getCourses().map { list ->
            list.filter { studentId in it.enrolledStudentIds || sessionContext.currentRole == UserRole.STUDENT }
        }

    override suspend fun getCoursesForLecturer(lecturerId: String): Result<List<Course>> =
        getCourses().map { list -> list.filter { it.lecturerId == lecturerId } }

    override suspend fun getCourseById(courseId: String): Result<Course> = runCatching {
        coursesFlow.value.firstOrNull { it.id == courseId }
            ?: refresh().firstOrNull { it.id == courseId }
            ?: throw SmartAttendApiException(404, "COURSE_NOT_FOUND", "Course not found.")
    }

    internal fun upsertLocal(course: Course) {
        val current = coursesFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == course.id }
        if (idx >= 0) current[idx] = course else current.add(0, course)
        coursesFlow.value = current
    }

    fun clear() {
        coursesFlow.value = emptyList()
    }

    private fun mapCourse(
        dto: CourseDto,
        schedules: List<ScheduleDto>,
        enrolledStudentIds: List<String>
    ): Course {
        val resolvedLecturerId = dto.lecturer_id?.let { lecId ->
            sessionContext.lecturerIdToUserId[lecId] ?: lecId
        } ?: ""
        val firstSchedule = schedules.firstOrNull()
        val scheduleLabel = if (firstSchedule != null) {
            "${formatDayOfWeek(firstSchedule.day_of_week)} ${firstSchedule.start_time}–${firstSchedule.end_time}"
        } else {
            "${dto.academic_year} • ${dto.semester}"
        }
        val roomLabel = firstSchedule?.classroom_name ?: "TBD"

        return Course(
            id = dto.id,
            code = dto.code,
            title = dto.title,
            description = "Minimum attendance requirement: ${dto.min_attendance_pct.roundToInt()}% (${dto.credits} credits)",
            creditHours = dto.credits,
            departmentId = dto.department_id,
            departmentName = dto.department_name ?: "Department",
            semesterId = dto.semester,
            semesterName = "${dto.academic_year} • ${dto.semester}",
            lecturerId = resolvedLecturerId,
            lecturerName = dto.lecturer_name ?: sessionContext.userIdToName[resolvedLecturerId] ?: "Assigned Lecturer",
            schedule = scheduleLabel,
            room = roomLabel,
            enrolledStudentIds = enrolledStudentIds
        )
    }
}

// ---------------------------------------------------------------------------
// Session & Rotating QR Repository
// ---------------------------------------------------------------------------

class RemoteSessionRepository(
    private val api: SmartAttendApi,
    private val sessionContext: SmartAttendSessionContext
) : SessionRepository {

    private val sessionsFlow = MutableStateFlow<List<AttendanceSession>>(emptyList())

    override fun observeSessions(): Flow<List<AttendanceSession>> = sessionsFlow.asStateFlow()

    fun currentSessions(): List<AttendanceSession> = sessionsFlow.value

    suspend fun refresh(): List<AttendanceSession> {
        val dtos = api.listSessions().items
        val mapped = dtos.map { mapSession(it) }
        sessionsFlow.value = mapped
        return mapped
    }

    /**
     * Fetches the live HMAC-signed rotating QR token (format: sa1.<sessionId>.<slot>.<exp>.<hmac>)
     * for an open session (Lecturer / Admin only).
     */
    suspend fun getLiveQrToken(sessionId: String): Result<SessionQrResponse> = runCatching {
        api.getSessionQr(sessionId)
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun getActiveSessions(): Result<List<AttendanceSession>> = runCatching {
        api.listSessions(status = "open").items.map { mapSession(it) }
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun getSessionById(sessionId: String): Result<AttendanceSession> = runCatching {
        sessionsFlow.value.firstOrNull { it.id == sessionId }
            ?: refresh().firstOrNull { it.id == sessionId }
            ?: throw SmartAttendApiException(404, "SESSION_NOT_FOUND", "Attendance session not found.")
    }

    override suspend fun createSession(request: CreateSessionRequest, lecturer: User): Result<AttendanceSession> =
        runCatching {
            val dto = api.createSession(
                CreateBackendSessionRequest(
                    course_id = request.courseId,
                    title = request.title.trim(),
                    method = "qr",
                    qr_rotation_seconds = sessionContext.institution?.qr_ttl_seconds ?: 30,
                    duration_minutes = request.durationMinutes.coerceIn(5, 480),
                    location_required = request.requiresLocation,
                    center_lat = request.campusLatitude,
                    center_lng = request.campusLongitude,
                    geofence_radius_meters = request.allowedRadiusMeters.roundToInt().coerceIn(10, 5000),
                    auto_open = true
                )
            )
            val qrToken = runCatching { api.getSessionQr(dto.id).qr_token }.getOrNull().orEmpty()
            val mapped = mapSession(dto, fallbackToken = qrToken)
            sessionsFlow.value = listOf(mapped) + sessionsFlow.value.filterNot { it.id == mapped.id }
            mapped
        }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun closeSession(sessionId: String): Result<AttendanceSession> = runCatching {
        val dto = api.closeSession(sessionId, CloseSessionRequest(mark_unmarked_absent = false))
        val mapped = mapSession(dto)
        sessionsFlow.value = sessionsFlow.value.map { if (it.id == sessionId) mapped else it }
        mapped
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    fun clear() {
        sessionsFlow.value = emptyList()
    }

    private fun mapSession(dto: AttendanceSessionDto, fallbackToken: String = ""): AttendanceSession {
        val startMs = SmartAttendDateParser.parseUtcMillis(dto.opened_at ?: dto.created_at)
        val endMs = SmartAttendDateParser.parseUtcMillis(dto.expires_at, fallback = startMs + 90 * 60_000L)
        val durationMins = ((endMs - startMs) / 60_000L).toInt().coerceAtLeast(1)
        val resolvedLecturerId = sessionContext.lecturerIdToUserId[dto.lecturer_id] ?: dto.lecturer_id
        val isClosed = dto.status.lowercase() != "open"

        return AttendanceSession(
            id = dto.id,
            courseId = dto.course_id,
            courseCode = dto.course_code ?: "COURSE",
            courseTitle = dto.course_title ?: "Attendance Session",
            lecturerId = resolvedLecturerId,
            lecturerName = sessionContext.userIdToName[resolvedLecturerId] ?: "Lecturer",
            title = dto.title,
            dateLabel = DateTimeUtils.formatDate(startMs),
            startTimeMillis = startMs,
            endTimeMillis = endMs,
            durationMinutes = durationMins,
            requiresLocation = dto.location_required,
            instructions = "Scan the rotating SmartAttend QR code to check in.",
            sessionToken = fallbackToken,
            campusLatitude = dto.center_lat ?: 0.0,
            campusLongitude = dto.center_lng ?: 0.0,
            allowedRadiusMeters = (dto.geofence_radius_meters ?: 100).toDouble(),
            isClosed = isClosed
        )
    }
}

// ---------------------------------------------------------------------------
// Attendance, Offline Sync & Corrections Repository
// ---------------------------------------------------------------------------

class RemoteAttendanceRepository(
    private val api: SmartAttendApi,
    private val sessionContext: SmartAttendSessionContext
) : AttendanceRepository {

    private val recordsFlow = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    private val correctionsFlow = MutableStateFlow<List<CorrectionRequest>>(emptyList())
    private val pendingOfflineQueue = mutableListOf<SyncItemRequest>()

    override fun observeAttendanceRecords(): Flow<List<AttendanceRecord>> = recordsFlow.asStateFlow()
    override fun observeCorrections(): Flow<List<CorrectionRequest>> = correctionsFlow.asStateFlow()

    suspend fun refresh(user: User, sessions: List<AttendanceSession>) {
        val loadedRecords = when (user.role) {
            UserRole.STUDENT -> {
                runCatching { api.myAttendance().records.map { mapRecord(it, sessions) } }
                    .getOrDefault(emptyList())
            }
            UserRole.LECTURER -> {
                val combined = mutableListOf<AttendanceRecord>()
                for (session in sessions.take(25)) {
                    runCatching {
                        api.getSessionRecords(session.id).items.map { mapRecord(it, sessions) }
                    }.onSuccess { combined.addAll(it) }
                }
                combined.distinctBy { it.id }
            }
            UserRole.ADMIN, UserRole.HR_MANAGER -> {
                runCatching {
                    api.attendanceReport(format = "json").items.map { row ->
                        val matchedSession = sessions.firstOrNull { it.title == row.session_title && it.courseCode == row.course_code }
                        AttendanceRecord(
                            id = row.record_id,
                            sessionId = matchedSession?.id ?: "",
                            courseId = matchedSession?.courseId ?: "",
                            courseCode = row.course_code,
                            courseTitle = row.session_title,
                            studentId = row.student_number,
                            studentNumber = row.student_number,
                            studentName = row.student_name,
                            lecturerId = matchedSession?.lecturerId ?: "",
                            lecturerName = matchedSession?.lecturerName ?: "",
                            markedAtMillis = SmartAttendDateParser.parseUtcMillis(row.checked_in_at),
                            status = mapBackendStatus(row.status),
                            verificationStatus = when {
                                !row.correction_reason.isNullOrBlank() -> VerificationStatus.MANUAL_CORRECTION
                                row.location_verified == false -> VerificationStatus.FLAGGED_LOCATION
                                row.method == "offline_sync" -> VerificationStatus.AWAITING_SERVER
                                else -> VerificationStatus.SIMULATED_VERIFIED
                            },
                            isSuspicious = row.location_verified == false,
                            note = row.correction_reason?.takeIf { it.isNotBlank() }
                        )
                    }
                }.getOrDefault(emptyList())
            }
        }
        recordsFlow.value = loadedRecords.sortedByDescending { it.markedAtMillis }

        val loadedCorrections = runCatching {
            api.listCorrectionRequests().items.map { mapCorrection(it) }
        }.getOrDefault(emptyList())
        correctionsFlow.value = loadedCorrections
    }

    override suspend fun submitAttendance(
        sessionId: String,
        student: User,
        latitude: Double?,
        longitude: Double?,
        token: String?
    ): Result<AttendanceRecord> {
        val qrToken = token?.trim().orEmpty()
        if (qrToken.isBlank()) {
            return Result.failure(
                SmartAttendApiException(400, "MISSING_QR_TOKEN", "Please scan the live rotating QR code.")
            )
        }
        val idempotencyKey = "android-${UUID.randomUUID()}"
        return try {
            val response = api.checkIn(
                idempotencyKey = idempotencyKey,
                body = CheckInRequest(
                    qr_token = qrToken,
                    client_idempotency_key = idempotencyKey,
                    latitude = latitude,
                    longitude = longitude
                )
            )
            val mapped = mapRecord(response.record, emptyList())
            recordsFlow.value = listOf(mapped) + recordsFlow.value.filterNot { it.id == mapped.id }
            Result.success(mapped)
        } catch (io: IOException) {
            if (io is SmartAttendApiException) {
                return Result.failure(io)
            }
            // Network outage — enqueue for idempotent batch sync via POST /api/v1/attendance/sync
            synchronized(pendingOfflineQueue) {
                pendingOfflineQueue.add(
                    SyncItemRequest(
                        client_idempotency_key = idempotencyKey,
                        type = "qr_check_in",
                        qr_token = qrToken,
                        latitude = latitude,
                        longitude = longitude
                    )
                )
            }
            val queued = AttendanceRecord(
                id = idempotencyKey,
                sessionId = sessionId,
                courseId = "",
                courseCode = "QUEUED",
                courseTitle = "Pending offline sync",
                studentId = student.id,
                studentNumber = student.institutionalId,
                studentName = student.fullName,
                lecturerId = "",
                lecturerName = "",
                markedAtMillis = System.currentTimeMillis(),
                status = AttendanceStatus.PENDING,
                verificationStatus = VerificationStatus.AWAITING_SERVER,
                latitude = latitude,
                longitude = longitude,
                note = "Saved offline — will sync automatically when connected."
            )
            recordsFlow.value = listOf(queued) + recordsFlow.value
            Result.success(queued)
        } catch (t: Throwable) {
            Result.failure(SmartAttendNetworkClient.parseError(t))
        }
    }

    suspend fun flushOfflineQueue(user: User) {
        val batch: List<SyncItemRequest> = synchronized(pendingOfflineQueue) {
            if (pendingOfflineQueue.isEmpty()) return
            pendingOfflineQueue.toList()
        }
        runCatching {
            api.syncOffline(SyncBatchRequest(items = batch))
            synchronized(pendingOfflineQueue) {
                pendingOfflineQueue.removeAll(batch.toSet())
            }
            // Refresh records after sync
            if (user.role == UserRole.STUDENT) {
                val latest = api.myAttendance().records.map { mapRecord(it, emptyList()) }
                recordsFlow.value = latest.sortedByDescending { it.markedAtMillis }
            }
        }
    }

    override suspend fun getAttendanceHistory(): Result<List<AttendanceRecord>> =
        Result.success(recordsFlow.value)

    override suspend fun getStudentAttendance(studentId: String): Result<List<AttendanceRecord>> = runCatching {
        val currentUserId = sessionContext.currentUserId
        val response = if (studentId == currentUserId && sessionContext.currentRole == UserRole.STUDENT) {
            api.myAttendance()
        } else {
            val profileId = sessionContext.userIdToStudentId[studentId] ?: studentId
            api.studentAttendance(profileId)
        }
        response.records.map { mapRecord(it, emptyList()) }
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun getSessionAttendance(sessionId: String): Result<List<AttendanceRecord>> = runCatching {
        api.getSessionRecords(sessionId).items.map { mapRecord(it, emptyList()) }
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun requestCorrection(
        recordId: String,
        proposedStatus: AttendanceStatus,
        reason: String,
        requestedBy: String
    ): Result<CorrectionRequest> = runCatching {
        val record = recordsFlow.value.firstOrNull { it.id == recordId }
            ?: throw SmartAttendApiException(404, "RECORD_NOT_FOUND", "Attendance record not found.")
        val dto = api.createCorrectionRequest(
            CreateCorrectionBody(
                attendance_session_id = record.sessionId,
                requested_status = mapDomainStatusToBackend(proposedStatus),
                reason = reason.trim()
            )
        )
        val mapped = mapCorrection(dto)
        correctionsFlow.value = listOf(mapped) + correctionsFlow.value
        mapped
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun resolveCorrection(correctionId: String, approved: Boolean): Result<CorrectionRequest> =
        runCatching {
            val statusStr = if (approved) "approved" else "rejected"
            val note = if (approved) "Approved via SmartAttend Android app." else "Declined via SmartAttend Android app."
            api.reviewCorrectionRequest(
                correctionId = correctionId,
                body = ReviewCorrectionBody(status = statusStr, review_note = note)
            )
            val updated = correctionsFlow.value.map { req ->
                if (req.id == correctionId) {
                    req.copy(resolution = if (approved) "Approved" else "Declined")
                } else req
            }
            correctionsFlow.value = updated
            updated.firstOrNull { it.id == correctionId }
                ?: throw SmartAttendApiException(404, "CORRECTION_NOT_FOUND", "Correction request not found.")
        }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    fun clear() {
        recordsFlow.value = emptyList()
        correctionsFlow.value = emptyList()
        synchronized(pendingOfflineQueue) { pendingOfflineQueue.clear() }
    }

    private fun mapRecord(
        dto: BackendAttendanceRecordDto,
        sessions: List<AttendanceSession>
    ): AttendanceRecord {
        val session = sessions.firstOrNull { it.id == dto.attendance_session_id }
        val resolvedStudentId = sessionContext.studentIdToUserId[dto.student_id] ?: dto.student_id
        return AttendanceRecord(
            id = dto.id,
            sessionId = dto.attendance_session_id,
            courseId = dto.course_id,
            courseCode = dto.course_code ?: session?.courseCode ?: "COURSE",
            courseTitle = dto.course_title ?: session?.courseTitle ?: dto.session_title ?: "Session",
            studentId = resolvedStudentId,
            studentNumber = dto.student_number ?: sessionContext.studentIdToNumber[dto.student_id] ?: "",
            studentName = dto.student_name ?: sessionContext.userIdToName[resolvedStudentId] ?: "Student",
            lecturerId = session?.lecturerId ?: "",
            lecturerName = session?.lecturerName ?: "",
            markedAtMillis = SmartAttendDateParser.parseUtcMillis(dto.checked_in_at),
            status = mapBackendStatus(dto.status),
            verificationStatus = mapVerificationStatus(dto),
            distanceMeters = dto.distance_meters,
            isSuspicious = dto.location_verified == false,
            note = dto.correction_reason
        )
    }

    private fun mapCorrection(dto: CorrectionRequestDto): CorrectionRequest {
        val resolution = when (dto.status.lowercase()) {
            "approved" -> "Approved"
            "rejected" -> "Declined"
            else -> "Pending"
        }
        return CorrectionRequest(
            id = dto.id,
            recordId = dto.attendance_record_id ?: dto.attendance_session_id,
            studentName = dto.student_name ?: "Student",
            courseCode = dto.course_code ?: "COURSE",
            requestedBy = dto.student_name ?: "Student",
            previousStatus = AttendanceStatus.ABSENT,
            proposedStatus = mapBackendStatus(dto.requested_status),
            reason = dto.reason,
            requestedAtMillis = SmartAttendDateParser.parseUtcMillis(dto.created_at),
            resolution = resolution
        )
    }
}

// ---------------------------------------------------------------------------
// Reports & Risk Analytics Repository
// ---------------------------------------------------------------------------

class RemoteReportRepository(
    private val api: SmartAttendApi,
    private val attendanceRepo: RemoteAttendanceRepository
) : ReportRepository {

    override suspend fun buildReport(
        title: String,
        periodLabel: String,
        courseId: String?,
        studentId: String?,
        lecturerId: String?
    ): Result<AttendanceReportSummary> = runCatching {
        val overview = runCatching { api.analyticsOverview() }.getOrNull()
        val riskItems = runCatching { api.analyticsRisk().items }.getOrDefault(emptyList())
            .filter { courseId == null || it.course_id == courseId }
            .map { r ->
                StudentRiskItem(
                    studentId = r.student_id,
                    studentNumber = r.student_number,
                    studentName = r.student_name,
                    departmentName = r.course_code,
                    percentage = r.attendance_percentage,
                    missedClasses = r.absent_count
                )
            }

        var records = attendanceRepo.getAttendanceHistory().getOrDefault(emptyList())
        if (courseId != null) records = records.filter { it.courseId == courseId }
        if (studentId != null) records = records.filter { it.studentId == studentId }
        if (lecturerId != null) records = records.filter { it.lecturerId == lecturerId }

        AttendanceReportSummary(
            title = title,
            periodLabel = periodLabel,
            totalRecords = records.size,
            presentCount = records.count { it.status == AttendanceStatus.PRESENT },
            lateCount = records.count { it.status == AttendanceStatus.LATE },
            absentCount = records.count { it.status == AttendanceStatus.ABSENT },
            pendingCount = records.count { it.status == AttendanceStatus.PENDING },
            rejectedCount = records.count { it.status == AttendanceStatus.REJECTED },
            overallPercentage = overview?.overall_rate_pct ?: 0.0,
            flaggedStudents = riskItems,
            records = records
        )
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }
}

// ---------------------------------------------------------------------------
// Notifications Repository
// ---------------------------------------------------------------------------

class RemoteNotificationRepository(
    private val api: SmartAttendApi
) : NotificationRepository {

    private val notificationsFlow = MutableStateFlow<List<NotificationItem>>(emptyList())

    suspend fun refresh(user: User) {
        val items = runCatching {
            api.listNotifications().items.map { dto ->
                NotificationItem(
                    id = dto.id,
                    userId = dto.user_id,
                    targetRole = user.role,
                    type = when (dto.type.lowercase()) {
                        "checkin_confirmed" -> NotificationType.ATTENDANCE_RECORDED
                        "attendance_updated", "attendance_corrected", "correction_reviewed" -> NotificationType.COURSE_UPDATE
                        "session_closed" -> NotificationType.SESSION_CLOSED
                        else -> NotificationType.SESSION_CREATED
                    },
                    title = dto.title,
                    message = dto.message,
                    timestampMillis = SmartAttendDateParser.parseUtcMillis(dto.created_at),
                    isRead = !dto.read_at.isNullOrBlank()
                )
            }
        }.getOrDefault(emptyList())
        notificationsFlow.value = items
    }

    override fun observeNotificationsFor(user: User): Flow<List<NotificationItem>> =
        notificationsFlow.asStateFlow()

    override suspend fun markAsRead(notificationId: String) {
        runCatching { api.markNotificationRead(notificationId) }
        notificationsFlow.value = notificationsFlow.value.map {
            if (it.id == notificationId) it.copy(isRead = true) else it
        }
    }

    override suspend fun markAllAsRead(user: User) {
        runCatching { api.markAllNotificationsRead() }
        notificationsFlow.value = notificationsFlow.value.map { it.copy(isRead = true) }
    }

    fun clear() {
        notificationsFlow.value = emptyList()
    }
}

// ---------------------------------------------------------------------------
// Admin / Directory Repository
// ---------------------------------------------------------------------------

class RemoteAdminRepository(
    private val api: SmartAttendApi,
    private val sessionContext: SmartAttendSessionContext,
    private val courseRepo: RemoteCourseRepository,
    private val sessionRepo: RemoteSessionRepository,
    private val attendanceRepo: RemoteAttendanceRepository
) : AdminRepository {

    private val studentsFlow = MutableStateFlow<List<User>>(emptyList())
    private val lecturersFlow = MutableStateFlow<List<User>>(emptyList())
    private val departmentsFlow = MutableStateFlow<List<Department>>(emptyList())
    private val semestersFlow = MutableStateFlow<List<Semester>>(
        listOf(
            Semester(
                id = "sem-current",
                academicYear = "2026/2027",
                name = "Semester 1",
                startDate = "2026-09-01",
                endDate = "2027-01-31",
                isActive = true
            )
        )
    )

    override fun observeStudents(): Flow<List<User>> = studentsFlow.asStateFlow()
    override fun observeLecturers(): Flow<List<User>> = lecturersFlow.asStateFlow()
    override fun observeDepartments(): Flow<List<Department>> = departmentsFlow.asStateFlow()
    override fun observeSemesters(): Flow<List<Semester>> = semestersFlow.asStateFlow()

    suspend fun refreshDirectories(role: UserRole) {
        if (role == UserRole.ADMIN || role == UserRole.LECTURER) {
            runCatching { api.listStudents().items }.onSuccess { list ->
                studentsFlow.value = list.map { stu ->
                    sessionContext.studentIdToUserId[stu.id] = stu.user_id
                    sessionContext.userIdToStudentId[stu.user_id] = stu.id
                    sessionContext.studentIdToNumber[stu.id] = stu.student_number
                    sessionContext.userIdToName[stu.user_id] = stu.full_name
                    User(
                        id = stu.user_id,
                        fullName = stu.full_name,
                        email = stu.email,
                        role = UserRole.STUDENT,
                        institutionalId = stu.student_number,
                        phone = "",
                        departmentId = stu.department_id,
                        departmentName = stu.department_name ?: "Department",
                        program = stu.program,
                        semesterName = stu.year_level?.let { "Year $it" },
                        isActive = stu.status == "active"
                    )
                }
            }
        }

        runCatching { api.listLecturers().items }.onSuccess { list ->
            lecturersFlow.value = list.map { lec ->
                sessionContext.lecturerIdToUserId[lec.id] = lec.user_id
                sessionContext.userIdToLecturerId[lec.user_id] = lec.id
                sessionContext.userIdToName[lec.user_id] = lec.full_name
                User(
                    id = lec.user_id,
                    fullName = lec.full_name,
                    email = lec.email,
                    role = UserRole.LECTURER,
                    institutionalId = lec.staff_number,
                    phone = "",
                    departmentId = lec.department_id,
                    departmentName = lec.department_name ?: "Department",
                    program = lec.title,
                    isActive = true
                )
            }
        }

        runCatching { api.listDepartments().items }.onSuccess { list ->
            departmentsFlow.value = list.map { dept ->
                Department(
                    id = dept.id,
                    code = dept.code,
                    name = dept.name,
                    headOfDepartment = dept.head_user_id?.let { sessionContext.userIdToName[it] } ?: "TBD",
                    studentCount = studentsFlow.value.count { it.departmentId == dept.id },
                    lecturerCount = lecturersFlow.value.count { it.departmentId == dept.id },
                    courseCount = 0,
                    averageAttendance = 0.0
                )
            }
        }
    }

    override suspend fun getDashboardSummary(): Result<AdminDashboardSummary> = runCatching {
        val overview = api.analyticsOverview()
        val courses = courseRepo.getCourses().getOrDefault(emptyList())
        val records = attendanceRepo.getAttendanceHistory().getOrDefault(emptyList())
        val stats = courses.map { course ->
            val cr = records.filter { it.courseId == course.id }
            CourseAttendanceStat(
                course = course,
                totalSessions = cr.size,
                attendedCount = cr.count { it.status == AttendanceStatus.PRESENT },
                lateCount = cr.count { it.status == AttendanceStatus.LATE },
                absentCount = cr.count { it.status == AttendanceStatus.ABSENT },
                pendingCount = cr.count { it.status == AttendanceStatus.PENDING },
                attendancePercentage = overview.overall_rate_pct
            )
        }
        AdminDashboardSummary(
            totalStudents = overview.totals.students,
            totalLecturers = overview.totals.lecturers,
            totalDepartments = overview.totals.departments,
            totalCourses = overview.totals.courses,
            activeSessions = overview.totals.open_sessions,
            averageAttendancePercentage = overview.overall_rate_pct,
            departmentComparisons = departmentsFlow.value,
            monthlyTrends = listOf(TrendPoint("Current", overview.overall_rate_pct)),
            courseStats = stats,
            suspiciousCount = records.count { it.isSuspicious }
        )
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun getRolePermissions(): Result<List<RolePermission>> = runCatching {
        api.roles().items.map { def ->
            RolePermission(
                role = SmartAttendSessionContext.mapBackendRole(def.key),
                description = def.description,
                permissions = def.permissions
            )
        }
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun upsertStudent(student: User): Result<User> = runCatching {
        val existing = studentsFlow.value.firstOrNull { it.id == student.id }
        if (existing != null) {
            api.updateUser(student.id, AdminUpdateUserRequest(full_name = student.fullName))
            studentsFlow.value = studentsFlow.value.map { if (it.id == student.id) student else it }
            student
        } else {
            val res = api.createUser(
                AdminCreateUserRequest(
                    full_name = student.fullName,
                    email = student.email,
                    password = "ChangeMe123!",
                    role = "student",
                    department_id = student.departmentId.takeIf { it.contains('-') },
                    student_number = student.institutionalId.takeIf { it.isNotBlank() },
                    program = student.program
                )
            )
            refreshDirectories(UserRole.ADMIN)
            student.copy(id = res.user.id, email = res.user.email)
        }
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun toggleUserActive(userId: String): Result<User> = runCatching {
        val all = studentsFlow.value + lecturersFlow.value
        val target = all.firstOrNull { it.id == userId }
            ?: throw SmartAttendApiException(404, "USER_NOT_FOUND", "User not found.")
        val nextActive = !target.isActive
        api.updateUser(userId, AdminUpdateUserRequest(status = if (nextActive) "active" else "suspended"))
        val updated = target.copy(isActive = nextActive)
        studentsFlow.value = studentsFlow.value.map { if (it.id == userId) updated else it }
        lecturersFlow.value = lecturersFlow.value.map { if (it.id == userId) updated else it }
        updated
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun upsertLecturer(lecturer: User): Result<User> = runCatching {
        val existing = lecturersFlow.value.firstOrNull { it.id == lecturer.id }
        if (existing != null) {
            api.updateUser(lecturer.id, AdminUpdateUserRequest(full_name = lecturer.fullName))
            lecturersFlow.value = lecturersFlow.value.map { if (it.id == lecturer.id) lecturer else it }
            lecturer
        } else {
            val res = api.createUser(
                AdminCreateUserRequest(
                    full_name = lecturer.fullName,
                    email = lecturer.email,
                    password = "ChangeMe123!",
                    role = "lecturer",
                    department_id = lecturer.departmentId.takeIf { it.contains('-') },
                    staff_number = lecturer.institutionalId.takeIf { it.isNotBlank() },
                    title = lecturer.program
                )
            )
            refreshDirectories(UserRole.ADMIN)
            lecturer.copy(id = res.user.id, email = res.user.email)
        }
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun assignLecturerToCourse(courseId: String, lecturerId: String): Result<Course> =
        Result.failure(
            SmartAttendApiException(
                501,
                "NOT_SUPPORTED",
                "Lecturer reassignment is performed when creating a course on the SmartAttend backend."
            )
        )

    override suspend fun upsertDepartment(department: Department): Result<Department> = runCatching {
        val faculties = api.listFaculties().items
        val facultyId = faculties.firstOrNull()?.id
            ?: api.createFaculty(CreateFacultyRequest(name = "General Faculty", code = "GEN")).id
        val created = api.createDepartment(
            CreateDepartmentRequest(
                faculty_id = facultyId,
                name = department.name,
                code = department.code
            )
        )
        val mapped = department.copy(id = created.id, code = created.code)
        departmentsFlow.value = listOf(mapped) + departmentsFlow.value
        mapped
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun upsertCourse(course: Course): Result<Course> = runCatching {
        val deptId = course.departmentId.takeIf { it.contains('-') }
            ?: departmentsFlow.value.firstOrNull()?.id
            ?: throw SmartAttendApiException(400, "DEPARTMENT_REQUIRED", "Create a department first.")
        val lecProfileId = sessionContext.userIdToLecturerId[course.lecturerId]
        val created = api.createCourse(
            CreateCourseRequest(
                department_id = deptId,
                lecturer_id = lecProfileId,
                code = course.code,
                title = course.title,
                credits = course.creditHours.coerceIn(1, 20)
            )
        )
        val mapped = course.copy(id = created.id, code = created.code)
        courseRepo.upsertLocal(mapped)
        mapped
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun upsertSemester(semester: Semester): Result<Semester> {
        semestersFlow.value = listOf(semester) + semestersFlow.value.filterNot { it.id == semester.id }
        return Result.success(semester)
    }

    override suspend fun setActiveSemester(semesterId: String): Result<Semester> {
        val updated = semestersFlow.value.map { it.copy(isActive = it.id == semesterId) }
        semestersFlow.value = updated
        return Result.success(
            updated.firstOrNull { it.id == semesterId } ?: updated.first()
        )
    }

    fun clear() {
        studentsFlow.value = emptyList()
        lecturersFlow.value = emptyList()
        departmentsFlow.value = emptyList()
    }
}

// ---------------------------------------------------------------------------
// Enterprise / Campus / Audit / HR Repository
// ---------------------------------------------------------------------------

class RemoteEnterpriseRepository(
    private val api: SmartAttendApi,
    private val sessionContext: SmartAttendSessionContext
) : EnterpriseRepository {

    private val defaultTenant = UniversityTenant(
        id = "smartattend-live",
        code = "SAU",
        name = "SmartAttend Backend",
        shortName = "SmartAttend",
        tagline = "Live REST API connected",
        subscriptionTier = "Enterprise",
        maxStudents = 10000,
        activeStudents = 0,
        activeCampuses = 1,
        supportEmail = "support@smartattend.edu",
        primaryHex = 0xFF0F2942,
        secondaryHex = 0xFF00B4D8
    )

    private val _activeTenant = MutableStateFlow(defaultTenant)
    override val activeTenant: StateFlow<UniversityTenant> = _activeTenant.asStateFlow()

    private val tenantsFlow = MutableStateFlow(listOf(defaultTenant))
    private val campusesFlow = MutableStateFlow<List<Campus>>(emptyList())
    private val classroomsFlow = MutableStateFlow<List<Classroom>>(emptyList())
    private val calendarFlow = MutableStateFlow<List<AcademicCalendarEvent>>(emptyList())
    private val auditLogsFlow = MutableStateFlow<List<AuditLogEntry>>(emptyList())
    private val employeesFlow = MutableStateFlow<List<EmployeeDto>>(emptyList())
    private val employeeAttendanceFlow = MutableStateFlow<List<EmployeeAttendanceDto>>(emptyList())

    fun observeEmployees(): Flow<List<EmployeeDto>> = employeesFlow.asStateFlow()
    fun observeEmployeeAttendance(): Flow<List<EmployeeAttendanceDto>> = employeeAttendanceFlow.asStateFlow()

    suspend fun refresh(role: UserRole) {
        runCatching { api.currentInstitution() }.onSuccess { inst ->
            sessionContext.institution = inst
            val tenant = UniversityTenant(
                id = inst.id,
                code = inst.code,
                name = inst.name,
                shortName = inst.code,
                tagline = "Live API • ${inst.timezone} • Threshold ${inst.attendance_threshold_pct.roundToInt()}%",
                subscriptionTier = "Live Server",
                maxStudents = 10000,
                activeStudents = 0,
                activeCampuses = 1,
                supportEmail = inst.domain?.let { "admin@$it" } ?: "admin@smartattend.edu",
                primaryHex = 0xFF0F2942,
                secondaryHex = 0xFF00B4D8
            )
            _activeTenant.value = tenant
            tenantsFlow.value = listOf(tenant)
        }

        runCatching { api.listClassrooms().items }.onSuccess { rooms ->
            val tenantId = _activeTenant.value.id
            classroomsFlow.value = rooms.map { r ->
                Classroom(
                    id = r.id,
                    tenantId = tenantId,
                    campusId = tenantId,
                    campusName = r.building,
                    building = r.building,
                    roomNumber = r.room_code,
                    capacity = r.capacity,
                    equipment = listOf("QR Check-in", "Geofence ${r.geofence_radius_meters}m"),
                    nfcTagUid = r.room_code,
                    status = "Available"
                )
            }
            if (rooms.isNotEmpty()) {
                val first = rooms.first()
                campusesFlow.value = listOf(
                    Campus(
                        id = tenantId,
                        tenantId = tenantId,
                        code = _activeTenant.value.code,
                        name = _activeTenant.value.name,
                        city = sessionContext.institution?.timezone ?: "UTC",
                        latitude = first.latitude ?: 0.0,
                        longitude = first.longitude ?: 0.0,
                        defaultRadiusMeters = first.geofence_radius_meters.toDouble(),
                        buildingCount = rooms.map { it.building }.distinct().size
                    )
                )
            }
        }

        if (role == UserRole.ADMIN) {
            runCatching { api.listAuditLogs(limit = 100).items }.onSuccess { logs ->
                auditLogsFlow.value = logs.map { log ->
                    AuditLogEntry(
                        id = log.id,
                        tenantId = log.institution_id,
                        actorName = log.actor_name,
                        actorRole = log.actor_role,
                        action = log.action,
                        detail = listOfNotNull(log.entity_type, log.reason).joinToString(" • "),
                        timestampMillis = SmartAttendDateParser.parseUtcMillis(log.created_at)
                    )
                }
            }
        }

        if (role == UserRole.ADMIN || role == UserRole.HR_MANAGER) {
            runCatching { api.listEmployees().items }.onSuccess { employeesFlow.value = it }
            runCatching { api.listEmployeeAttendance().items }.onSuccess { employeeAttendanceFlow.value = it }
        }

        // Populate calendar from live class schedules
        runCatching { api.listSchedules().items }.onSuccess { schedules ->
            val tenantId = _activeTenant.value.id
            calendarFlow.value = schedules.map { s ->
                AcademicCalendarEvent(
                    id = s.id,
                    tenantId = tenantId,
                    title = "${s.course_code ?: "Course"} — ${s.course_title ?: "Lecture"}",
                    dateLabel = "${formatDayOfWeek(s.day_of_week)} ${s.start_time}–${s.end_time}",
                    type = CalendarEventType.TERM,
                    description = s.classroom_name ?: "Scheduled class"
                )
            }
        }
    }

    suspend fun recordEmployeeCheckIn(employeeId: String? = null, note: String? = null): Result<EmployeeAttendanceDto> =
        runCatching {
            val rec = api.employeeCheckIn(EmployeeCheckInRequest(employee_id = employeeId, note = note))
            employeeAttendanceFlow.value = listOf(rec) + employeeAttendanceFlow.value
            rec
        }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override fun observeTenants(): Flow<List<UniversityTenant>> = tenantsFlow.asStateFlow()
    override fun observeCampuses(): Flow<List<Campus>> = campusesFlow.asStateFlow()
    override fun observeClassrooms(): Flow<List<Classroom>> = classroomsFlow.asStateFlow()
    override fun observeCalendarEvents(): Flow<List<AcademicCalendarEvent>> = calendarFlow.asStateFlow()
    override fun observeAuditLogs(): Flow<List<AuditLogEntry>> = auditLogsFlow.asStateFlow()

    override suspend fun getIntegrations(): Result<List<ExternalIntegrationItem>> = runCatching {
        val health = api.health()
        listOf(
            ExternalIntegrationItem(
                id = "smartattend-api",
                name = health.service ?: "SmartAttend REST API",
                category = "Backend",
                status = if (health.status == "ok") "Connected" else health.status,
                endpointHint = "/api/v1/health",
                description = "Live API v${health.version ?: "1.0.0"} (All 4 roles enabled)"
            )
        )
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun switchTenant(tenantId: String): Result<UniversityTenant> =
        Result.success(_activeTenant.value)

    override suspend fun upsertCampus(campus: Campus): Result<Campus> {
        campusesFlow.value = listOf(campus) + campusesFlow.value.filterNot { it.id == campus.id }
        return Result.success(campus)
    }

    override suspend fun upsertClassroom(classroom: Classroom): Result<Classroom> = runCatching {
        val created = api.createClassroom(
            com.ams.attendance.data.remote.CreateClassroomRequest(
                building = classroom.building,
                room_code = classroom.roomNumber,
                name = classroom.roomNumber,
                capacity = classroom.capacity
            )
        )
        val mapped = classroom.copy(id = created.id)
        classroomsFlow.value = listOf(mapped) + classroomsFlow.value
        mapped
    }.recoverCatching { throw SmartAttendNetworkClient.parseError(it) }

    override suspend fun addAuditLog(actorName: String, actorRole: String, action: String, detail: String) {
        // Backend generates immutable audit logs automatically on mutating endpoints.
    }

    fun clear() {
        campusesFlow.value = emptyList()
        classroomsFlow.value = emptyList()
        calendarFlow.value = emptyList()
        auditLogsFlow.value = emptyList()
        employeesFlow.value = emptyList()
        employeeAttendanceFlow.value = emptyList()
    }
}
