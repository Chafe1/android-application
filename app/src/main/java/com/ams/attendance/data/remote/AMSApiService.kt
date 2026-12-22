package com.ams.attendance.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit contract for the future FastAPI backend.
 * Replace MockRepositories with Retrofit-backed implementations when deploying backend services.
 */
interface AMSApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): LoginResponseDto

    @POST("api/auth/logout")
    suspend fun logout()

    @GET("api/students/me")
    suspend fun getCurrentStudent(): UserDto

    @GET("api/students/courses")
    suspend fun getStudentCourses(): List<Map<String, Any>>

    @GET("api/students/attendance")
    suspend fun getStudentAttendance(): List<AttendanceRecordDto>

    @GET("api/lecturers/me/courses")
    suspend fun getLecturerCourses(): List<Map<String, Any>>

    @POST("api/attendance/sessions")
    suspend fun createSession(@Body request: CreateSessionRequestDto): Map<String, Any>

    @POST("api/attendance/submit")
    suspend fun submitAttendance(@Body request: AttendanceSubmitRequestDto): AttendanceRecordDto

    @GET("api/attendance/sessions/{id}")
    suspend fun getSession(@Path("id") sessionId: String): Map<String, Any>

    @GET("api/admin/dashboard")
    suspend fun getAdminDashboard(): Map<String, Any>

    @GET("api/admin/students")
    suspend fun getStudents(): List<UserDto>

    @GET("api/admin/lecturers")
    suspend fun getLecturers(): List<UserDto>

    @GET("api/admin/courses")
    suspend fun getCourses(): List<Map<String, Any>>

    @GET("api/admin/departments")
    suspend fun getDepartments(): List<Map<String, Any>>

    @GET("api/reports/attendance")
    suspend fun getAttendanceReport(
        @Query("course_id") courseId: String? = null,
        @Query("student_id") studentId: String? = null
    ): Map<String, Any>
}
