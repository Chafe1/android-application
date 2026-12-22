package com.ams.attendance.domain.usecases

import com.ams.attendance.core.utils.LocationHelper
import com.ams.attendance.core.utils.QrPayloadCodec
import com.ams.attendance.core.utils.QrSessionPayload
import com.ams.attendance.domain.models.AttendanceRecord
import com.ams.attendance.domain.models.AttendanceSession
import com.ams.attendance.domain.models.AttendanceStatus
import com.ams.attendance.domain.models.Course
import com.ams.attendance.domain.models.CourseAttendanceStat
import com.ams.attendance.domain.models.TrendPoint
import kotlin.math.roundToInt

/**
 * Pure Kotlin domain use cases kept independent of Compose/UI so they are fully unit-testable.
 */
class CalculateAttendancePercentageUseCase {
    /**
     * Late arrivals count as 0.75 credit toward attendance (institutional configurable rule).
     * Present = 1.0, Late = 0.75, Absent/Rejected = 0.0. Pending records are excluded from denominator.
     */
    operator fun invoke(records: List<AttendanceRecord>): Double {
        val graded = records.filter { it.status != AttendanceStatus.PENDING }
        if (graded.isEmpty()) return 0.0
        val points = graded.sumOf {
            when (it.status) {
                AttendanceStatus.PRESENT -> 1.0
                AttendanceStatus.LATE -> 0.75
                AttendanceStatus.ABSENT,
                AttendanceStatus.REJECTED,
                AttendanceStatus.PENDING -> 0.0
            }
        }
        return ((points / graded.size) * 1000.0).roundToInt() / 10.0
    }
}

class CheckSessionExpirationUseCase {
    fun isExpired(session: AttendanceSession, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return session.isClosed || nowMillis > session.endTimeMillis
    }

    fun remainingSeconds(session: AttendanceSession, nowMillis: Long = System.currentTimeMillis()): Long {
        if (session.isClosed) return 0L
        return ((session.endTimeMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    }
}

class ValidateQrPayloadUseCase {
    operator fun invoke(rawPayload: String): Result<QrSessionPayload> {
        return QrPayloadCodec.decode(rawPayload)
    }
}

class EvaluateLocationEligibilityUseCase {
    data class ResultStatus(
        val isWithinRange: Boolean,
        val distanceMeters: Double,
        val message: String
    )

    operator fun invoke(
        session: AttendanceSession,
        latitude: Double?,
        longitude: Double?
    ): ResultStatus {
        if (!session.requiresLocation) {
            return ResultStatus(
                isWithinRange = true,
                distanceMeters = 0.0,
                message = "Location check not required for this session."
            )
        }
        if (latitude == null || longitude == null) {
            return ResultStatus(
                isWithinRange = false,
                distanceMeters = -1.0,
                message = "Location reading missing. Submission will be flagged for review."
            )
        }
        val dist = LocationHelper.distanceMeters(
            lat1 = latitude,
            lon1 = longitude,
            lat2 = session.campusLatitude,
            lon2 = session.campusLongitude
        )
        val within = dist <= session.allowedRadiusMeters
        val rounded = dist.roundToInt()
        return if (within) {
            ResultStatus(
                isWithinRange = true,
                distanceMeters = dist,
                message = "Simulated proximity check: ~$rounded m from lecture hall (within ${session.allowedRadiusMeters.roundToInt()} m)."
            )
        } else {
            ResultStatus(
                isWithinRange = false,
                distanceMeters = dist,
                message = "Simulated proximity check: ~$rounded m from hall (outside ${session.allowedRadiusMeters.roundToInt()} m radius — may be flagged)."
            )
        }
    }
}

class ComputeCourseStatsUseCase(
    private val calculatePercentage: CalculateAttendancePercentageUseCase = CalculateAttendancePercentageUseCase()
) {
    operator fun invoke(
        courses: List<Course>,
        records: List<AttendanceRecord>
    ): List<CourseAttendanceStat> {
        return courses.map { course ->
            val courseRecords = records.filter { it.courseId == course.id }
            CourseAttendanceStat(
                course = course,
                totalSessions = courseRecords.size,
                attendedCount = courseRecords.count { it.status == AttendanceStatus.PRESENT },
                lateCount = courseRecords.count { it.status == AttendanceStatus.LATE },
                absentCount = courseRecords.count { it.status == AttendanceStatus.ABSENT },
                pendingCount = courseRecords.count { it.status == AttendanceStatus.PENDING },
                attendancePercentage = calculatePercentage(courseRecords)
            )
        }
    }
}

class ComputeWeeklyTrendsUseCase {
    fun defaultWeeklyTrends(overallPercentage: Double): List<TrendPoint> {
        val base = overallPercentage.coerceIn(60.0, 96.0)
        return listOf(
            TrendPoint("Wk 1", (base - 4.0).coerceIn(0.0, 100.0)),
            TrendPoint("Wk 2", (base + 1.5).coerceIn(0.0, 100.0)),
            TrendPoint("Wk 3", (base - 2.0).coerceIn(0.0, 100.0)),
            TrendPoint("Wk 4", (base + 3.0).coerceIn(0.0, 100.0)),
            TrendPoint("Wk 5", (base + 0.5).coerceIn(0.0, 100.0)),
            TrendPoint("Wk 6", base)
        )
    }

    fun defaultMonthlyTrends(): List<TrendPoint> {
        return listOf(
            TrendPoint("Jul", 79.2),
            TrendPoint("Aug", 83.4),
            TrendPoint("Sep", 86.1),
            TrendPoint("Oct", 84.8),
            TrendPoint("Nov", 88.3),
            TrendPoint("Dec", 87.6)
        )
    }
}
