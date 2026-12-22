package com.ams.attendance.navigation

/**
 * Centralized navigation routes for the entire AMS application.
 */
object Routes {
    // Auth & Entry
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val RESET_PASSWORD = "reset_password"
    const val CHANGE_PASSWORD = "change_password"

    // Student
    const val STUDENT_DASHBOARD = "student_dashboard"
    const val STUDENT_COURSES = "student_courses"
    const val STUDENT_COURSE_DETAIL = "student_course_detail/{courseId}"
    const val STUDENT_SCANNER = "student_scanner"
    const val STUDENT_LOCATION = "student_location"
    const val STUDENT_HISTORY = "student_history"
    const val STUDENT_STATS = "student_stats"
    const val STUDENT_PROFILE = "student_profile"

    // Lecturer
    const val LECTURER_DASHBOARD = "lecturer_dashboard"
    const val LECTURER_COURSES = "lecturer_courses"
    const val LECTURER_COURSE_DETAIL = "lecturer_course_detail/{courseId}"
    const val LECTURER_CREATE_SESSION = "lecturer_create_session"
    const val LECTURER_SESSION_QR = "lecturer_session_qr/{sessionId}"
    const val LECTURER_LIVE_MONITOR = "lecturer_live_monitor/{sessionId}"
    const val LECTURER_REPORTS = "lecturer_reports"

    // Administrator
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ADMIN_STUDENTS = "admin_students"
    const val ADMIN_LECTURERS = "admin_lecturers"
    const val ADMIN_ACADEMICS = "admin_academics" // Departments, Courses, Semesters
    const val ADMIN_ATTENDANCE = "admin_attendance" // Attendance audit & corrections
    const val ADMIN_PERMISSIONS = "admin_permissions"

    // Shared
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"

    // Campus Life & Security
    const val STUDENT_DIGITAL_ID = "student_digital_id"
    const val STUDENT_TIMETABLE = "student_timetable"
    const val STUDENT_BADGES = "student_badges"

    // Intelligence & AI
    const val AI_INSIGHTS = "ai_insights"
    const val AI_ASSISTANT = "ai_assistant"

    // Enterprise & Campus Management
    const val CAMPUS_MANAGEMENT = "campus_management"
    const val ACADEMIC_CALENDAR = "academic_calendar"
    const val AUDIT_LOGS = "audit_logs"
    const val ENTERPRISE_CONSOLE = "enterprise_console"

    fun studentCourseDetail(courseId: String) = "student_course_detail/$courseId"
    fun lecturerCourseDetail(courseId: String) = "lecturer_course_detail/$courseId"
    fun lecturerSessionQr(sessionId: String) = "lecturer_session_qr/$sessionId"
    fun lecturerLiveMonitor(sessionId: String) = "lecturer_live_monitor/$sessionId"
}
