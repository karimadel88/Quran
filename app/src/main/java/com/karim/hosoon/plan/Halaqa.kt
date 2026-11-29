package com.karim.hosoon.plan

import com.karim.hosoon.data.Settings
import com.karim.hosoon.data.SheikhSession
import java.time.LocalDate

val WEEK_DAYS = listOf(6 to "السبت", 7 to "الأحد", 1 to "الاتنين", 2 to "التلات", 3 to "الأربع", 4 to "الخميس", 5 to "الجمعة")

fun dayOfWeek(day: Long): Int = LocalDate.ofEpochDay(day).dayOfWeek.value

/** State of the user's sessions with the sheikh relative to a day. */
data class HalaqaInfo(
    val isToday: Boolean,
    val loggedToday: Boolean,
    val isTomorrow: Boolean,
    /** Next session day (today if today's session is not logged yet). */
    val nextDay: Long?,
    /** What to recite at the next session, from the latest logged session. */
    val assignmentNew: List<Int>,
    val assignmentReview: List<Int>,
    val latest: SheikhSession?,
)

object Halaqa {
    fun nextDay(s: Settings, from: Long, includeFrom: Boolean): Long? {
        if (s.sheikhDays.isEmpty()) return null
        for (i in (if (includeFrom) 0 else 1)..7) if (dayOfWeek(from + i) in s.sheikhDays) return from + i
        return null
    }

    private fun range(a: Int?, b: Int?): List<Int> {
        val f = a ?: return emptyList()
        val t = b ?: f
        return (minOf(f, t)..maxOf(f, t)).toList()
    }

    fun info(s: Settings, sessions: List<SheikhSession>, today: Long): HalaqaInfo {
        val latest = sessions.firstOrNull()
        val isToday = dayOfWeek(today) in s.sheikhDays
        val loggedToday = sessions.any { it.day == today }
        // The assignment for the upcoming session is the "next" part of the latest session before it.
        val source = sessions.firstOrNull { it.day < today || (loggedToday && it.day == today) }
        val next = nextDay(s, today, includeFrom = !loggedToday) ?: source?.nextDay?.takeIf { it >= today }
        return HalaqaInfo(
            isToday = isToday,
            loggedToday = loggedToday,
            isTomorrow = dayOfWeek(today + 1) in s.sheikhDays,
            nextDay = next,
            assignmentNew = range(source?.nextNewFrom, source?.nextNewTo),
            assignmentReview = range(source?.nextReviewFrom, source?.nextReviewTo),
            latest = latest,
        )
    }
}
