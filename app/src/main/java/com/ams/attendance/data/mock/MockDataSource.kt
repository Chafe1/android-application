package com.ams.attendance.data.mock

import com.ams.attendance.core.constants.AppConstants
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.CorrectionRequest
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.Department
import com.ams.attendance.domain.models.NotificationItem
import com.ams.attendance.domain.models.NotificationType
import com.ams.attendance.domain.models.RolePermission
import com.ams.attendance.domain.models.Semester
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.domain.models.VerificationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import java.security.MessageDigest

/**
 * In-memory reactive mock database shared across all mock repositories during the pilot phase.
 * Mutations performed by one role immediately reflect across Student, Lecturer, and Admin flows.
 *
 * NOTE: Completely separate from the future FastAPI + PostgreSQL backend.
 */
class MockDataSource {

    private val now = System.currentTimeMillis()
    private val minuteMs = 60_000L
    private val hourMs = 3_600_000L
    private val dayMs = 86_400_000L

    // Development-only demo credential hashes (SHA-256). Production auth must run on FastAPI.
    private val demoCredentialHashes: Map<String, String> = mapOf(
        "student@ams.test" to sha256("Student123"),
        "lecturer@ams.test" to sha256("Lecturer123"),
        "admin@ams.test" to sha256("Admin123")
    )

    val correctionRequests = MutableStateFlow<List<CorrectionRequest>>(emptyList())

    val departments = MutableStateFlow(
        listOf(
            Department(
                id = "dept_cs",
                code = "CSC",
                name = "Computer Science",
                headOfDepartment = "Prof. Helena Mensah",
                studentCount = 420,
                lecturerCount = 18,
                courseCount = 14,
                averageAttendance = 88.4
            ),
            Department(
                id = "dept_se",
                code = "SEN",
                name = "Software Engineering",
                headOfDepartment = "Dr. David Okafor",
                studentCount = 310,
                lecturerCount = 12,
                courseCount = 10,
                averageAttendance = 84.9
            ),
            Department(
                id = "dept_ds",
                code = "DSC",
                name = "Data Science & AI",
                headOfDepartment = "Dr. Nadia Benali",
                studentCount = 195,
                lecturerCount = 9,
                courseCount = 8,
                averageAttendance = 91.2
            ),
            Department(
                id = "dept_cyb",
                code = "CYB",
                name = "Cybersecurity",
                headOfDepartment = "Dr. Tomas Novak",
                studentCount = 165,
                lecturerCount = 8,
                courseCount = 7,
                averageAttendance = 76.8
            )
        )
    )

    val semesters = MutableStateFlow(
        listOf(
            Semester(
                id = "sem_2026_1",
                academicYear = "2026/2027",
                name = "First Semester (Fall)",
                startDate = "2026-09-07",
                endDate = "2027-01-15",
                isActive = true
            ),
            Semester(
                id = "sem_2025_2",
                academicYear = "2025/2026",
                name = "Second Semester (Spring)",
                startDate = "2026-02-09",
                endDate = "2026-06-20",
                isActive = false
            )
        )
    )

    val users = MutableStateFlow(
        listOf(
            // Primary demo Student
            User(
                id = "stu_01",
                fullName = "Amara Okonkwo",
                email = "student@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0142",
                phone = "+234 802 555 0142",
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                program = "B.Sc. Computer Science",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_02",
                fullName = "Daniel Boateng",
                email = "d.boateng@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0158",
                phone = "+234 803 555 0158",
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                program = "B.Sc. Computer Science",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_03",
                fullName = "Sofia Martinez",
                email = "s.martinez@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0194",
                phone = "+234 804 555 0194",
                departmentId = "dept_se",
                departmentName = "Software Engineering",
                program = "B.Eng. Software Engineering",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_04",
                fullName = "Liam Patel",
                email = "l.patel@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0203",
                phone = "+234 805 555 0203",
                departmentId = "dept_ds",
                departmentName = "Data Science & AI",
                program = "B.Sc. Data Science",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_05",
                fullName = "Chidinma Eze",
                email = "c.eze@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0217",
                phone = "+234 806 555 0217",
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                program = "B.Sc. Computer Science",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_06",
                fullName = "Noah Kim",
                email = "n.kim@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0240",
                phone = "+234 807 555 0240",
                departmentId = "dept_cyb",
                departmentName = "Cybersecurity",
                program = "B.Sc. Cybersecurity",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_07",
                fullName = "Fatima Hassan",
                email = "f.hassan@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0261",
                phone = "+234 808 555 0261",
                departmentId = "dept_ds",
                departmentName = "Data Science & AI",
                program = "B.Sc. Data Science",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "stu_08",
                fullName = "Ethan Brooks",
                email = "e.brooks@ams.test",
                role = UserRole.STUDENT,
                institutionalId = "STU/2026/0288",
                phone = "+234 809 555 0288",
                departmentId = "dept_se",
                departmentName = "Software Engineering",
                program = "B.Eng. Software Engineering",
                semesterName = "First Semester 2026/2027",
                isActive = false
            ),

            // Primary demo Lecturer
            User(
                id = "lec_01",
                fullName = "Dr. Samuel Adeyemi",
                email = "lecturer@ams.test",
                role = UserRole.LECTURER,
                institutionalId = "LEC/CSC/041",
                phone = "+234 802 555 0901",
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "lec_02",
                fullName = "Dr. Grace Kalu",
                email = "g.kalu@ams.test",
                role = UserRole.LECTURER,
                institutionalId = "LEC/SEN/022",
                phone = "+234 802 555 0902",
                departmentId = "dept_se",
                departmentName = "Software Engineering",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "lec_03",
                fullName = "Prof. Omar Farouk",
                email = "o.farouk@ams.test",
                role = UserRole.LECTURER,
                institutionalId = "LEC/DSC/015",
                phone = "+234 802 555 0903",
                departmentId = "dept_ds",
                departmentName = "Data Science & AI",
                semesterName = "First Semester 2026/2027"
            ),
            User(
                id = "lec_04",
                fullName = "Dr. Claire Dubois",
                email = "c.dubois@ams.test",
                role = UserRole.LECTURER,
                institutionalId = "LEC/CYB/009",
                phone = "+234 802 555 0904",
                departmentId = "dept_cyb",
                departmentName = "Cybersecurity",
                semesterName = "First Semester 2026/2027"
            ),

            // Primary demo Administrator
            User(
                id = "adm_01",
                fullName = "Dr. Victoria Sterling",
                email = "admin@ams.test",
                role = UserRole.ADMIN,
                institutionalId = "ADM/REG/001",
                phone = "+234 802 555 0001",
                departmentId = "dept_cs",
                departmentName = "Academic Registry"
            )
        )
    )

    val courses = MutableStateFlow(
        listOf(
            Course(
                id = "crs_csc301",
                code = "CSC 301",
                title = "Data Structures & Algorithms",
                description = "Asymptotic complexity, balanced trees, graph algorithms, and dynamic programming techniques.",
                creditHours = 3,
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                semesterId = "sem_2026_1",
                semesterName = "First Semester 2026/2027",
                lecturerId = "lec_01",
                lecturerName = "Dr. Samuel Adeyemi",
                schedule = "Mon & Wed • 09:00 – 10:30",
                room = "Engineering Hall A204",
                enrolledStudentIds = listOf("stu_01", "stu_02", "stu_03", "stu_04", "stu_05", "stu_06")
            ),
            Course(
                id = "crs_csc305",
                code = "CSC 305",
                title = "Mobile Application Development",
                description = "Modern Kotlin, Jetpack Compose, reactive architecture, sensors, and REST API integration.",
                creditHours = 3,
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                semesterId = "sem_2026_1",
                semesterName = "First Semester 2026/2027",
                lecturerId = "lec_01",
                lecturerName = "Dr. Samuel Adeyemi",
                schedule = "Tue & Thu • 11:00 – 12:30",
                room = "Computing Lab 3",
                enrolledStudentIds = listOf("stu_01", "stu_02", "stu_04", "stu_05", "stu_07")
            ),
            Course(
                id = "crs_sen302",
                code = "SEN 302",
                title = "Software Architecture & Design",
                description = "Clean architecture, modularization, microservices, design patterns, and quality attributes.",
                creditHours = 3,
                departmentId = "dept_se",
                departmentName = "Software Engineering",
                semesterId = "sem_2026_1",
                semesterName = "First Semester 2026/2027",
                lecturerId = "lec_02",
                lecturerName = "Dr. Grace Kalu",
                schedule = "Tue & Fri • 08:30 – 10:00",
                room = "Block B Seminar 101",
                enrolledStudentIds = listOf("stu_01", "stu_03", "stu_05", "stu_08")
            ),
            Course(
                id = "crs_dsc204",
                code = "DSC 204",
                title = "Machine Learning Foundations",
                description = "Supervised and unsupervised learning, model evaluation, bias-variance, and ethical AI.",
                creditHours = 4,
                departmentId = "dept_ds",
                departmentName = "Data Science & AI",
                semesterId = "sem_2026_1",
                semesterName = "First Semester 2026/2027",
                lecturerId = "lec_03",
                lecturerName = "Prof. Omar Farouk",
                schedule = "Mon & Thu • 13:30 – 15:00",
                room = "Science Pavilion C12",
                enrolledStudentIds = listOf("stu_01", "stu_04", "stu_07")
            ),
            Course(
                id = "crs_cyb208",
                code = "CYB 208",
                title = "Network & Information Security",
                description = "Cryptography, authentication protocols, access control, threat modeling, and auditing.",
                creditHours = 3,
                departmentId = "dept_cyb",
                departmentName = "Cybersecurity",
                semesterId = "sem_2026_1",
                semesterName = "First Semester 2026/2027",
                lecturerId = "lec_04",
                lecturerName = "Dr. Claire Dubois",
                schedule = "Wed & Fri • 14:00 – 15:30",
                room = "Security Center S04",
                enrolledStudentIds = listOf("stu_01", "stu_02", "stu_06")
            ),
            Course(
                id = "crs_csc410",
                code = "CSC 410",
                title = "Database Management Systems",
                description = "Relational modeling, PostgreSQL indexing, transactions, concurrency, and query optimization.",
                creditHours = 3,
                departmentId = "dept_cs",
                departmentName = "Computer Science",
                semesterId = "sem_2026_1",
                semesterName = "First Semester 2026/2027",
                lecturerId = "lec_01",
                lecturerName = "Dr. Samuel Adeyemi",
                schedule = "Fri • 10:00 – 13:00",
                room = "Engineering Hall A108",
                enrolledStudentIds = listOf("stu_02", "stu_03", "stu_05", "stu_06", "stu_07")
            )
        )
    )

    val sessions = MutableStateFlow(
        listOf(
            // Active open session for immediate demo scanning!
            AttendanceSession(
                id = "ses_live_301",
                courseId = "crs_csc301",
                courseCode = "CSC 301",
                courseTitle = "Data Structures & Algorithms",
                lecturerId = "lec_01",
                lecturerName = "Dr. Samuel Adeyemi",
                title = "Lecture 11: Shortest Path Algorithms",
                dateLabel = "Today",
                startTimeMillis = now - 10 * minuteMs,
                endTimeMillis = now + 45 * minuteMs,
                durationMinutes = 55,
                requiresLocation = true,
                instructions = "Scan the projected QR code before the timer expires. Remain within the hall perimeter if prompted for location.",
                sessionToken = "AMS-TOK-301-LIVE",
                campusLatitude = AppConstants.DEFAULT_CAMPUS_LAT,
                campusLongitude = AppConstants.DEFAULT_CAMPUS_LNG,
                allowedRadiusMeters = AppConstants.DEFAULT_GEOFENCE_RADIUS_METERS,
                isClosed = false
            ),
            AttendanceSession(
                id = "ses_live_305",
                courseId = "crs_csc305",
                courseCode = "CSC 305",
                courseTitle = "Mobile Application Development",
                lecturerId = "lec_01",
                lecturerName = "Dr. Samuel Adeyemi",
                title = "Lab 6: Jetpack Compose State & Navigation",
                dateLabel = "Today",
                startTimeMillis = now - 5 * minuteMs,
                endTimeMillis = now + 50 * minuteMs,
                durationMinutes = 55,
                requiresLocation = false,
                instructions = "Online-eligible lab attendance check-in. Location not required for this hybrid session.",
                sessionToken = "AMS-TOK-305-LAB6",
                campusLatitude = AppConstants.DEFAULT_CAMPUS_LAT,
                campusLongitude = AppConstants.DEFAULT_CAMPUS_LNG,
                allowedRadiusMeters = AppConstants.DEFAULT_GEOFENCE_RADIUS_METERS,
                isClosed = false
            ),
            AttendanceSession(
                id = "ses_exp_208",
                courseId = "crs_cyb208",
                courseCode = "CYB 208",
                courseTitle = "Network & Information Security",
                lecturerId = "lec_04",
                lecturerName = "Dr. Claire Dubois",
                title = "Lecture 9: OAuth2 & JWT Signatures",
                dateLabel = "Yesterday",
                startTimeMillis = now - dayMs - 2 * hourMs,
                endTimeMillis = now - dayMs - hourMs,
                durationMinutes = 60,
                requiresLocation = true,
                instructions = "Standard in-person attendance session.",
                sessionToken = "AMS-TOK-208-EXP",
                campusLatitude = AppConstants.DEFAULT_CAMPUS_LAT,
                campusLongitude = AppConstants.DEFAULT_CAMPUS_LNG,
                allowedRadiusMeters = AppConstants.DEFAULT_GEOFENCE_RADIUS_METERS,
                isClosed = true
            ),
            AttendanceSession(
                id = "ses_past_302",
                courseId = "crs_sen302",
                courseCode = "SEN 302",
                courseTitle = "Software Architecture & Design",
                lecturerId = "lec_02",
                lecturerName = "Dr. Grace Kalu",
                title = "Lecture 8: Clean Architecture Layers",
                dateLabel = "3 days ago",
                startTimeMillis = now - 3 * dayMs,
                endTimeMillis = now - 3 * dayMs + 60 * minuteMs,
                durationMinutes = 60,
                requiresLocation = true,
                instructions = "Attendance verified at Block B Seminar 101.",
                sessionToken = "AMS-TOK-302-L8",
                campusLatitude = AppConstants.DEFAULT_CAMPUS_LAT,
                campusLongitude = AppConstants.DEFAULT_CAMPUS_LNG,
                allowedRadiusMeters = AppConstants.DEFAULT_GEOFENCE_RADIUS_METERS,
                isClosed = true
            )
        )
    )

    val attendanceRecords = MutableStateFlow(
        listOf(
            // Student stu_01 (Amara Okonkwo) history across 5 courses
            AttendanceRecord(
                id = "rec_01", sessionId = "ses_past_301a", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 2 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5245, longitude = 3.3793, distanceMeters = 18.0
            ),
            AttendanceRecord(
                id = "rec_02", sessionId = "ses_past_301b", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 5 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5243, longitude = 3.3791, distanceMeters = 24.0
            ),
            AttendanceRecord(
                id = "rec_03", sessionId = "ses_past_301c", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 9 * dayMs, status = AttendanceStatus.LATE,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5246, longitude = 3.3794, distanceMeters = 32.0,
                note = "Checked in 12 minutes after lecture start"
            ),
            AttendanceRecord(
                id = "rec_04", sessionId = "ses_past_305a", courseId = "crs_csc305",
                courseCode = "CSC 305", courseTitle = "Mobile Application Development",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 1 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_05", sessionId = "ses_past_305b", courseId = "crs_csc305",
                courseCode = "CSC 305", courseTitle = "Mobile Application Development",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 4 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_06", sessionId = "ses_past_302", courseId = "crs_sen302",
                courseCode = "SEN 302", courseTitle = "Software Architecture & Design",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_02", lecturerName = "Dr. Grace Kalu",
                markedAtMillis = now - 3 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5242, longitude = 3.3790, distanceMeters = 30.0
            ),
            AttendanceRecord(
                id = "rec_07", sessionId = "ses_past_302b", courseId = "crs_sen302",
                courseCode = "SEN 302", courseTitle = "Software Architecture & Design",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_02", lecturerName = "Dr. Grace Kalu",
                markedAtMillis = now - 7 * dayMs, status = AttendanceStatus.ABSENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                note = "No QR check-in recorded"
            ),
            AttendanceRecord(
                id = "rec_08", sessionId = "ses_past_204a", courseId = "crs_dsc204",
                courseCode = "DSC 204", courseTitle = "Machine Learning Foundations",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_03", lecturerName = "Prof. Omar Farouk",
                markedAtMillis = now - 2 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_09", sessionId = "ses_past_204b", courseId = "crs_dsc204",
                courseCode = "DSC 204", courseTitle = "Machine Learning Foundations",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_03", lecturerName = "Prof. Omar Farouk",
                markedAtMillis = now - 6 * dayMs, status = AttendanceStatus.PENDING,
                verificationStatus = VerificationStatus.AWAITING_SERVER,
                note = "Submitted while offline — awaiting backend verification"
            ),
            AttendanceRecord(
                id = "rec_10", sessionId = "ses_exp_208", courseId = "crs_cyb208",
                courseCode = "CYB 208", courseTitle = "Network & Information Security",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_04", lecturerName = "Dr. Claire Dubois",
                markedAtMillis = now - dayMs - 90 * minuteMs, status = AttendanceStatus.REJECTED,
                verificationStatus = VerificationStatus.FLAGGED_LOCATION,
                latitude = 6.5305, longitude = 3.3850, distanceMeters = 930.0,
                isSuspicious = true,
                note = "Outside expected lecture hall radius during check-in"
            ),
            AttendanceRecord(
                id = "rec_11", sessionId = "ses_past_208b", courseId = "crs_cyb208",
                courseCode = "CYB 208", courseTitle = "Network & Information Security",
                studentId = "stu_01", studentNumber = "STU/2026/0142", studentName = "Amara Okonkwo",
                lecturerId = "lec_04", lecturerName = "Dr. Claire Dubois",
                markedAtMillis = now - 8 * dayMs, status = AttendanceStatus.ABSENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),

            // Live session records for Lecturer view (ses_live_301)
            AttendanceRecord(
                id = "rec_live_1", sessionId = "ses_live_301", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_02", studentNumber = "STU/2026/0158", studentName = "Daniel Boateng",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 7 * minuteMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5245, longitude = 3.3792, distanceMeters = 12.0
            ),
            AttendanceRecord(
                id = "rec_live_2", sessionId = "ses_live_301", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_03", studentNumber = "STU/2026/0194", studentName = "Sofia Martinez",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 4 * minuteMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5243, longitude = 3.3794, distanceMeters = 28.0
            ),
            AttendanceRecord(
                id = "rec_live_3", sessionId = "ses_live_301", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_04", studentNumber = "STU/2026/0203", studentName = "Liam Patel",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 3 * minuteMs, status = AttendanceStatus.PENDING,
                verificationStatus = VerificationStatus.FLAGGED_LOCATION,
                latitude = 6.5290, longitude = 3.3821, distanceMeters = 610.0,
                isSuspicious = true,
                note = "Flagged for manual lecturer review (distance > 250 m)"
            ),
            AttendanceRecord(
                id = "rec_live_4", sessionId = "ses_live_301", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_05", studentNumber = "STU/2026/0217", studentName = "Chidinma Eze",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 2 * minuteMs, status = AttendanceStatus.LATE,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED,
                latitude = 6.5244, longitude = 3.3790, distanceMeters = 22.0
            ),

            // Additional student records for institutional reports
            AttendanceRecord(
                id = "rec_oth_1", sessionId = "ses_past_301a", courseId = "crs_csc301",
                courseCode = "CSC 301", courseTitle = "Data Structures & Algorithms",
                studentId = "stu_06", studentNumber = "STU/2026/0240", studentName = "Noah Kim",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 2 * dayMs, status = AttendanceStatus.ABSENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_oth_2", sessionId = "ses_past_305a", courseId = "crs_csc305",
                courseCode = "CSC 305", courseTitle = "Mobile Application Development",
                studentId = "stu_07", studentNumber = "STU/2026/0261", studentName = "Fatima Hassan",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 1 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_oth_3", sessionId = "ses_past_302", courseId = "crs_sen302",
                courseCode = "SEN 302", courseTitle = "Software Architecture & Design",
                studentId = "stu_03", studentNumber = "STU/2026/0194", studentName = "Sofia Martinez",
                lecturerId = "lec_02", lecturerName = "Dr. Grace Kalu",
                markedAtMillis = now - 3 * dayMs, status = AttendanceStatus.PRESENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_oth_4", sessionId = "ses_exp_208", courseId = "crs_cyb208",
                courseCode = "CYB 208", courseTitle = "Network & Information Security",
                studentId = "stu_06", studentNumber = "STU/2026/0240", studentName = "Noah Kim",
                lecturerId = "lec_04", lecturerName = "Dr. Claire Dubois",
                markedAtMillis = now - dayMs - 90 * minuteMs, status = AttendanceStatus.ABSENT,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            ),
            AttendanceRecord(
                id = "rec_oth_5", sessionId = "ses_past_305a", courseId = "crs_csc305",
                courseCode = "CSC 305", courseTitle = "Mobile Application Development",
                studentId = "stu_02", studentNumber = "STU/2026/0158", studentName = "Daniel Boateng",
                lecturerId = "lec_01", lecturerName = "Dr. Samuel Adeyemi",
                markedAtMillis = now - 1 * dayMs, status = AttendanceStatus.LATE,
                verificationStatus = VerificationStatus.SIMULATED_VERIFIED
            )
        )
    )

    val corrections = MutableStateFlow(
        listOf(
            CorrectionRequest(
                id = "cor_01",
                recordId = "rec_10",
                studentName = "Amara Okonkwo",
                courseCode = "CYB 208",
                requestedBy = "Dr. Claire Dubois",
                previousStatus = AttendanceStatus.REJECTED,
                proposedStatus = AttendanceStatus.PRESENT,
                reason = "GPS drift confirmed; student participated in lab demo.",
                requestedAtMillis = now - 12 * hourMs,
                resolution = "Pending"
            ),
            CorrectionRequest(
                id = "cor_02",
                recordId = "rec_live_3",
                studentName = "Liam Patel",
                courseCode = "CSC 301",
                requestedBy = "Dr. Samuel Adeyemi",
                previousStatus = AttendanceStatus.PENDING,
                proposedStatus = AttendanceStatus.LATE,
                reason = "Student checked in from adjacent annex entrance.",
                requestedAtMillis = now - 2 * minuteMs,
                resolution = "Pending"
            )
        )
    )

    val notifications = MutableStateFlow(
        listOf(
            NotificationItem(
                id = "not_01",
                targetRole = UserRole.STUDENT,
                type = NotificationType.SESSION_CREATED,
                title = "Live Session: CSC 301",
                message = "Dr. Samuel Adeyemi opened 'Shortest Path Algorithms'. Scan QR code within 45 min.",
                timestampMillis = now - 10 * minuteMs,
                isRead = false
            ),
            NotificationItem(
                id = "not_02",
                targetRole = UserRole.STUDENT,
                type = NotificationType.ATTENDANCE_WARNING,
                title = "Attendance Alert: CYB 208",
                message = "Your current attendance in Network & Information Security is below the 70% threshold.",
                timestampMillis = now - 5 * hourMs,
                isRead = false
            ),
            NotificationItem(
                id = "not_03",
                targetRole = UserRole.STUDENT,
                type = NotificationType.ATTENDANCE_REJECTED,
                title = "Submission Flagged: CYB 208",
                message = "A recent check-in was flagged for location review. Contact your lecturer if you attended.",
                timestampMillis = now - dayMs,
                isRead = true
            ),
            NotificationItem(
                id = "not_04",
                targetRole = UserRole.LECTURER,
                type = NotificationType.ATTENDANCE_RECORDED,
                title = "4 Check-ins on CSC 301",
                message = "Live session 'Shortest Path Algorithms' has 1 flagged submission awaiting review.",
                timestampMillis = now - 3 * minuteMs,
                isRead = false
            ),
            NotificationItem(
                id = "not_05",
                targetRole = UserRole.LECTURER,
                type = NotificationType.COURSE_UPDATE,
                title = "Mid-Semester Export Ready",
                message = "Weekly CSV and PDF attendance summaries can now be exported from Reports.",
                timestampMillis = now - 6 * hourMs,
                isRead = true
            ),
            NotificationItem(
                id = "not_06",
                targetRole = UserRole.ADMIN,
                type = NotificationType.ATTENDANCE_WARNING,
                title = "2 Suspicious Submissions Flagged",
                message = "Review flagged location records in Attendance Administration.",
                timestampMillis = now - 18 * minuteMs,
                isRead = false
            ),
            NotificationItem(
                id = "not_07",
                targetRole = UserRole.ADMIN,
                type = NotificationType.COURSE_UPDATE,
                title = "2 Pending Correction Requests",
                message = "Lecturers submitted authorized attendance corrections awaiting registry sign-off.",
                timestampMillis = now - 3 * hourMs,
                isRead = false
            )
        )
    )

    val rolePermissions: List<RolePermission> = listOf(
        RolePermission(
            role = UserRole.STUDENT,
            description = "Self-service attendance check-in, course tracking, and personal analytics.",
            permissions = listOf(
                "View enrolled courses & schedules",
                "Scan session QR codes & share foreground location",
                "View personal attendance history & statistics",
                "Edit contact profile & notification preferences"
            )
        ),
        RolePermission(
            role = UserRole.LECTURER,
            description = "Session orchestration, QR issuance, live monitoring, and course reporting.",
            permissions = listOf(
                "View assigned courses & student rosters",
                "Create & close attendance sessions with QR codes",
                "Monitor live submissions & request traceable corrections",
                "Export daily, weekly, and course CSV/PDF reports"
            )
        ),
        RolePermission(
            role = UserRole.ADMIN,
            description = "Institutional oversight, directory management, and audit review.",
            permissions = listOf(
                "Manage students, lecturers, departments & courses",
                "Configure academic semesters & active term",
                "Audit suspicious submissions & approve corrections",
                "View institutional analytics & role permission matrix"
            )
        )
    )

    fun verifyDemoPassword(email: String, password: String): Boolean {
        val expectedHash = demoCredentialHashes[email.lowercase()] ?: return false
        return expectedHash == sha256(password)
    }

    fun updateDemoPassword(email: String, newPassword: String) {
        // Simulated in-memory only; production passwords live strictly on backend
        // Kept immutable here except validating non-empty
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
