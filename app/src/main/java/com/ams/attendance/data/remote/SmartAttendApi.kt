package com.ams.attendance.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * SmartAttend v1 REST API Contract.
 * Matches server/openapi.ts and Express routes under /api/v1/.
 */

// ---------------------------------------------------------------------------
// Error & System DTOs
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class SmartAttendValidationIssue(
    val path: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class SmartAttendApiErrorDetail(
    val code: String? = null,
    val message: String? = null,
    val details: List<SmartAttendValidationIssue>? = null
)

@JsonClass(generateAdapter = true)
data class SmartAttendApiErrorResponse(
    val error: SmartAttendApiErrorDetail? = null
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String,
    val service: String? = null,
    val version: String? = null,
    val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class SetupStatusResponse(
    val admin_initialized: Boolean = false,
    val env_passcode_configured: Boolean = false,
    val institution_count: Int = 0,
    val default_institution_code: String? = null,
    val has_sample_data: Boolean = false,
    val bootstrap_open: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RoleDefinitionDto(
    val key: String,
    val label: String,
    val description: String = "",
    val permissions: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RolesListResponse(
    val items: List<RoleDefinitionDto> = emptyList()
)

// ---------------------------------------------------------------------------
// Auth & Profile DTOs
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String,
    val institution_code: String? = null
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val full_name: String,
    val email: String,
    val password: String,
    val role: String, // "student", "lecturer", "hr_manager"
    val institution_code: String? = null,
    val department_id: String? = null,
    val student_number: String? = null,
    val program: String? = null,
    val year_level: Int? = null,
    val staff_number: String? = null,
    val employee_number: String? = null,
    val title: String? = null,
    val job_title: String? = null
)

@JsonClass(generateAdapter = true)
data class RefreshRequest(
    val refresh_token: String
)

@JsonClass(generateAdapter = true)
data class LogoutRequest(
    val refresh_token: String? = null
)

@JsonClass(generateAdapter = true)
data class ChangePasswordRequest(
    val current_password: String,
    val new_password: String
)

@JsonClass(generateAdapter = true)
data class ChangePasswordResponse(
    val updated: Boolean = false,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class LogoutResponse(
    val logged_out: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SmartAttendInstitutionDto(
    val id: String,
    val name: String,
    val code: String,
    val domain: String? = null,
    val timezone: String = "UTC",
    val default_language: String = "en",
    val supported_languages: List<String> = listOf("en"),
    val date_format: String = "YYYY-MM-DD",
    val academic_calendar: String = "semester",
    val attendance_threshold_pct: Double = 75.0,
    val late_weight: Double = 0.5,
    val qr_ttl_seconds: Int = 30,
    val location_check_enabled: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SmartAttendStudentProfileDto(
    val id: String,
    val user_id: String,
    val department_id: String,
    val student_number: String,
    val program: String? = null,
    val year_level: Int? = null,
    val status: String = "active"
)

@JsonClass(generateAdapter = true)
data class SmartAttendLecturerProfileDto(
    val id: String,
    val user_id: String,
    val department_id: String,
    val staff_number: String,
    val title: String? = null
)

@JsonClass(generateAdapter = true)
data class SmartAttendEmployeeProfileDto(
    val id: String,
    val user_id: String,
    val department_id: String,
    val employee_number: String,
    val job_title: String? = null,
    val shift_name: String? = null,
    val shift_start: String? = null,
    val shift_end: String? = null
)

@JsonClass(generateAdapter = true)
data class SmartAttendProfileBundleDto(
    val student: SmartAttendStudentProfileDto? = null,
    val lecturer: SmartAttendLecturerProfileDto? = null,
    val employee: SmartAttendEmployeeProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class SmartAttendUserDto(
    val id: String,
    val email: String,
    val full_name: String,
    val role: String,
    val institution_id: String,
    val status: String = "active",
    val language: String? = null,
    val timezone: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token_type: String,
    val access_token: String,
    val expires_in: Int,
    val expires_at: String,
    val refresh_token: String,
    val refresh_expires_at: String,
    val user: SmartAttendUserDto,
    val institution: SmartAttendInstitutionDto? = null,
    val profile: SmartAttendProfileBundleDto? = null,
    val permissions: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MeResponse(
    val user: SmartAttendUserDto,
    val institution: SmartAttendInstitutionDto? = null,
    val profile: SmartAttendProfileBundleDto? = null,
    val permissions: List<String> = emptyList()
)

// ---------------------------------------------------------------------------
// Academics & Users DTOs
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class FacultyDto(
    val id: String,
    val institution_id: String,
    val name: String,
    val code: String,
    val dean_user_id: String? = null
)

@JsonClass(generateAdapter = true)
data class FacultyListResponse(
    val items: List<FacultyDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateFacultyRequest(
    val name: String,
    val code: String
)

@JsonClass(generateAdapter = true)
data class DepartmentDto(
    val id: String,
    val institution_id: String,
    val faculty_id: String,
    val name: String,
    val code: String,
    val head_user_id: String? = null
)

@JsonClass(generateAdapter = true)
data class DepartmentListResponse(
    val items: List<DepartmentDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateDepartmentRequest(
    val faculty_id: String,
    val name: String,
    val code: String
)

@JsonClass(generateAdapter = true)
data class ClassroomDto(
    val id: String,
    val institution_id: String,
    val building: String,
    val room_code: String,
    val name: String,
    val capacity: Int = 40,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofence_radius_meters: Int = 100
)

@JsonClass(generateAdapter = true)
data class ClassroomListResponse(
    val items: List<ClassroomDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateClassroomRequest(
    val building: String,
    val room_code: String,
    val name: String,
    val capacity: Int = 40,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofence_radius_meters: Int = 100
)

@JsonClass(generateAdapter = true)
data class ScheduleDto(
    val id: String,
    val institution_id: String,
    val course_id: String,
    val classroom_id: String,
    val lecturer_id: String? = null,
    val day_of_week: Int,
    val start_time: String,
    val end_time: String,
    val effective_from: String,
    val effective_until: String,
    val course_code: String? = null,
    val course_title: String? = null,
    val classroom_name: String? = null
)

@JsonClass(generateAdapter = true)
data class ScheduleListResponse(
    val items: List<ScheduleDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CourseDto(
    val id: String,
    val institution_id: String,
    val department_id: String,
    val lecturer_id: String? = null,
    val code: String,
    val title: String,
    val credits: Int = 3,
    val academic_year: String = "2026/2027",
    val semester: String = "Semester 1",
    val min_attendance_pct: Double = 75.0,
    val department_name: String? = null,
    val lecturer_name: String? = null,
    val enrollment_count: Int = 0
)

@JsonClass(generateAdapter = true)
data class CourseListResponse(
    val items: List<CourseDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateCourseRequest(
    val department_id: String,
    val lecturer_id: String? = null,
    val code: String,
    val title: String,
    val credits: Int = 3,
    val academic_year: String = "2026/2027",
    val semester: String = "Semester 1",
    val min_attendance_pct: Double = 75.0
)

@JsonClass(generateAdapter = true)
data class EnrollmentDto(
    val id: String,
    val institution_id: String,
    val course_id: String,
    val student_id: String,
    val status: String = "active",
    val enrolled_at: String? = null
)

@JsonClass(generateAdapter = true)
data class EnrollmentListResponse(
    val items: List<EnrollmentDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateEnrollmentRequest(
    val course_id: String,
    val student_id: String,
    val status: String = "active"
)

@JsonClass(generateAdapter = true)
data class StudentDirectoryDto(
    val id: String,
    val user_id: String,
    val department_id: String,
    val student_number: String,
    val program: String? = null,
    val year_level: Int? = null,
    val status: String = "active",
    val full_name: String = "Unknown",
    val email: String = "",
    val department_name: String? = null
)

@JsonClass(generateAdapter = true)
data class StudentDirectoryListResponse(
    val items: List<StudentDirectoryDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class LecturerDirectoryDto(
    val id: String,
    val user_id: String,
    val department_id: String,
    val staff_number: String,
    val title: String? = null,
    val full_name: String = "Unknown",
    val email: String = "",
    val department_name: String? = null
)

@JsonClass(generateAdapter = true)
data class LecturerDirectoryListResponse(
    val items: List<LecturerDirectoryDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class UserListResponse(
    val items: List<SmartAttendUserDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminCreateUserRequest(
    val full_name: String,
    val email: String,
    val password: String,
    val role: String,
    val department_id: String? = null,
    val student_number: String? = null,
    val program: String? = null,
    val year_level: Int? = null,
    val staff_number: String? = null,
    val title: String? = null,
    val employee_number: String? = null,
    val job_title: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminCreateUserResponse(
    val user: SmartAttendUserDto
)

@JsonClass(generateAdapter = true)
data class AdminUpdateUserRequest(
    val full_name: String? = null,
    val status: String? = null,
    val language: String? = null,
    val timezone: String? = null
)

// ---------------------------------------------------------------------------
// Sessions & QR DTOs
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class AttendanceSessionDto(
    val id: String,
    val institution_id: String,
    val course_id: String,
    val classroom_id: String? = null,
    val lecturer_id: String,
    val title: String,
    val status: String = "scheduled", // "scheduled", "open", "closed"
    val method: String = "qr",
    val qr_rotation_seconds: Int = 30,
    val location_required: Boolean = false,
    val center_lat: Double? = null,
    val center_lng: Double? = null,
    val geofence_radius_meters: Int? = null,
    val opened_at: String? = null,
    val expires_at: String? = null,
    val closed_at: String? = null,
    val created_at: String? = null,
    val course_code: String? = null,
    val course_title: String? = null,
    val classroom_name: String? = null,
    val enrolled_count: Int = 0,
    val recorded_count: Int = 0,
    val present_count: Int = 0,
    val late_count: Int = 0,
    val absent_count: Int = 0,
    val excused_count: Int = 0
)

@JsonClass(generateAdapter = true)
data class SessionListResponse(
    val items: List<AttendanceSessionDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateBackendSessionRequest(
    val course_id: String,
    val classroom_id: String? = null,
    val title: String,
    val method: String = "qr",
    val qr_rotation_seconds: Int = 30,
    val duration_minutes: Int = 90,
    val location_required: Boolean = false,
    val center_lat: Double? = null,
    val center_lng: Double? = null,
    val geofence_radius_meters: Int? = null,
    val auto_open: Boolean = true
)

@JsonClass(generateAdapter = true)
data class CloseSessionRequest(
    val mark_unmarked_absent: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SessionQrResponse(
    val qr_token: String,
    val session_id: String,
    val slot: Long,
    val issued_at: String,
    val expires_at: String,
    val rotation_seconds: Int,
    val seconds_remaining: Int,
    val qr_svg: String? = null,
    val qr_data_url: String? = null,
    val contains_student_data: Boolean = false
)

// ---------------------------------------------------------------------------
// Attendance, Sync & Corrections DTOs
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class CheckInRequest(
    val qr_token: String,
    val client_idempotency_key: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@JsonClass(generateAdapter = true)
data class BackendAttendanceRecordDto(
    val id: String,
    val institution_id: String,
    val attendance_session_id: String,
    val course_id: String,
    val student_id: String,
    val status: String, // "present", "absent", "late", "excused"
    val method: String = "qr",
    val checked_in_at: String,
    val distance_meters: Double? = null,
    val location_verified: Boolean? = null,
    val recorded_by_user_id: String? = null,
    val correction_reason: String? = null,
    val student_number: String? = null,
    val student_name: String? = null,
    val session_title: String? = null,
    val course_code: String? = null,
    val course_title: String? = null
)

@JsonClass(generateAdapter = true)
data class CheckInResponse(
    val idempotent_replay: Boolean = false,
    val message: String? = null,
    val record: BackendAttendanceRecordDto
)

@JsonClass(generateAdapter = true)
data class SessionRecordsResponse(
    val session: AttendanceSessionDto? = null,
    val items: List<BackendAttendanceRecordDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class StudentAttendanceResponse(
    val records: List<BackendAttendanceRecordDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SyncItemRequest(
    val client_idempotency_key: String,
    val type: String = "qr_check_in",
    val qr_token: String? = null,
    val session_id: String? = null,
    val student_id: String? = null,
    val status: String? = null,
    val reason: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@JsonClass(generateAdapter = true)
data class SyncBatchRequest(
    val items: List<SyncItemRequest>
)

@JsonClass(generateAdapter = true)
data class SyncBatchResponse(
    val results: List<Map<String, Any?>> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ManualMarkRequest(
    val student_id: String,
    val status: String,
    val reason: String? = null,
    val client_idempotency_key: String? = null
)

@JsonClass(generateAdapter = true)
data class CorrectionRequestDto(
    val id: String,
    val institution_id: String,
    val attendance_record_id: String? = null,
    val attendance_session_id: String,
    val student_id: String,
    val requested_status: String,
    val reason: String,
    val status: String = "pending", // "pending", "approved", "rejected"
    val review_note: String? = null,
    val created_at: String,
    val reviewed_at: String? = null,
    val student_name: String? = null,
    val student_number: String? = null,
    val session_title: String? = null,
    val course_code: String? = null
)

@JsonClass(generateAdapter = true)
data class CorrectionListResponse(
    val items: List<CorrectionRequestDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateCorrectionBody(
    val attendance_session_id: String,
    val requested_status: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class ReviewCorrectionBody(
    val status: String, // "approved" or "rejected"
    val review_note: String
)

// ---------------------------------------------------------------------------
// Analytics, Reports, HR, Notifications & Audit DTOs
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class AnalyticsTotalsDto(
    val faculties: Int = 0,
    val departments: Int = 0,
    val courses: Int = 0,
    val students: Int = 0,
    val lecturers: Int = 0,
    val employees: Int = 0,
    val sessions: Int = 0,
    val open_sessions: Int = 0,
    val records: Int = 0,
    val pending_corrections: Int = 0
)

@JsonClass(generateAdapter = true)
data class AnalyticsOverviewResponse(
    val totals: AnalyticsTotalsDto = AnalyticsTotalsDto(),
    val overall_rate_pct: Double = 0.0,
    val late_weight: Double = 0.5,
    val threshold_pct: Double = 75.0
)

@JsonClass(generateAdapter = true)
data class RiskIndicatorDto(
    val student_id: String,
    val student_number: String,
    val student_name: String,
    val course_id: String,
    val course_code: String,
    val course_title: String,
    val attendance_percentage: Double,
    val threshold_pct: Double,
    val risk_level: String,
    val absent_count: Int,
    val late_count: Int,
    val total_sessions: Int
)

@JsonClass(generateAdapter = true)
data class RiskListResponse(
    val items: List<RiskIndicatorDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class AttendanceReportRowDto(
    val record_id: String,
    val course_code: String = "",
    val session_title: String = "",
    val student_number: String = "",
    val student_name: String = "",
    val status: String,
    val method: String = "qr",
    val checked_in_at: String,
    val location_verified: Boolean? = null,
    val correction_reason: String? = null
)

@JsonClass(generateAdapter = true)
data class AttendanceReportResponse(
    val generated_at: String,
    val total: Int = 0,
    val items: List<AttendanceReportRowDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EmployeeDto(
    val id: String,
    val user_id: String,
    val department_id: String,
    val employee_number: String,
    val job_title: String,
    val shift_name: String = "Day Shift",
    val shift_start: String = "08:30",
    val shift_end: String = "17:00",
    val full_name: String = "Unknown",
    val email: String = "",
    val department_name: String? = null
)

@JsonClass(generateAdapter = true)
data class EmployeeListResponse(
    val items: List<EmployeeDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class EmployeeCheckInRequest(
    val employee_id: String? = null,
    val note: String? = null
)

@JsonClass(generateAdapter = true)
data class EmployeeAttendanceDto(
    val id: String,
    val employee_id: String,
    val work_date: String,
    val checked_in_at: String,
    val status: String,
    val minutes_late: Int = 0,
    val note: String? = null,
    val employee_number: String? = null,
    val full_name: String = "Unknown",
    val shift_name: String? = null
)

@JsonClass(generateAdapter = true)
data class EmployeeAttendanceListResponse(
    val items: List<EmployeeAttendanceDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    val id: String,
    val user_id: String,
    val type: String,
    val title: String,
    val message: String,
    val read_at: String? = null,
    val created_at: String
)

@JsonClass(generateAdapter = true)
data class NotificationListResponse(
    val items: List<NotificationDto> = emptyList(),
    val unread_count: Int = 0,
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class AuditLogDto(
    val id: String,
    val institution_id: String,
    val actor_user_id: String? = null,
    val actor_role: String = "system",
    val action: String,
    val entity_type: String,
    val entity_id: String,
    val reason: String? = null,
    val created_at: String,
    val actor_name: String = "System",
    val actor_email: String? = null
)

@JsonClass(generateAdapter = true)
data class AuditLogListResponse(
    val items: List<AuditLogDto> = emptyList(),
    val total: Int = 0
)

// ---------------------------------------------------------------------------
// Retrofit Service Interface
// ---------------------------------------------------------------------------

interface SmartAttendApi {

    // System & Setup
    @GET("health")
    suspend fun health(): HealthResponse

    @GET("setup/status")
    suspend fun setupStatus(): SetupStatusResponse

    @GET("roles")
    suspend fun roles(): RolesListResponse

    // Auth
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AuthResponse

    @POST("auth/logout")
    suspend fun logout(@Body body: LogoutRequest): LogoutResponse

    @GET("auth/me")
    suspend fun me(): MeResponse

    @POST("auth/change-password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): ChangePasswordResponse

    // Institution & Academics
    @GET("institutions/current")
    suspend fun currentInstitution(): SmartAttendInstitutionDto

    @GET("faculties")
    suspend fun listFaculties(): FacultyListResponse

    @POST("faculties")
    suspend fun createFaculty(@Body body: CreateFacultyRequest): FacultyDto

    @GET("departments")
    suspend fun listDepartments(): DepartmentListResponse

    @POST("departments")
    suspend fun createDepartment(@Body body: CreateDepartmentRequest): DepartmentDto

    @GET("classrooms")
    suspend fun listClassrooms(): ClassroomListResponse

    @POST("classrooms")
    suspend fun createClassroom(@Body body: CreateClassroomRequest): ClassroomDto

    @GET("schedules")
    suspend fun listSchedules(@Query("course_id") courseId: String? = null): ScheduleListResponse

    // Users & Courses
    @GET("users")
    suspend fun listUsers(@Query("role") role: String? = null): UserListResponse

    @POST("users")
    suspend fun createUser(@Body body: AdminCreateUserRequest): AdminCreateUserResponse

    @PATCH("users/{id}")
    suspend fun updateUser(
        @Path("id") userId: String,
        @Body body: AdminUpdateUserRequest
    ): SmartAttendUserDto

    @GET("students")
    suspend fun listStudents(): StudentDirectoryListResponse

    @GET("lecturers")
    suspend fun listLecturers(): LecturerDirectoryListResponse

    @GET("courses")
    suspend fun listCourses(): CourseListResponse

    @POST("courses")
    suspend fun createCourse(@Body body: CreateCourseRequest): CourseDto

    @GET("enrollments")
    suspend fun listEnrollments(@Query("course_id") courseId: String? = null): EnrollmentListResponse

    @POST("enrollments")
    suspend fun createEnrollment(@Body body: CreateEnrollmentRequest): EnrollmentDto

    @DELETE("enrollments/{id}")
    suspend fun deleteEnrollment(@Path("id") enrollmentId: String): Map<String, Any?>

    // Sessions & Rotating QR
    @GET("sessions")
    suspend fun listSessions(
        @Query("course_id") courseId: String? = null,
        @Query("status") status: String? = null
    ): SessionListResponse

    @POST("sessions")
    suspend fun createSession(@Body body: CreateBackendSessionRequest): AttendanceSessionDto

    @POST("sessions/{id}/open")
    suspend fun openSession(@Path("id") sessionId: String): AttendanceSessionDto

    @POST("sessions/{id}/close")
    suspend fun closeSession(
        @Path("id") sessionId: String,
        @Body body: CloseSessionRequest = CloseSessionRequest()
    ): AttendanceSessionDto

    @GET("sessions/{id}/qr")
    suspend fun getSessionQr(@Path("id") sessionId: String): SessionQrResponse

    @GET("sessions/{id}/records")
    suspend fun getSessionRecords(@Path("id") sessionId: String): SessionRecordsResponse

    @POST("sessions/{id}/manual")
    suspend fun markManual(
        @Path("id") sessionId: String,
        @Body body: ManualMarkRequest
    ): Map<String, Any?>

    // Attendance & Offline Sync
    @POST("attendance/check-in")
    suspend fun checkIn(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CheckInRequest
    ): CheckInResponse

    @POST("attendance/sync")
    suspend fun syncOffline(@Body body: SyncBatchRequest): SyncBatchResponse

    @GET("attendance/me")
    suspend fun myAttendance(): StudentAttendanceResponse

    @GET("attendance/students/{studentId}")
    suspend fun studentAttendance(@Path("studentId") studentId: String): StudentAttendanceResponse

    // Correction Requests
    @GET("correction-requests")
    suspend fun listCorrectionRequests(): CorrectionListResponse

    @POST("correction-requests")
    suspend fun createCorrectionRequest(@Body body: CreateCorrectionBody): CorrectionRequestDto

    @PATCH("correction-requests/{id}")
    suspend fun reviewCorrectionRequest(
        @Path("id") correctionId: String,
        @Body body: ReviewCorrectionBody
    ): Map<String, Any?>

    // Analytics & Reports
    @GET("analytics/overview")
    suspend fun analyticsOverview(): AnalyticsOverviewResponse

    @GET("analytics/risk")
    suspend fun analyticsRisk(): RiskListResponse

    @GET("reports/attendance")
    suspend fun attendanceReport(@Query("format") format: String = "json"): AttendanceReportResponse

    // HR / Employees
    @GET("employees")
    suspend fun listEmployees(): EmployeeListResponse

    @POST("employees/check-in")
    suspend fun employeeCheckIn(@Body body: EmployeeCheckInRequest = EmployeeCheckInRequest()): EmployeeAttendanceDto

    @GET("employees/attendance")
    suspend fun listEmployeeAttendance(): EmployeeAttendanceListResponse

    // Notifications & Audit
    @GET("notifications")
    suspend fun listNotifications(): NotificationListResponse

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") notificationId: String): NotificationDto

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): Map<String, Any?>

    @GET("audit-logs")
    suspend fun listAuditLogs(@Query("limit") limit: Int = 100): AuditLogListResponse

    // Admin Sample Data Helper
    @POST("admin/seed-sample")
    suspend fun seedSampleData(): Map<String, Any?>
}
