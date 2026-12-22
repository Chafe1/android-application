package com.ams.attendance.domain.models

/**
 * Enterprise, multi-tenant, campus, AI, and security domain models.
 * Every record carries a tenantId (universityId) so the future FastAPI + PostgreSQL
 * backend can enforce strict multi-tenant row-level isolation.
 */
data class UniversityTenant(
    val id: String,
    val code: String,
    val name: String,
    val shortName: String,
    val tagline: String,
    val subscriptionTier: String,
    val maxStudents: Int,
    val activeStudents: Int,
    val activeCampuses: Int,
    val supportEmail: String,
    val primaryHex: Long,
    val secondaryHex: Long
)

data class Campus(
    val id: String,
    val tenantId: String,
    val code: String,
    val name: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val defaultRadiusMeters: Double,
    val buildingCount: Int
)

data class Classroom(
    val id: String,
    val tenantId: String,
    val campusId: String,
    val campusName: String,
    val building: String,
    val roomNumber: String,
    val capacity: Int,
    val equipment: List<String>,
    val nfcTagUid: String,
    val status: String // "Available", "In Session", "Maintenance"
)

data class TimetableSlot(
    val id: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val lecturerName: String,
    val dayOfWeek: String, // "Mon", "Tue", "Wed", "Thu", "Fri"
    val startTime: String,
    val endTime: String,
    val room: String,
    val campusName: String
)

enum class CalendarEventType(val label: String) {
    TERM("Academic Term"),
    EXAM("Examination"),
    HOLIDAY("Holiday"),
    DEADLINE("Deadline"),
    EVENT("Campus Event")
}

data class AcademicCalendarEvent(
    val id: String,
    val tenantId: String,
    val title: String,
    val dateLabel: String,
    val type: CalendarEventType,
    val description: String
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressLabel: String,
    val progressFraction: Float
)

enum class RiskLevel(val label: String) {
    LOW("Low Risk"),
    MODERATE("Moderate"),
    HIGH("High Risk"),
    CRITICAL("Critical")
}

data class StudentRiskAssessment(
    val studentId: String,
    val studentName: String,
    val studentNumber: String,
    val departmentName: String,
    val attendanceRate: Double,
    val missedCount: Int,
    val lateCount: Int,
    val flaggedCount: Int,
    val riskScore: Int, // 0..100
    val riskLevel: RiskLevel,
    val reasons: List<String>
)

data class SuspiciousPatternAlert(
    val id: String,
    val severity: String, // "High", "Medium", "Low"
    val title: String,
    val description: String,
    val courseCode: String,
    val studentName: String?,
    val detectedAtMillis: Long
)

data class AuditLogEntry(
    val id: String,
    val tenantId: String,
    val actorName: String,
    val actorRole: String,
    val action: String,
    val detail: String,
    val timestampMillis: Long
)

data class ExternalIntegrationItem(
    val id: String,
    val name: String,
    val category: String, // "LMS", "SIS / ERP", "Identity (SSO)", "Messaging"
    val status: String, // "Contract Ready", "Planned", "Sandbox Mock"
    val endpointHint: String,
    val description: String
)

data class AiChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMillis: Long,
    val isPlaceholder: Boolean = true
)

data class AiSummaryInsight(
    val headline: String,
    val summary: String,
    val recommendations: List<String>,
    val isPlaceholder: Boolean = true
)
