package com.ams.attendance.core.constants

/**
 * Centralized API configuration for the future FastAPI backend integration.
 * No live network requests are made while running in MockAppContainer mode.
 */
object ApiConfig {
    const val BASE_URL = "https://api.example.com/"
    const val CONNECT_TIMEOUT_SECONDS = 20L
    const val READ_TIMEOUT_SECONDS = 20L
    const val USE_MOCK_DATA = true
}

object AppConstants {
    const val APP_NAME = "AMS Attendance"
    const val APP_VERSION = "1.0.0-pilot"
    const val TAGLINE = "Secure Attendance. Accurate Records. Smarter Management."

    // Attendance thresholds
    const val ATTENDANCE_GOOD_THRESHOLD = 80.0
    const val ATTENDANCE_WARNING_THRESHOLD = 70.0

    // Default campus coordinates used ONLY for simulated proximity checks in demo mode
    const val DEFAULT_CAMPUS_LAT = 6.5244
    const val DEFAULT_CAMPUS_LNG = 3.3792
    const val DEFAULT_GEOFENCE_RADIUS_METERS = 250.0

    // QR payload schema version
    const val QR_SCHEMA_VERSION = 1

    // Supported languages in settings UI
    val SUPPORTED_LANGUAGES = listOf("English", "French", "Spanish")
}
