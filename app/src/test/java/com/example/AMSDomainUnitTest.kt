package com.example

import com.ams.attendance.core.constants.AppConstants
import com.ams.attendance.core.utils.QrPayloadCodec
import com.ams.attendance.core.utils.QrSessionPayload
import com.ams.attendance.core.utils.SignedQrTokenPrototype
import com.ams.attendance.data.mock.MockDataSource
import com.ams.attendance.data.repositories.MockAttendanceRepository
import com.ams.attendance.data.repositories.MockAuthRepository
import com.ams.attendance.data.repositories.MockEnterpriseRepository
import com.ams.attendance.data.repositories.MockSessionRepository
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.CreateSessionRequest
import com.ams.attendance.domain.models.RiskLevel
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.domain.models.VerificationStatus
import com.ams.attendance.domain.usecases.CalculateAttendancePercentageUseCase
import com.ams.attendance.domain.usecases.CheckSessionExpirationUseCase
import com.ams.attendance.domain.usecases.ComputeAchievementBadgesUseCase
import com.ams.attendance.domain.usecases.DetectSuspiciousPatternsUseCase
import com.ams.attendance.domain.usecases.EvaluateLocationEligibilityUseCase
import com.ams.attendance.domain.usecases.PredictStudentRiskUseCase
import com.ams.attendance.navigation.RoleNavigation
import com.ams.attendance.navigation.Routes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AMSDomainUnitTest {

    private fun sampleRecord(status: AttendanceStatus, id: String = "r1") = AttendanceRecord(
        id = id,
        sessionId = "s1",
        courseId = "c1",
        courseCode = "CSC 301",
        courseTitle = "Algorithms",
        studentId = "stu_01",
        studentNumber = "STU/2026/0142",
        studentName = "Amara Okonkwo",
        lecturerId = "lec_01",
        lecturerName = "Dr. Adeyemi",
        markedAtMillis = 1_700_000_000_000L,
        status = status,
        verificationStatus = VerificationStatus.SIMULATED_VERIFIED
    )

    @Test
    fun attendancePercentage_excludesPending_andWeightsLateAt075() {
        val useCase = CalculateAttendancePercentageUseCase()
        val records = listOf(
            sampleRecord(AttendanceStatus.PRESENT, "1"),
            sampleRecord(AttendanceStatus.PRESENT, "2"),
            sampleRecord(AttendanceStatus.LATE, "3"),
            sampleRecord(AttendanceStatus.ABSENT, "4"),
            sampleRecord(AttendanceStatus.PENDING, "5") // excluded
        )
        // (1 + 1 + 0.75 + 0) / 4 = 2.75 / 4 = 68.75 -> rounded to 68.8
        assertEquals(68.8, useCase(records), 0.01)
    }

    @Test
    fun sessionExpiration_handlesClosedAndPastEndTimes() {
        val useCase = CheckSessionExpirationUseCase()
        val now = 1_000_000L
        val openFuture = AttendanceSession(
            id = "s1", courseId = "c1", courseCode = "CSC 301", courseTitle = "Algo",
            lecturerId = "l1", lecturerName = "Dr A", title = "L1", dateLabel = "Today",
            startTimeMillis = now - 60_000L, endTimeMillis = now + 120_000L,
            durationMinutes = 3, requiresLocation = true, instructions = "",
            sessionToken = "TOK", campusLatitude = 0.0, campusLongitude = 0.0,
            allowedRadiusMeters = 200.0, isClosed = false
        )
        assertFalse(useCase.isExpired(openFuture, now))
        assertEquals(120L, useCase.remainingSeconds(openFuture, now))

        val closed = openFuture.copy(isClosed = true)
        assertTrue(useCase.isExpired(closed, now))
        assertEquals(0L, useCase.remainingSeconds(closed, now))
    }

    @Test
    fun qrPayload_roundTripsAndRejectsMalformedJson() {
        val payload = QrSessionPayload(
            version = AppConstants.QR_SCHEMA_VERSION,
            sessionId = "ses_abc",
            courseCode = "CSC 301",
            token = "AMS-TOK-TEST",
            issuedAtMillis = 1_700_000_000_000L,
            expiresAtMillis = 1_700_003_600_000L,
            requiresLocation = true
        )
        val encoded = QrPayloadCodec.encode(payload)
        val decoded = QrPayloadCodec.decode(encoded).getOrThrow()
        assertEquals(payload, decoded)
        assertTrue(QrPayloadCodec.decode("not-json").isFailure)
        assertTrue(QrPayloadCodec.decode("""{"v":99,"sid":"x"}""").isFailure)
    }

    @Test
    fun locationEligibility_detectsWithinAndOutsideCampusRadius() {
        val useCase = EvaluateLocationEligibilityUseCase()
        val session = AttendanceSession(
            id = "s1", courseId = "c1", courseCode = "CSC 301", courseTitle = "Algo",
            lecturerId = "l1", lecturerName = "Dr A", title = "L1", dateLabel = "Today",
            startTimeMillis = 0L, endTimeMillis = 10_000L, durationMinutes = 30,
            requiresLocation = true, instructions = "", sessionToken = "T",
            campusLatitude = AppConstants.DEFAULT_CAMPUS_LAT,
            campusLongitude = AppConstants.DEFAULT_CAMPUS_LNG,
            allowedRadiusMeters = 250.0, isClosed = false
        )
        val inside = useCase(session, AppConstants.DEFAULT_CAMPUS_LAT + 0.0002, AppConstants.DEFAULT_CAMPUS_LNG)
        assertTrue(inside.isWithinRange)

        val outside = useCase(session, AppConstants.DEFAULT_CAMPUS_LAT + 0.01, AppConstants.DEFAULT_CAMPUS_LNG)
        assertFalse(outside.isWithinRange)
    }

    @Test
    fun roleNavigation_routesEachRoleToDedicatedDashboard() {
        assertEquals(Routes.STUDENT_DASHBOARD, RoleNavigation.startRouteFor(UserRole.STUDENT))
        assertEquals(Routes.LECTURER_DASHBOARD, RoleNavigation.startRouteFor(UserRole.LECTURER))
        assertEquals(Routes.ADMIN_DASHBOARD, RoleNavigation.startRouteFor(UserRole.ADMIN))
    }

    @Test
    fun mockAuth_logsInAllThreeRolesAndRejectsWrongPassword() = runTest {
        val auth = MockAuthRepository(MockDataSource())
        assertEquals(UserRole.STUDENT, auth.login("student@ams.test", "Student123").getOrThrow().role)
        assertEquals(UserRole.LECTURER, auth.login("lecturer@ams.test", "Lecturer123").getOrThrow().role)
        assertEquals(UserRole.ADMIN, auth.login("admin@ams.test", "Admin123").getOrThrow().role)
        assertTrue(auth.login("student@ams.test", "WrongPass").isFailure)
    }

    @Test
    fun lecturerCreatesSession_andStudentCannotSubmitDuplicate() = runTest {
        val ds = MockDataSource()
        val auth = MockAuthRepository(ds)
        val sessionRepo = MockSessionRepository(ds)
        val attendanceRepo = MockAttendanceRepository(ds)

        val lecturer = auth.login("lecturer@ams.test", "Lecturer123").getOrThrow()
        val created = sessionRepo.createSession(
            CreateSessionRequest(
                courseId = "crs_csc301",
                title = "Unit Test Lecture",
                durationMinutes = 30,
                requiresLocation = false,
                instructions = "Test"
            ),
            lecturer = lecturer
        ).getOrThrow()

        val student = auth.login("student@ams.test", "Student123").getOrThrow()
        val firstSubmit = attendanceRepo.submitAttendance(created.id, student, null, null, created.sessionToken)
        assertTrue(firstSubmit.isSuccess)

        val duplicate = attendanceRepo.submitAttendance(created.id, student, null, null, created.sessionToken)
        assertTrue(duplicate.isFailure)
    }

    @Test
    fun customGeofenceRadiusAndAnchor_arePersistedOnSession() = runTest {
        val ds = MockDataSource()
        val auth = MockAuthRepository(ds)
        val sessionRepo = MockSessionRepository(ds)

        val lecturer = auth.login("lecturer@ams.test", "Lecturer123").getOrThrow()
        val created = sessionRepo.createSession(
            CreateSessionRequest(
                courseId = "crs_csc301",
                title = "Lab Hall Check",
                durationMinutes = 40,
                requiresLocation = true,
                instructions = "Stay inside lab",
                campusLatitude = 6.5300,
                campusLongitude = 3.3850,
                allowedRadiusMeters = 100.0
            ),
            lecturer = lecturer
        ).getOrThrow()

        assertEquals(6.5300, created.campusLatitude, 0.00001)
        assertEquals(3.3850, created.campusLongitude, 0.00001)
        assertEquals(100.0, created.allowedRadiusMeters, 0.01)
    }

    @Test
    fun qrPayload_decodesLegacyV1WithoutRotationOrSignature() {
        val legacyJson = """{"v":1,"sid":"ses_legacy","code":"CSC 301","tok":"TOK-1","iat":1000,"exp":5000,"loc":true}"""
        val decoded = QrPayloadCodec.decode(legacyJson).getOrThrow()
        assertEquals("ses_legacy", decoded.sessionId)
        assertNull(decoded.rotationWindow)
        assertNull(decoded.signature)
    }

    @Test
    fun signedQrTokenPrototype_verifiesCurrentAndPreviousWindow_rejectsTamper() {
        val win = SignedQrTokenPrototype.computeWindow(1_700_000_030_000L)
        val sig = SignedQrTokenPrototype.signToken("ses_1", "TOK-ABC", win)
        assertTrue(SignedQrTokenPrototype.verifyDemoSignature("ses_1", "TOK-ABC", win, sig))
        assertTrue(SignedQrTokenPrototype.verifyDemoSignature("ses_1", "TOK-ABC", win + 1L, sig, allowPreviousWindow = true))
        assertFalse(SignedQrTokenPrototype.verifyDemoSignature("ses_1", "TOK-TAMPERED", win, sig))
        assertFalse(SignedQrTokenPrototype.verifyDemoSignature("ses_1", "TOK-ABC", win + 3L, sig))
    }

    @Test
    fun predictStudentRisk_flagsLowAttendanceAndSuspiciousRecords() {
        val student = User(
            id = "stu_risk", fullName = "Test Student", email = "t@ams.test",
            role = UserRole.STUDENT, institutionalId = "STU-999", phone = "000",
            departmentId = "d1", departmentName = "CS"
        )
        val records = listOf(
            sampleRecord(AttendanceStatus.ABSENT, "a1").copy(studentId = "stu_risk"),
            sampleRecord(AttendanceStatus.ABSENT, "a2").copy(studentId = "stu_risk"),
            sampleRecord(AttendanceStatus.REJECTED, "a3").copy(
                studentId = "stu_risk",
                isSuspicious = true,
                verificationStatus = VerificationStatus.FLAGGED_LOCATION
            )
        )
        val assessment = PredictStudentRiskUseCase()(listOf(student), records).single()
        assertTrue(assessment.riskScore >= 48)
        assertTrue(assessment.riskLevel == RiskLevel.HIGH || assessment.riskLevel == RiskLevel.CRITICAL)
    }

    @Test
    fun detectSuspiciousPatterns_catchesLocationFlagAndRapidCrossCourse() {
        val records = listOf(
            sampleRecord(AttendanceStatus.PRESENT, "p1").copy(
                courseId = "c1", courseCode = "CSC 301", markedAtMillis = 1_000_000L,
                verificationStatus = VerificationStatus.FLAGGED_LOCATION, distanceMeters = 650.0, isSuspicious = true
            ),
            sampleRecord(AttendanceStatus.PRESENT, "p2").copy(
                courseId = "c2", courseCode = "MTH 301", markedAtMillis = 1_030_000L
            )
        )
        val alerts = DetectSuspiciousPatternsUseCase()(records)
        assertTrue(alerts.any { it.title.contains("Out-of-Range") })
        assertTrue(alerts.any { it.title.contains("Rapid Cross-Course") })
    }

    @Test
    fun computeAchievementBadges_unlocksExpectedMilestones() {
        val records = (1..5).map { sampleRecord(AttendanceStatus.PRESENT, "r$it") }
        val course = Course("c1", "CSC 301", "Algorithms", "", 3, "d1", "CS", "s1", "S1", "l1", "Dr A", "Mon", "LT1", listOf("stu_01"))
        val stats = listOf(CourseAttendanceStat(course, 5, 5, 0, 0, 0, 100.0))
        val badges = ComputeAchievementBadgesUseCase()(92.0, records, stats)
        assertTrue(badges.all { it.unlocked })
    }

    @Test
    fun mockEnterpriseRepository_switchesTenantAndRecordsAuditLog() = runTest {
        val repo = MockEnterpriseRepository()
        val initialTenant = repo.activeTenant.value
        val other = repo.observeTenants().first().first { it.id != initialTenant.id }

        repo.switchTenant(other.id).getOrThrow()
        assertEquals(other.id, repo.activeTenant.value.id)
        assertTrue(repo.observeCampuses().first().all { it.tenantId == other.id })
        assertTrue(repo.observeAuditLogs().first().any { it.action == "TENANT_SWITCHED" })
    }
}
