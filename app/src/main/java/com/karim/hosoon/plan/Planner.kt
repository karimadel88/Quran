package com.karim.hosoon.plan

import com.karim.hosoon.data.DayLog
import com.karim.hosoon.data.HIZB_COUNT
import com.karim.hosoon.data.MemorizedPage
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.PAGE_COUNT
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.Settings
import com.karim.hosoon.data.TestResult
import kotlin.math.ceil

/** Today's work according to the Five Fortresses (الحصون الخمسة) method. */
data class DailyPlan(
    /** الحصن الأول: القراءة والاستماع */
    val readingHizbs: List<Int>,
    val readingPages: IntRange,
    /** الحصن الثاني: التحضير */
    val prepWeekly: List<Int>,
    val prepNightly: List<Int>,
    /** الحصن الثالث: مراجعة القريب */
    val near: List<Int>,
    /** الحصن الرابع: مراجعة البعيد */
    val far: List<Int>,
    /** الحصن الخامس: الحفظ الجديد */
    val newPages: List<Int>,
    val newDoneToday: List<Int>,
    val weakPages: List<Int>,
    val memorizedCount: Int,
    val finishedQuran: Boolean,
    /** New pages come from the sheikh's assignment. */
    val fromAssignment: Boolean = false,
    val assignmentDone: Boolean = false,
)

object Planner {

    /** The order in which pages are memorized. */
    fun order(q: QuranData, direction: Int): List<Int> =
        if (direction == 0) (1..PAGE_COUNT).toList()
        else (30 downTo 1).flatMap { q.pagesOfJuz(it) }

    fun plan(
        q: QuranData,
        s: Settings,
        memorized: List<MemorizedPage>,
        today: Long,
        mistakes: List<Mistake>,
        tests: List<TestResult>,
        halaqa: HalaqaInfo? = null,
    ): DailyPlan {
        val order = order(q, s.direction)
        val pos = IntArray(PAGE_COUNT + 1).also { arr -> order.forEachIndexed { i, p -> arr[p] = i } }
        val memoSet = memorized.associateBy { it.page }

        // الحفظ الجديد: today's already-memorized pages first, then the next unmemorized pages.
        val doneToday = memorized.filter { it.day == today }.map { it.page }.sortedBy { pos[it] }
        val upcoming = order.filter { it !in memoSet }
        val assignment = halaqa?.assignmentNew.orEmpty()
        val useAssignment = s.followAssignment && s.sheikhDays.isNotEmpty() && assignment.isNotEmpty() && halaqa?.nextDay != null
        val newPages: List<Int>
        val afterToday: List<Int>
        if (useAssignment) {
            // Spread what is left of the assignment over the days before the next session.
            val pending = assignment.filter { it !in memoSet }
            val doneInAssignment = doneToday.filter { it in assignment }
            val days = (halaqa!!.nextDay!! - today).toInt().coerceAtLeast(1)
            val target = ceil((pending.size + doneInAssignment.size) / days.toDouble()).toInt()
            val slots = (target - doneInAssignment.size).coerceAtLeast(0)
            newPages = doneToday + pending.take(slots)
            afterToday = pending.drop(slots) + upcoming.filter { it !in assignment }
        } else {
            val remainingSlots = (s.newPagesPerDay - doneToday.size).coerceAtLeast(0)
            newPages = doneToday + upcoming.take(remainingSlots)
            afterToday = upcoming.drop(remainingSlots)
        }

        // مراجعة القريب / البعيد: everything memorized before today, in memorization order.
        val old = memorized.filter { it.day != today }.map { it.page }.sortedBy { pos[it] }
        val near = old.takeLast(s.nearCount)
        val farAll = old.dropLast(s.nearCount)
        val far = if (farAll.isEmpty()) emptyList() else {
            val cycle = s.farCycleDays.coerceAtLeast(1)
            val chunk = ceil(farAll.size / cycle.toDouble()).toInt()
            val idx = (today % cycle).toInt()
            farAll.drop(idx * chunk).take(chunk).ifEmpty { farAll.take(chunk) }
        }

        // القراءة: the hizb(s) for today.
        val startHizb = if (s.readingAdvancedDay == today) wrapHizb(s.readingHizb - s.readingHizbsPerDay) else s.readingHizb
        val hizbs = (0 until s.readingHizbsPerDay).map { wrapHizb(startHizb + it) }
        val readingPages = q.hizbPages(hizbs.first()).first..q.hizbPages(hizbs.last()).last

        // Weak pages: unresolved mistakes, or more wrong than right in recent tests.
        val weak = buildSet {
            mistakes.filter { !it.resolved }.forEach { add(it.page) }
            tests.groupBy { it.page }.forEach { (p, r) -> if (r.count { !it.correct } > r.count { it.correct }) add(p) }
        }.filter { it in memoSet }.sorted()

        return DailyPlan(
            readingHizbs = hizbs,
            readingPages = readingPages,
            prepWeekly = afterToday.take(7 * s.newPagesPerDay),
            prepNightly = if (useAssignment) afterToday.take(maxOf(1, newPages.size)) else afterToday.take(s.newPagesPerDay),
            near = near,
            far = far,
            newPages = newPages,
            newDoneToday = doneToday,
            weakPages = weak,
            memorizedCount = memorized.size,
            finishedQuran = upcoming.isEmpty(),
            fromAssignment = useAssignment,
            assignmentDone = useAssignment && assignment.all { it in memoSet },
        )
    }

    fun wrapHizb(h: Int): Int = ((h - 1) % HIZB_COUNT + HIZB_COUNT) % HIZB_COUNT + 1

    /** Longest run of active days ever. */
    fun bestStreak(logs: List<DayLog>): Int {
        val days = logs.filter { it.active }.map { it.day }.sorted()
        var best = 0; var run = 0; var prev = Long.MIN_VALUE
        for (d in days) { run = if (d == prev + 1) run + 1 else 1; best = maxOf(best, run); prev = d }
        return best
    }

    /** Consecutive active days ending today (or yesterday if today is not started yet). */
    fun streak(logs: List<DayLog>, today: Long): Int {
        val active = logs.filter { it.active }.map { it.day }.toSet()
        var d = if (today in active) today else today - 1
        var n = 0
        while (d in active) { n++; d-- }
        return n
    }
}
