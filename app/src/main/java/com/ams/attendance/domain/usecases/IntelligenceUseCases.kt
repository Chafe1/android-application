package com.ams.attendance.domain.usecases

import com.ams.attendance.domain.models.AchievementBadge
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.RiskLevel
import com.ams.attendance.domain.models.StudentRiskAssessment
import com.ams.attendance.domain.models.SuspiciousPatternAlert
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.models.VerificationStatus
import java.util.Locale

/**
 * Pure Kotlin predictive analytics, anomaly detection, and student badge use cases.
 * Designed as deterministic client-side heuristics for Demo Mode; production ML/analytics
 * runs on the future FastAPI backend.
 */
class PredictStudentRiskUseCase(
    private val calculatePercentage: CalculateAttendancePercentageUseCase = CalculateAttendancePercentageUseCase()
) {
    operator fun invoke(
        students: List<User>,
        records: List<AttendanceRecord>
    ): List<StudentRiskAssessment> {
        return students.mapNotNull { student ->
            val stuRecords = records.filter { it.studentId == student.id }
            if (stuRecords.isEmpty()) return@mapNotNull null

            val rate = calculatePercentage(stuRecords)
            val missed = stuRecords.count { it.status == AttendanceStatus.ABSENT || it.status == AttendanceStatus.REJECTED }
            val late = stuRecords.count { it.status == AttendanceStatus.LATE }
            val flagged = stuRecords.count { it.isSuspicious || it.verificationStatus == VerificationStatus.FLAGGED_LOCATION }

            var score = 0
            val reasons = mutableListOf<String>()

            if (rate < 60.0) {
                score += 50
                reasons.add("Attendance rate below 60% (${String.format(Locale.US, "%.1f%%", rate)})")
            } else if (rate < 70.0) {
                score += 36
                reasons.add("Attendance rate below 70% threshold (${String.format(Locale.US, "%.1f%%", rate)})")
            } else if (rate < 82.0) {
                score += 18
                reasons.add("Approaching watch zone (${String.format(Locale.US, "%.1f%%", rate)})")
            }

            if (missed >= 2) {
                score += (missed * 10).coerceAtMost(30)
                reasons.add("$missed missed/rejected classes recorded")
            } else if (missed == 1) {
                score += 8
                reasons.add("1 missed class recorded")
            }

            if (late >= 2) {
                score += 10
                reasons.add("$late late check-ins detected")
            }

            if (flagged > 0) {
                score += (flagged * 14).coerceAtMost(28)
                reasons.add("$flagged location-flagged submission(s)")
            }

            val clamped = score.coerceIn(0, 100)
            val level = when {
                clamped >= 70 -> RiskLevel.CRITICAL
                clamped >= 48 -> RiskLevel.HIGH
                clamped >= 22 -> RiskLevel.MODERATE
                else -> RiskLevel.LOW
            }
            if (reasons.isEmpty()) {
                reasons.add("Consistent on-time attendance pattern")
            }

            StudentRiskAssessment(
                studentId = student.id,
                studentName = student.fullName,
                studentNumber = student.institutionalId,
                departmentName = student.departmentName,
                attendanceRate = rate,
                missedCount = missed,
                lateCount = late,
                flaggedCount = flagged,
                riskScore = clamped,
                riskLevel = level,
                reasons = reasons
            )
        }.sortedByDescending { it.riskScore }
    }
}

class DetectSuspiciousPatternsUseCase {
    operator fun invoke(records: List<AttendanceRecord>): List<SuspiciousPatternAlert> {
        val alerts = mutableListOf<SuspiciousPatternAlert>()

        // 1. Out-of-radius / flagged location records
        records.filter { it.verificationStatus == VerificationStatus.FLAGGED_LOCATION || it.isSuspicious }
            .forEach { rec ->
                val distText = rec.distanceMeters?.let { "~${it.toInt()} m from hall" } ?: "outside hall radius"
                alerts.add(
                    SuspiciousPatternAlert(
                        id = "pat_loc_${rec.id}",
                        severity = if ((rec.distanceMeters ?: 0.0) > 500.0) "High" else "Medium",
                        title = "Out-of-Range Check-in Flagged",
                        description = "${rec.studentName} submitted ${rec.courseCode} from $distText.",
                        courseCode = rec.courseCode,
                        studentName = rec.studentName,
                        detectedAtMillis = rec.markedAtMillis
                    )
                )
            }

        // 2. Repeated rejections per student
        records.filter { it.status == AttendanceStatus.REJECTED }
            .groupBy { it.studentId }
            .filter { it.value.size >= 1 }
            .forEach { (_, list) ->
                val sample = list.first()
                if (list.size >= 2) {
                    alerts.add(
                        SuspiciousPatternAlert(
                            id = "pat_rej_${sample.studentId}",
                            severity = "High",
                            title = "Multiple Rejected Attempts",
                            description = "${sample.studentName} has ${list.size} rejected submissions requiring registry review.",
                            courseCode = sample.courseCode,
                            studentName = sample.studentName,
                            detectedAtMillis = sample.markedAtMillis
                        )
                    )
                }
            }

        // 3. Burst check-ins across different courses within 2 minutes for same student
        records.groupBy { it.studentId }.forEach { (_, stuRecs) ->
            val sorted = stuRecs.sortedBy { it.markedAtMillis }
            for (i in 1 until sorted.size) {
                val prev = sorted[i - 1]
                val curr = sorted[i]
                val diffMs = curr.markedAtMillis - prev.markedAtMillis
                if (prev.courseId != curr.courseId && diffMs in 0..120_000L) {
                    alerts.add(
                        SuspiciousPatternAlert(
                            id = "pat_burst_${curr.id}",
                            severity = "Medium",
                            title = "Rapid Cross-Course Check-in",
                            description = "${curr.studentName} checked into ${prev.courseCode} and ${curr.courseCode} within 2 minutes.",
                            courseCode = curr.courseCode,
                            studentName = curr.studentName,
                            detectedAtMillis = curr.markedAtMillis
                        )
                    )
                }
            }
        }

        return alerts.sortedByDescending { it.detectedAtMillis }
    }
}

class ComputeAchievementBadgesUseCase {
    operator fun invoke(
        overallPercentage: Double,
        records: List<AttendanceRecord>,
        courseStats: List<CourseAttendanceStat>
    ): List<AchievementBadge> {
        val presentCount = records.count { it.status == AttendanceStatus.PRESENT }
        val verifiedCount = records.count { it.verificationStatus == VerificationStatus.SIMULATED_VERIFIED }
        val perfectCourses = courseStats.count { it.totalSessions > 0 && it.attendancePercentage >= 95.0 }
        val hasHighStreak = presentCount >= 5
        val zeroRecentRejections = records.none { it.status == AttendanceStatus.REJECTED }

        return listOf(
            AchievementBadge(
                id = "bdg_scholar",
                title = "Consistent Scholar",
                description = "Maintain 80%+ overall semester attendance.",
                unlocked = overallPercentage >= 80.0,
                progressLabel = "${String.format(Locale.US, "%.0f", overallPercentage)} / 80%",
                progressFraction = (overallPercentage / 80.0).toFloat().coerceIn(0f, 1f)
            ),
            AchievementBadge(
                id = "bdg_streak",
                title = "5-Class Streak",
                description = "Record at least 5 verified Present check-ins.",
                unlocked = hasHighStreak,
                progressLabel = "${presentCount.coerceAtMost(5)} / 5 classes",
                progressFraction = (presentCount / 5f).coerceIn(0f, 1f)
            ),
            AchievementBadge(
                id = "bdg_verified",
                title = "Campus Verified",
                description = "Complete 5+ location or QR verified submissions.",
                unlocked = verifiedCount >= 5,
                progressLabel = "${verifiedCount.coerceAtMost(5)} / 5 verified",
                progressFraction = (verifiedCount / 5f).coerceIn(0f, 1f)
            ),
            AchievementBadge(
                id = "bdg_course_star",
                title = "Course Star",
                description = "Reach 95%+ attendance in any enrolled course.",
                unlocked = perfectCourses >= 1,
                progressLabel = if (perfectCourses >= 1) "$perfectCourses course(s)" else "0 / 1 course",
                progressFraction = if (perfectCourses >= 1) 1f else 0.6f
            ),
            AchievementBadge(
                id = "bdg_clean",
                title = "Clean Record",
                description = "Maintain zero rejected attendance submissions.",
                unlocked = zeroRecentRejections,
                progressLabel = if (zeroRecentRejections) "Zero rejections" else "Flagged item present",
                progressFraction = if (zeroRecentRejections) 1f else 0.35f
            )
        )
    }
}
