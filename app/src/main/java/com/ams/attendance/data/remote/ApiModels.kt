package com.ams.attendance.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Proposed DTO contracts for future FastAPI + PostgreSQL backend integration.
 * No live HTTP calls are executed while MockAppContainer is active.
 */
@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class LoginResponseDto(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_type") val tokenType: String,
    @Json(name = "user") val user: UserDto
)

@JsonClass(generateAdapter = true)
data class UserDto(
    @Json(name = "id") val id: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "role") val role: String,
    @Json(name = "institutional_id") val institutionalId: String,
    @Json(name = "department_id") val departmentId: String
)

@JsonClass(generateAdapter = true)
data class CreateSessionRequestDto(
    @Json(name = "course_id") val courseId: String,
    @Json(name = "title") val title: String,
    @Json(name = "duration_minutes") val durationMinutes: Int,
    @Json(name = "requires_location") val requiresLocation: Boolean,
    @Json(name = "instructions") val instructions: String
)

@JsonClass(generateAdapter = true)
data class AttendanceSubmitRequestDto(
    @Json(name = "session_id") val sessionId: String,
    @Json(name = "token") val token: String,
    @Json(name = "latitude") val latitude: Double?,
    @Json(name = "longitude") val longitude: Double?
)

@JsonClass(generateAdapter = true)
data class AttendanceRecordDto(
    @Json(name = "id") val id: String,
    @Json(name = "session_id") val sessionId: String,
    @Json(name = "course_code") val courseCode: String,
    @Json(name = "status") val status: String,
    @Json(name = "verification_status") val verificationStatus: String,
    @Json(name = "marked_at_epoch_ms") val markedAtEpochMs: Long
)
