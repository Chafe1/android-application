package com.ams.attendance.core.utils

/**
 * Lightweight runtime localization lookup for English, French, and Spanish UI labels.
 * Driven by the user's persisted language preference in Settings.
 */
data class LocalizedLabels(
    val helloGreeting: String,
    val overview: String,
    val quickActions: String,
    val attendanceRate: String,
    val scanQr: String,
    val location: String,
    val digitalId: String,
    val timetable: String,
    val badges: String,
    val nfcTap: String,
    val aiAssistant: String,
    val aiInsights: String,
    val campuses: String,
    val calendar: String,
    val auditLogs: String,
    val enterprise: String,
    val settings: String,
    val reminders: String,
    val sampleAiNotice: String
)

object LocalizationStrings {
    val supportedLanguages = listOf("English", "French", "Spanish")

    fun forLanguage(language: String): LocalizedLabels = when (language.lowercase()) {
        "french", "français" -> LocalizedLabels(
            helloGreeting = "Bonjour",
            overview = "Aperçu",
            quickActions = "Raccourcis",
            attendanceRate = "Présence",
            scanQr = "Scanner",
            location = "Position",
            digitalId = "Carte",
            timetable = "Horaire",
            badges = "Badges",
            nfcTap = "NFC",
            aiAssistant = "Assistant",
            aiInsights = "Aperçus",
            campuses = "Campus",
            calendar = "Calendrier",
            auditLogs = "Activité",
            enterprise = "Écoles",
            settings = "Réglages",
            reminders = "Rappels",
            sampleAiNotice = "Mode aperçu · L'IA en direct nécessite Firebase."
        )
        "spanish", "español" -> LocalizedLabels(
            helloGreeting = "Hola",
            overview = "Resumen",
            quickActions = "Accesos",
            attendanceRate = "Asistencia",
            scanQr = "Escanear",
            location = "Ubicación",
            digitalId = "Carné",
            timetable = "Horario",
            badges = "Insignias",
            nfcTap = "NFC",
            aiAssistant = "Asistente",
            aiInsights = "Resúmenes",
            campuses = "Campus",
            calendar = "Calendario",
            auditLogs = "Actividad",
            enterprise = "Escuelas",
            settings = "Ajustes",
            reminders = "Recordatorios",
            sampleAiNotice = "Modo vista previa · La IA en vivo requiere Firebase."
        )
        else -> LocalizedLabels(
            helloGreeting = "Hi",
            overview = "Overview",
            quickActions = "Shortcuts",
            attendanceRate = "Attendance",
            scanQr = "Scan QR",
            location = "Location",
            digitalId = "Student ID",
            timetable = "Timetable",
            badges = "Badges",
            nfcTap = "NFC",
            aiAssistant = "Assistant",
            aiInsights = "Insights",
            campuses = "Campuses",
            calendar = "Calendar",
            auditLogs = "Activity",
            enterprise = "Schools",
            settings = "Settings",
            reminders = "Reminders",
            sampleAiNotice = "Sample mode · Live AI requires Firebase."
        )
    }
}
