package com.ams.attendance.core.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * minSdk-24 safe date and time formatting utilities.
 */
object DateTimeUtils {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
    private val dateTimeFormat = SimpleDateFormat("MMM d, HH:mm", Locale.US)
    private val shortDayFormat = SimpleDateFormat("EEE", Locale.US)

    fun formatDate(millis: Long): String = displayDateFormat.format(Date(millis))
    fun formatIsoDate(millis: Long): String = dateFormat.format(Date(millis))
    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))
    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))
    fun formatShortDay(millis: Long): String = shortDayFormat.format(Date(millis))

    fun formatCountdown(remainingSeconds: Long): String {
        val safe = remainingSeconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatCoordinates(lat: Double?, lng: Double?): String {
        if (lat == null || lng == null) return "Not captured"
        return String.format(Locale.US, "%.5f, %.5f", lat, lng)
    }
}
