package com.ams.attendance.domain.repositories

import com.ams.attendance.domain.models.AcademicCalendarEvent
import com.ams.attendance.domain.models.AiChatMessage
import com.ams.attendance.domain.models.AiSummaryInsight
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AuditLogEntry
import com.ams.attendance.domain.models.Campus
import com.ams.attendance.domain.models.Classroom
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.ExternalIntegrationItem
import com.ams.attendance.domain.models.StudentRiskAssessment
import com.ams.attendance.domain.models.UniversityTenant
import com.ams.attendance.domain.models.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Single AI repository abstraction.
 * Currently backed by [PlaceholderAiRepository] because Firebase AI Logic setup was declined.
 * When Firebase AI Logic is enabled later, swap in a FirebaseAiRepository without changing UI.
 */
interface AiRepository {
    val isLiveAiEnabled: Boolean

    suspend fun generateAttendanceSummary(
        user: User,
        overallPercentage: Double,
        courseStats: List<CourseAttendanceStat>,
        records: List<AttendanceRecord>,
        riskAssessments: List<StudentRiskAssessment>
    ): Result<AiSummaryInsight>

    suspend fun askCampusAssistant(
        question: String,
        user: User,
        overallPercentage: Double,
        activeSessionCount: Int,
        courseStats: List<CourseAttendanceStat>
    ): Result<AiChatMessage>
}

interface EnterpriseRepository {
    val activeTenant: StateFlow<UniversityTenant>
    fun observeTenants(): Flow<List<UniversityTenant>>
    fun observeCampuses(): Flow<List<Campus>>
    fun observeClassrooms(): Flow<List<Classroom>>
    fun observeCalendarEvents(): Flow<List<AcademicCalendarEvent>>
    fun observeAuditLogs(): Flow<List<AuditLogEntry>>
    suspend fun getIntegrations(): Result<List<ExternalIntegrationItem>>

    suspend fun switchTenant(tenantId: String): Result<UniversityTenant>
    suspend fun upsertCampus(campus: Campus): Result<Campus>
    suspend fun upsertClassroom(classroom: Classroom): Result<Classroom>
    suspend fun addAuditLog(actorName: String, actorRole: String, action: String, detail: String)
}
