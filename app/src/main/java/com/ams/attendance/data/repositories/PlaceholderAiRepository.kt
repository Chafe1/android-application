package com.ams.attendance.data.repositories

import com.ams.attendance.domain.models.AiChatMessage
import com.ams.attendance.domain.models.AiSummaryInsight
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.RiskLevel
import com.ams.attendance.domain.models.StudentRiskAssessment
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.UserRole
import com.ams.attendance.domain.repositories.AiRepository
import java.util.Locale
import java.util.UUID

/**
 * Placeholder implementation of [AiRepository] used while Firebase AI Logic is not enabled.
 * Returns deterministic, clearly labeled sample summaries and assistant replies computed
 * directly from the user's current demo attendance data.
 *
 * No external API calls, API keys, or Firebase SDK calls are made here.
 */
class PlaceholderAiRepository : AiRepository {

    override val isLiveAiEnabled: Boolean = false

    override suspend fun generateAttendanceSummary(
        user: User,
        overallPercentage: Double,
        courseStats: List<CourseAttendanceStat>,
        records: List<AttendanceRecord>,
        riskAssessments: List<StudentRiskAssessment>
    ): Result<AiSummaryInsight> {
        val pct = String.format(Locale.US, "%.1f%%", overallPercentage)
        val lowestCourse = courseStats.minByOrNull { it.attendancePercentage }
        val highestCourse = courseStats.maxByOrNull { it.attendancePercentage }
        val lateCount = records.count { it.status == AttendanceStatus.LATE }
        val highRiskCount = riskAssessments.count {
            it.riskLevel == RiskLevel.HIGH || it.riskLevel == RiskLevel.CRITICAL
        }

        val insight = when (user.role) {
            UserRole.STUDENT -> {
                val recs = buildList {
                    if (lowestCourse != null && lowestCourse.attendancePercentage < 85.0) {
                        add("Turn on reminders for ${lowestCourse.course.code} (${String.format(Locale.US, "%.0f%%", lowestCourse.attendancePercentage)}).")
                    } else {
                        add("Nice pace across all ${courseStats.size} classes.")
                    }
                    if (lateCount > 0) {
                        add("Try arriving 5 min early to cut late marks.")
                    } else {
                        add("No late check-ins so far — keep it up.")
                    }
                }
                AiSummaryInsight(
                    headline = "You're at $pct",
                    summary = buildString {
                        highestCourse?.let { append("Strongest: ${it.course.code} (${String.format(Locale.US, "%.0f%%", it.attendancePercentage)}). ") }
                        lowestCourse?.let { append("Watch: ${it.course.code} (${String.format(Locale.US, "%.0f%%", it.attendancePercentage)}).") }
                    }.trim().ifEmpty { "Sample summary from your demo records." },
                    recommendations = recs,
                    isPlaceholder = true
                )
            }

            UserRole.LECTURER -> {
                val recs = buildList {
                    if (highRiskCount > 0) {
                        add("Check in with $highRiskCount student(s) below.")
                    } else {
                        add("Everyone is doing well right now.")
                    }
                    lowestCourse?.let {
                        add("${it.course.code} has the lowest average (${String.format(Locale.US, "%.0f%%", it.attendancePercentage)}).")
                    }
                }
                AiSummaryInsight(
                    headline = "Class average: $pct",
                    summary = "${courseStats.size} classes · ${records.size} check-ins (sample mode).",
                    recommendations = recs,
                    isPlaceholder = true
                )
            }

            UserRole.ADMIN, UserRole.HR_MANAGER -> {
                val flagged = records.count { it.isSuspicious }
                AiSummaryInsight(
                    headline = "Campus average: $pct",
                    summary = "$highRiskCount at risk · $flagged flagged check-ins (sample mode).",
                    recommendations = listOf(
                        "Review $flagged flagged check-in(s) in Audit.",
                        "Follow up on classes below 75%."
                    ),
                    isPlaceholder = true
                )
            }
        }

        return Result.success(insight)
    }

    override suspend fun askCampusAssistant(
        question: String,
        user: User,
        overallPercentage: Double,
        activeSessionCount: Int,
        courseStats: List<CourseAttendanceStat>
    ): Result<AiChatMessage> {
        val q = question.trim().lowercase()
        val pct = String.format(Locale.US, "%.1f%%", overallPercentage)
        val lowest = courseStats.minByOrNull { it.attendancePercentage }
        val highest = courseStats.maxByOrNull { it.attendancePercentage }

        val reply = when {
            "risk" in q || "lowest" in q || "miss" in q || "behind" in q -> {
                if (lowest != null) {
                    "Right now your lowest class is ${lowest.course.code} (${lowest.course.title}) at ${String.format(Locale.US, "%.0f%%", lowest.attendancePercentage)}. Turning on reminders in your Timetable can help you catch the next one! (Sample reply)"
                } else {
                    "I don't see any class stats yet, so check back once you've logged a few sessions. (Sample reply)"
                }
            }
            "qr" in q || "check" in q || "scan" in q || "token" in q -> {
                "You have $activeSessionCount class(es) open right now. Just scan the classroom QR code to check in — it checks for duplicates automatically. (Sample reply)"
            }
            "location" in q || "gps" in q || "geofence" in q || "radius" in q -> {
                "We only check your location when you mark attendance, making sure you're close to the classroom. You can preview how that works on the Location screen. (Sample reply)"
            }
            "badge" in q || "reward" in q || "streak" in q -> {
                "You earn badges as you stay consistent — like Consistent Scholar (80%+), 5-Class Streak, and Clean Record. Open Badges to see how close you are! (Sample reply)"
            }
            "best" in q || "summary" in q || "status" in q || "how am i" in q -> {
                val topLine = highest?.let { " Your strongest class is ${it.course.code} at ${String.format(Locale.US, "%.0f%%", it.attendancePercentage)}." } ?: ""
                "Hey ${user.fullName.substringBefore(" ")}! You're at $pct overall across ${courseStats.size} classes, with $activeSessionCount open right now.$topLine (Sample reply)"
            }
            else -> {
                "I'm in preview mode right now (live AI needs Firebase), so I can give quick sample answers from your demo records. You're at $pct across ${courseStats.size} classes — try asking about your lowest class, QR/NFC check-in, or badges!"
            }
        }

        return Result.success(
            AiChatMessage(
                id = "ai_${UUID.randomUUID().toString().take(8)}",
                isFromUser = false,
                text = reply,
                timestampMillis = System.currentTimeMillis(),
                isPlaceholder = true
            )
        )
    }
}
