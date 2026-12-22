package com.ams.attendance.domain.models

enum class UserRole(val label: String) {
    STUDENT("Student"),
    LECTURER("Lecturer"),
    ADMIN("Administrator"),
    HR_MANAGER("HR Manager")
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    LATE("Late"),
    ABSENT("Absent"),
    PENDING("Pending"),
    REJECTED("Rejected")
}

enum class VerificationStatus(val label: String) {
    SIMULATED_VERIFIED("Simulated Verified"),
    AWAITING_SERVER("Awaiting Server Check"),
    FLAGGED_LOCATION("Location Flagged"),
    MANUAL_CORRECTION("Authorized Correction"),
    REJECTED_DUPLICATE("Duplicate Blocked"),
    REJECTED_EXPIRED("Expired Session")
}

enum class NotificationType(val label: String) {
    SESSION_CREATED("New Session"),
    ATTENDANCE_RECORDED("Recorded"),
    ATTENDANCE_REJECTED("Rejected"),
    COURSE_UPDATE("Course Update"),
    ATTENDANCE_WARNING("Low Attendance"),
    SESSION_CLOSED("Session Closed")
}

data class User(
    val id: String,
    val fullName: String,
    val email: String,
    val role: UserRole,
    val institutionalId: String,
    val phone: String,
    val departmentId: String,
    val departmentName: String,
    val program: String? = null,
    val semesterName: String? = null,
    val isActive: Boolean = true,
    val avatarUrl: String? = null
)

data class Department(
    val id: String,
    val code: String,
    val name: String,
    val headOfDepartment: String,
    val studentCount: Int,
    val lecturerCount: Int,
    val courseCount: Int,
    val averageAttendance: Double
)

data class Semester(
    val id: String,
    val academicYear: String,
    val name: String,
    val startDate: String,
    val endDate: String,
    val isActive: Boolean
)

data class Course(
    val id: String,
    val code: String,
    val title: String,
    val description: String,
    val creditHours: Int,
    val departmentId: String,
    val departmentName: String,
    val semesterId: String,
    val semesterName: String,
    val lecturerId: String,
    val lecturerName: String,
    val schedule: String,
    val room: String,
    val enrolledStudentIds: List<String>
)

data class AttendanceSession(
    val id: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val lecturerId: String,
    val lecturerName: String,
    val title: String,
    val dateLabel: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMinutes: Int,
    val requiresLocation: Boolean,
    val instructions: String,
    val sessionToken: String,
    val campusLatitude: Double,
    val campusLongitude: Double,
    val allowedRadiusMeters: Double,
    val isClosed: Boolean
)

data class CreateSessionRequest(
    val courseId: String,
    val title: String,
    val durationMinutes: Int,
    val requiresLocation: Boolean,
    val instructions: String,
    val campusLatitude: Double? = null,
    val campusLongitude: Double? = null,
    val allowedRadiusMeters: Double = 250.0
)

data class AttendanceRecord(
    val id: String,
    val sessionId: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val studentId: String,
    val studentNumber: String,
    val studentName: String,
    val lecturerId: String,
    val lecturerName: String,
    val markedAtMillis: Long,
    val status: AttendanceStatus,
    val verificationStatus: VerificationStatus,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Double? = null,
    val isSuspicious: Boolean = false,
    val note: String? = null
)

data class CorrectionRequest(
    val id: String,
    val recordId: String,
    val studentName: String,
    val courseCode: String,
    val requestedBy: String,
    val previousStatus: AttendanceStatus,
    val proposedStatus: AttendanceStatus,
    val reason: String,
    val requestedAtMillis: Long,
    val resolution: String // "Pending", "Approved", "Declined"
)

data class NotificationItem(
    val id: String,
    val userId: String? = null, // null = broadcast to role
    val targetRole: UserRole? = null,
    val type: NotificationType,
    val title: String,
    val message: String,
    val timestampMillis: Long,
    val isRead: Boolean
)

data class RolePermission(
    val role: UserRole,
    val description: String,
    val permissions: List<String>
)

data class CourseAttendanceStat(
    val course: Course,
    val totalSessions: Int,
    val attendedCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val pendingCount: Int,
    val attendancePercentage: Double
)

data class TrendPoint(
    val label: String,
    val percentage: Double
)

data class AdminDashboardSummary(
    val totalStudents: Int,
    val totalLecturers: Int,
    val totalDepartments: Int,
    val totalCourses: Int,
    val activeSessions: Int,
    val averageAttendancePercentage: Double,
    val departmentComparisons: List<Department>,
    val monthlyTrends: List<TrendPoint>,
    val courseStats: List<CourseAttendanceStat>,
    val suspiciousCount: Int
)

data class AttendanceReportSummary(
    val title: String,
    val periodLabel: String,
    val totalRecords: Int,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val pendingCount: Int,
    val rejectedCount: Int,
    val overallPercentage: Double,
    val flaggedStudents: List<StudentRiskItem>,
    val records: List<AttendanceRecord>
)

data class StudentRiskItem(
    val studentId: String,
    val studentNumber: String,
    val studentName: String,
    val departmentName: String,
    val percentage: Double,
    val missedClasses: Int
)
