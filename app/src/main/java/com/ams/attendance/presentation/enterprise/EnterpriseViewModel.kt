package com.ams.attendance.presentation.enterprise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.domain.models.AcademicCalendarEvent
import com.ams.attendance.domain.models.AuditLogEntry
import com.ams.attendance.domain.models.Campus
import com.ams.attendance.domain.models.Classroom
import com.ams.attendance.domain.models.ExternalIntegrationItem
import com.ams.attendance.domain.models.UniversityTenant
import com.ams.attendance.domain.repositories.EnterpriseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EnterpriseViewModel(
    private val enterpriseRepository: EnterpriseRepository
) : ViewModel() {

    val activeTenant: StateFlow<UniversityTenant> = enterpriseRepository.activeTenant

    val tenants: StateFlow<List<UniversityTenant>> = enterpriseRepository.observeTenants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val campuses: StateFlow<List<Campus>> = enterpriseRepository.observeCampuses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classrooms: StateFlow<List<Classroom>> = enterpriseRepository.observeClassrooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEvents: StateFlow<List<AcademicCalendarEvent>> = enterpriseRepository.observeCalendarEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntry>> = enterpriseRepository.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _integrations = MutableStateFlow<List<ExternalIntegrationItem>>(emptyList())
    val integrations: StateFlow<List<ExternalIntegrationItem>> = _integrations.asStateFlow()

    init {
        viewModelScope.launch {
            enterpriseRepository.getIntegrations().onSuccess { _integrations.value = it }
        }
    }

    fun switchTenant(tenantId: String) = viewModelScope.launch {
        enterpriseRepository.switchTenant(tenantId)
    }

    fun saveClassroom(
        existingId: String,
        campus: Campus,
        building: String,
        roomNumber: String,
        capacity: Int,
        nfcTagUid: String,
        status: String
    ) = viewModelScope.launch {
        enterpriseRepository.upsertClassroom(
            Classroom(
                id = existingId,
                tenantId = activeTenant.value.id,
                campusId = campus.id,
                campusName = campus.name,
                building = building.trim(),
                roomNumber = roomNumber.trim(),
                capacity = capacity.coerceAtLeast(10),
                equipment = listOf("Projector", "NFC Wall Reader"),
                nfcTagUid = nfcTagUid.trim().ifEmpty { "04:AA:BB:CC:DD:EE:80" },
                status = status
            )
        )
    }

    fun logEvent(actorName: String, actorRole: String, action: String, detail: String) = viewModelScope.launch {
        enterpriseRepository.addAuditLog(actorName, actorRole, action, detail)
    }
}
