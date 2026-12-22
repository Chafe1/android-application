package com.ams.attendance.data.repositories

import com.ams.attendance.data.mock.EnterpriseMockData
import com.ams.attendance.domain.models.AcademicCalendarEvent
import com.ams.attendance.domain.models.AuditLogEntry
import com.ams.attendance.domain.models.Campus
import com.ams.attendance.domain.models.Classroom
import com.ams.attendance.domain.models.ExternalIntegrationItem
import com.ams.attendance.domain.models.UniversityTenant
import com.ams.attendance.domain.repositories.EnterpriseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * In-memory multi-tenant mock implementation of [EnterpriseRepository].
 * Automatically scopes campuses, classrooms, calendar events, and audit logs to [activeTenant].
 */
class MockEnterpriseRepository : EnterpriseRepository {

    private val tenantsFlow = MutableStateFlow(EnterpriseMockData.defaultTenants())
    private val _activeTenant = MutableStateFlow(tenantsFlow.value.first())
    override val activeTenant: StateFlow<UniversityTenant> = _activeTenant.asStateFlow()

    private val campusesFlow = MutableStateFlow(EnterpriseMockData.defaultCampuses())
    private val classroomsFlow = MutableStateFlow(EnterpriseMockData.defaultClassrooms())
    private val calendarFlow = MutableStateFlow(EnterpriseMockData.defaultCalendarEvents())
    private val auditLogsFlow = MutableStateFlow(EnterpriseMockData.defaultAuditLogs())

    override fun observeTenants(): Flow<List<UniversityTenant>> = tenantsFlow.asStateFlow()

    override fun observeCampuses(): Flow<List<Campus>> =
        campusesFlow.map { list -> list.filter { it.tenantId == _activeTenant.value.id } }

    override fun observeClassrooms(): Flow<List<Classroom>> =
        classroomsFlow.map { list -> list.filter { it.tenantId == _activeTenant.value.id } }

    override fun observeCalendarEvents(): Flow<List<AcademicCalendarEvent>> =
        calendarFlow.map { list -> list.filter { it.tenantId == _activeTenant.value.id } }

    override fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        auditLogsFlow.map { list ->
            list.filter { it.tenantId == _activeTenant.value.id }
                .sortedByDescending { it.timestampMillis }
        }

    override suspend fun getIntegrations(): Result<List<ExternalIntegrationItem>> {
        return Result.success(EnterpriseMockData.defaultIntegrations())
    }

    override suspend fun switchTenant(tenantId: String): Result<UniversityTenant> {
        val target = tenantsFlow.value.find { it.id == tenantId }
            ?: return Result.failure(IllegalArgumentException("Unknown university tenant: $tenantId"))
        _activeTenant.value = target
        addAuditLog(
            actorName = "System Switcher",
            actorRole = "Administrator",
            action = "TENANT_SWITCHED",
            detail = "Active institutional workspace changed to ${target.name} (${target.code})"
        )
        return Result.success(target)
    }

    override suspend fun upsertCampus(campus: Campus): Result<Campus> {
        val normalized = if (campus.id.isBlank()) {
            campus.copy(id = "cmp_${UUID.randomUUID().toString().take(6)}", tenantId = _activeTenant.value.id)
        } else {
            campus.copy(tenantId = _activeTenant.value.id)
        }
        campusesFlow.update { current ->
            val exists = current.any { it.id == normalized.id }
            if (exists) current.map { if (it.id == normalized.id) normalized else it }
            else current + normalized
        }
        addAuditLog(
            actorName = "Campus Admin",
            actorRole = "Administrator",
            action = "CAMPUS_SAVED",
            detail = "Saved campus ${normalized.name} (${normalized.code}) in ${normalized.city}"
        )
        return Result.success(normalized)
    }

    override suspend fun upsertClassroom(classroom: Classroom): Result<Classroom> {
        val normalized = if (classroom.id.isBlank()) {
            classroom.copy(id = "rm_${UUID.randomUUID().toString().take(6)}", tenantId = _activeTenant.value.id)
        } else {
            classroom.copy(tenantId = _activeTenant.value.id)
        }
        classroomsFlow.update { current ->
            val exists = current.any { it.id == normalized.id }
            if (exists) current.map { if (it.id == normalized.id) normalized else it }
            else current + normalized
        }
        addAuditLog(
            actorName = "Facility Admin",
            actorRole = "Administrator",
            action = "CLASSROOM_SAVED",
            detail = "Updated ${normalized.building} ${normalized.roomNumber} (cap ${normalized.capacity}, status: ${normalized.status})"
        )
        return Result.success(normalized)
    }

    override suspend fun addAuditLog(actorName: String, actorRole: String, action: String, detail: String) {
        val entry = AuditLogEntry(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            tenantId = _activeTenant.value.id,
            actorName = actorName,
            actorRole = actorRole,
            action = action,
            detail = detail,
            timestampMillis = System.currentTimeMillis()
        )
        auditLogsFlow.update { listOf(entry) + it }
    }
}
