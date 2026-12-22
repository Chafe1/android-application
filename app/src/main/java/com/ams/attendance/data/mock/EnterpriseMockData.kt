package com.ams.attendance.data.mock

import com.ams.attendance.domain.models.AcademicCalendarEvent
import com.ams.attendance.domain.models.AuditLogEntry
import com.ams.attendance.domain.models.CalendarEventType
import com.ams.attendance.domain.models.Campus
import com.ams.attendance.domain.models.Classroom
import com.ams.attendance.domain.models.ExternalIntegrationItem
import com.ams.attendance.domain.models.TimetableSlot
import com.ams.attendance.domain.models.UniversityTenant

/**
 * Multi-tenant demo dataset for campuses, classrooms, timetable, calendar,
 * audit logs, and external integration contracts.
 */
object EnterpriseMockData {

    private const val HOUR_MS = 3_600_000L

    fun defaultTenants(): List<UniversityTenant> = listOf(
        UniversityTenant(
            id = "ten_meridian",
            code = "MUT",
            name = "Meridian University of Technology",
            shortName = "Meridian Tech",
            tagline = "Precision Attendance & Smart Campus",
            subscriptionTier = "Enterprise Multi-Campus",
            maxStudents = 25000,
            activeStudents = 14820,
            activeCampuses = 2,
            supportEmail = "registry@meridiantech.edu",
            primaryHex = 0xFF0B1B3B,
            secondaryHex = 0xFF0D9488
        ),
        UniversityTenant(
            id = "ten_harbor",
            code = "HSU",
            name = "Harborview State University",
            shortName = "Harborview State",
            tagline = "Academic Integrity Across Every Hall",
            subscriptionTier = "Institutional Pro",
            maxStudents = 12000,
            activeStudents = 7640,
            activeCampuses = 2,
            supportEmail = "itsupport@harborview.edu",
            primaryHex = 0xFF1E3A5F,
            secondaryHex = 0xFFD97706
        )
    )

    fun defaultCampuses(): List<Campus> = listOf(
        Campus(
            id = "cmp_main",
            tenantId = "ten_meridian",
            code = "MAIN",
            name = "Main Engineering Campus",
            city = "Victoria Island",
            latitude = 6.5244,
            longitude = 3.3792,
            defaultRadiusMeters = 250.0,
            buildingCount = 12
        ),
        Campus(
            id = "cmp_north",
            tenantId = "ten_meridian",
            code = "NORTH",
            name = "North Innovation Park",
            city = "Ikeja North",
            latitude = 6.5833,
            longitude = 3.3500,
            defaultRadiusMeters = 200.0,
            buildingCount = 6
        ),
        Campus(
            id = "cmp_bay",
            tenantId = "ten_harbor",
            code = "BAY",
            name = "Bayfront Central Campus",
            city = "Harbor District",
            latitude = 6.4500,
            longitude = 3.4200,
            defaultRadiusMeters = 220.0,
            buildingCount = 9
        ),
        Campus(
            id = "cmp_west",
            tenantId = "ten_harbor",
            code = "WEST",
            name = "West Science Annex",
            city = "Oakridge",
            latitude = 6.4950,
            longitude = 3.3600,
            defaultRadiusMeters = 180.0,
            buildingCount = 4
        )
    )

    fun defaultClassrooms(): List<Classroom> = listOf(
        Classroom(
            id = "rm_101",
            tenantId = "ten_meridian",
            campusId = "cmp_main",
            campusName = "Main Engineering Campus",
            building = "Turing Hall",
            roomNumber = "LT-101",
            capacity = 180,
            equipment = listOf("4K Projector", "Smart Mic", "NFC Wall Reader"),
            nfcTagUid = "04:A2:B1:7C:9E:10:80",
            status = "In Session"
        ),
        Classroom(
            id = "rm_204",
            tenantId = "ten_meridian",
            campusId = "cmp_main",
            campusName = "Main Engineering Campus",
            building = "Lovelace Center",
            roomNumber = "LAB-204",
            capacity = 60,
            equipment = listOf("Dual Displays", "Ethernet", "NFC Desk Puck"),
            nfcTagUid = "04:C8:3F:11:4D:22:80",
            status = "Available"
        ),
        Classroom(
            id = "rm_302",
            tenantId = "ten_meridian",
            campusId = "cmp_main",
            campusName = "Main Engineering Campus",
            building = "Faraday Wing",
            roomNumber = "SR-302",
            capacity = 85,
            equipment = listOf("Interactive Board", "AC"),
            nfcTagUid = "04:7B:E2:44:8A:09:80",
            status = "Available"
        ),
        Classroom(
            id = "rm_n12",
            tenantId = "ten_meridian",
            campusId = "cmp_north",
            campusName = "North Innovation Park",
            building = "AI Pavilion",
            roomNumber = "AMP-12",
            capacity = 120,
            equipment = listOf("Acoustic Array", "Hybrid Camera", "NFC Reader"),
            nfcTagUid = "04:19:D4:55:F2:31:80",
            status = "Maintenance"
        ),
        Classroom(
            id = "rm_b10",
            tenantId = "ten_harbor",
            campusId = "cmp_bay",
            campusName = "Bayfront Central Campus",
            building = "Maritime Hall",
            roomNumber = "H-110",
            capacity = 140,
            equipment = listOf("Laser Projector", "NFC Reader"),
            nfcTagUid = "04:5E:8A:21:0C:77:80",
            status = "Available"
        ),
        Classroom(
            id = "rm_w05",
            tenantId = "ten_harbor",
            campusId = "cmp_west",
            campusName = "West Science Annex",
            building = "Curie Lab",
            roomNumber = "W-005",
            capacity = 50,
            equipment = listOf("Lab Benches", "Safety Display"),
            nfcTagUid = "04:9F:33:6B:18:45:80",
            status = "In Session"
        )
    )

    fun defaultTimetableSlots(): List<TimetableSlot> = listOf(
        TimetableSlot("tt_1", "crs_1", "CSC 301", "Data Structures & Algorithms", "Dr. Samuel Adeyemi", "Mon", "08:30", "10:00", "LT-101", "Main Engineering Campus"),
        TimetableSlot("tt_2", "crs_2", "CSC 305", "Database Management Systems", "Dr. Samuel Adeyemi", "Mon", "11:00", "12:30", "LAB-204", "Main Engineering Campus"),
        TimetableSlot("tt_3", "crs_3", "SWE 302", "Software Architecture", "Prof. Grace Okafor", "Tue", "09:00", "10:30", "SR-302", "Main Engineering Campus"),
        TimetableSlot("tt_4", "crs_4", "MTH 301", "Numerical Methods", "Dr. Michael Chen", "Tue", "13:00", "14:30", "LT-101", "Main Engineering Campus"),
        TimetableSlot("tt_5", "crs_1", "CSC 301", "Data Structures & Algorithms", "Dr. Samuel Adeyemi", "Wed", "08:30", "10:00", "LT-101", "Main Engineering Campus"),
        TimetableSlot("tt_6", "crs_5", "CSC 312", "Mobile App Engineering", "Dr. Samuel Adeyemi", "Wed", "14:00", "16:00", "LAB-204", "Main Engineering Campus"),
        TimetableSlot("tt_7", "crs_2", "CSC 305", "Database Management Systems", "Dr. Samuel Adeyemi", "Thu", "10:00", "11:30", "LAB-204", "Main Engineering Campus"),
        TimetableSlot("tt_8", "crs_3", "SWE 302", "Software Architecture", "Prof. Grace Okafor", "Thu", "13:30", "15:00", "AMP-12", "North Innovation Park"),
        TimetableSlot("tt_9", "crs_4", "MTH 301", "Numerical Methods", "Dr. Michael Chen", "Fri", "09:00", "10:30", "SR-302", "Main Engineering Campus"),
        TimetableSlot("tt_10", "crs_5", "CSC 312", "Mobile App Engineering", "Dr. Samuel Adeyemi", "Fri", "11:30", "13:00", "LAB-204", "Main Engineering Campus")
    )

    fun defaultCalendarEvents(): List<AcademicCalendarEvent> = listOf(
        AcademicCalendarEvent("cal_1", "ten_meridian", "Spring Semester Begins", "Jan 13, 2027", CalendarEventType.TERM, "First day of lectures across all departments."),
        AcademicCalendarEvent("cal_2", "ten_meridian", "Add / Drop Deadline", "Jan 27, 2027", CalendarEventType.DEADLINE, "Final date to modify course registrations without penalty."),
        AcademicCalendarEvent("cal_3", "ten_meridian", "Smart Campus Innovation Week", "Feb 17 – Feb 21", CalendarEventType.EVENT, "Workshops on IoT classrooms, NFC identity, and research demos."),
        AcademicCalendarEvent("cal_4", "ten_meridian", "Midterm Examinations", "Mar 08 – Mar 14", CalendarEventType.EXAM, "Minimum 70% attendance advisory issued one week prior."),
        AcademicCalendarEvent("cal_5", "ten_meridian", "Mid-Semester Break", "Mar 22 – Mar 26", CalendarEventType.HOLIDAY, "No scheduled lectures or laboratory sessions."),
        AcademicCalendarEvent("cal_6", "ten_meridian", "Attendance Appeal Window", "Apr 19 – Apr 23", CalendarEventType.DEADLINE, "Students may submit correction appeals before final sign-off."),
        AcademicCalendarEvent("cal_7", "ten_meridian", "Final Examinations", "May 03 – May 18", CalendarEventType.EXAM, "Exam eligibility requires ≥75% verified attendance."),
        AcademicCalendarEvent("cal_8", "ten_harbor", "Harborview Spring Convocation", "Feb 04, 2027", CalendarEventType.EVENT, "Annual institutional opening assembly at Bayfront Hall."),
        AcademicCalendarEvent("cal_9", "ten_harbor", "Harborview Midterm Period", "Mar 15 – Mar 21", CalendarEventType.EXAM, "All campus attendance audits locked before midterm exams.")
    )

    fun defaultAuditLogs(): List<AuditLogEntry> {
        val now = System.currentTimeMillis()
        return listOf(
            AuditLogEntry("aud_1", "ten_meridian", "Dr. Victoria Sterling", "Administrator", "TENANT_POLICY_SYNC", "Updated geofence default radius to 250m for Main Engineering Campus", now - 2 * HOUR_MS),
            AuditLogEntry("aud_2", "ten_meridian", "Dr. Samuel Adeyemi", "Lecturer", "SESSION_CREATED", "Started CSC 301 rotating QR session (30s signed token window)", now - 5 * HOUR_MS),
            AuditLogEntry("aud_3", "ten_meridian", "Amara Okonkwo", "Student", "CHECKIN_RECORDED", "Verified QR + campus location check-in for CSC 301", now - 4 * HOUR_MS),
            AuditLogEntry("aud_4", "ten_meridian", "System Guard", "Security", "ANOMALY_FLAGGED", "Flagged out-of-radius attendance attempt (~620m from LT-101)", now - 9 * HOUR_MS),
            AuditLogEntry("aud_5", "ten_meridian", "Dr. Victoria Sterling", "Administrator", "PERMISSION_MATRIX_REVIEW", "Confirmed RBAC rules for Student, Lecturer, and Admin roles", now - 24 * HOUR_MS),
            AuditLogEntry("aud_6", "ten_harbor", "Registrar Office", "Administrator", "TENANT_INITIALIZED", "Provisioned Harborview State tenant namespace with 2 campuses", now - 48 * HOUR_MS)
        )
    }

    fun defaultIntegrations(): List<ExternalIntegrationItem> = listOf(
        ExternalIntegrationItem(
            id = "int_canvas",
            name = "Canvas LMS",
            category = "LMS",
            status = "Contract Ready",
            endpointHint = "POST /v1/tenants/{tid}/lms/canvas/sync",
            description = "Sync rosters, course codes, and attendance gradebook exports via LTI 1.3."
        ),
        ExternalIntegrationItem(
            id = "int_moodle",
            name = "Moodle",
            category = "LMS",
            status = "Planned",
            endpointHint = "GET /v1/tenants/{tid}/lms/moodle/courses",
            description = "Bi-directional enrollment and session schedule synchronization."
        ),
        ExternalIntegrationItem(
            id = "int_banner",
            name = "Ellucian Banner SIS",
            category = "SIS / ERP",
            status = "Contract Ready",
            endpointHint = "POST /v1/tenants/{tid}/sis/banner/roster",
            description = "Official academic calendar, student ID lifecycle, and exam-eligibility feeds."
        ),
        ExternalIntegrationItem(
            id = "int_sso",
            name = "SAML 2.0 / OIDC SSO",
            category = "Identity (SSO)",
            status = "Sandbox Mock",
            endpointHint = "POST /v1/auth/sso/{tenantCode}/callback",
            description = "Institutional single sign-on supporting Microsoft Entra ID, Okta, and Google Workspace."
        ),
        ExternalIntegrationItem(
            id = "int_fcm",
            name = "Push Messaging Gateway",
            category = "Messaging",
            status = "Planned",
            endpointHint = "POST /v1/tenants/{tid}/notifications/dispatch",
            description = "Real-time class reminders, low-attendance alerts, and session-open broadcasts."
        )
    )
}
