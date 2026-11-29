package com.karim.hosoon

import com.karim.hosoon.data.MemorizedPage
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.data.Settings
import com.karim.hosoon.data.pagesText
import com.karim.hosoon.plan.Planner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlannerTest {
    private val q: QuranData = QuranRepository.parse(
        File("src/main/assets/surahs.tsv").readText(),
        File("src/main/assets/quran.tsv").readText(), File("src/main/assets/layout.tsv").readText(),
    )

    @Test fun quranDataIsComplete() {
        assertEquals(6236, q.ayahs.size)
        assertEquals(114, q.surahs.size)
        assertEquals(1, q.page(1).first().surah)
        assertEquals(78, q.page(582).first().surah) // النبأ أول جزء عم
        assertEquals(582, q.juzStartPage(30))
        assertEquals(604, q.page(604).first().page)
        assertEquals("البقرة", q.surah(2).name)
        assertEquals(1..2, q.hizbPages(1).let { it.first..minOf(it.last, 2) })
    }

    @Test fun noSplitTanweenWords() {
        val stray = q.ayahs.flatMap { it.words }.count { it == "ا" || it == "ى" }
        assertEquals(0, stray)
        val w = q.ayah(89, 20).words
        assertEquals(4, w.size)
        assertTrue(w[2].startsWith("ح") && w[2].endsWith("ا"))
    }

    @Test fun backwardOrderStartsWithJuzAmma() {
        val order = Planner.order(q, 1)
        assertEquals(604, order.size)
        assertEquals(582, order.first())
        assertEquals(order.toSet().size, 604)
        // جزء تبارك بعد جزء عم
        assertEquals(q.juzStartPage(29), order[q.pagesOfJuz(30).size])
    }

    @Test fun freshStartPlansFirstPage() {
        val p = Planner.plan(q, Settings(direction = 1), emptyList(), 100, emptyList(), emptyList())
        assertEquals(listOf(582), p.newPages)
        assertEquals(listOf(583), p.prepNightly)
        assertEquals(7, p.prepWeekly.size)
        assertTrue(p.near.isEmpty() && p.far.isEmpty())
    }

    @Test fun reviewSplitsNearAndFar() {
        val day = 1000L
        // Juz 30 + 29 memorized long ago (43 pages).
        val old = (q.pagesOfJuz(30) + q.pagesOfJuz(29)).map { MemorizedPage(it, 0, 0) }
        val s = Settings(direction = 1, nearCount = 20, farCycleDays = 7)
        val p = Planner.plan(q, s, old, day, emptyList(), emptyList())
        assertEquals(20, p.near.size)
        // The newest 20 in order are the last pages of juz 29.
        assertTrue(p.near.all { q.juzOfPage(it) == 29 })
        val farAll = old.size - 20
        assertTrue(p.far.size in 1..((farAll + 6) / 7))
        // Over a full cycle every far page is reviewed.
        val covered = (0 until 7).flatMap { Planner.plan(q, s, old, day + it, emptyList(), emptyList()).far }.toSet()
        assertEquals(farAll, covered.size)
        assertEquals(q.juzStartPage(28), p.newPages.first())
    }

    @Test fun todaysMemorizedPageStaysAsToday() {
        val day = 50L
        val memo = listOf(MemorizedPage(582, 1, day))
        val p = Planner.plan(q, Settings(direction = 1), memo, day, emptyList(), emptyList())
        assertEquals(listOf(582), p.newPages)
        assertEquals(listOf(582), p.newDoneToday)
        assertEquals(listOf(583), p.prepNightly)
        val tomorrow = Planner.plan(q, Settings(direction = 1), memo, day + 1, emptyList(), emptyList())
        assertEquals(listOf(583), tomorrow.newPages)
        assertEquals(listOf(582), tomorrow.near)
    }

    @Test fun weakPagesFromMistakes() {
        val memo = listOf(MemorizedPage(600, 0, 0))
        val m = Mistake(surah = 112, ayah = 1, page = 604, wordIndex = 0, type = 0, note = "", createdAt = 0)
        val m2 = m.copy(page = 600)
        val p = Planner.plan(q, Settings(), memo, 10, listOf(m, m2), emptyList())
        assertEquals(listOf(600), p.weakPages)
    }

    @Test fun readingAdvancesAndWraps() {
        assertEquals(1, Planner.wrapHizb(61))
        assertEquals(60, Planner.wrapHizb(0))
        val s = Settings(readingHizb = 5, readingAdvancedDay = 7, readingHizbsPerDay = 1)
        assertEquals(listOf(4), Planner.plan(q, s, emptyList(), 7, emptyList(), emptyList()).readingHizbs)
        assertEquals(listOf(5), Planner.plan(q, s, emptyList(), 8, emptyList(), emptyList()).readingHizbs)
    }

    @Test fun sheikhAssignmentIsSpreadUntilNextSession() {
        // Find a Saturday so the weekday maths is deterministic.
        var sat = 20000L
        while (com.karim.hosoon.plan.dayOfWeek(sat) != 6) sat++
        val s = Settings(direction = 1, sheikhDays = setOf(6, 2)) // السبت والتلات
        val session = com.karim.hosoon.data.SheikhSession(id = 1, day = sat, sheikh = "", nextNewFrom = 582, nextNewTo = 585)
        val h = com.karim.hosoon.plan.Halaqa.info(s, listOf(session), sat + 1) // الأحد، الحلقة الجاية التلات
        assertEquals(sat + 3, h.nextDay)
        assertEquals(listOf(582, 583, 584, 585), h.assignmentNew)
        val p = Planner.plan(q, s, emptyList(), sat + 1, emptyList(), emptyList(), h)
        assertTrue(p.fromAssignment)
        assertEquals(listOf(582, 583), p.newPages) // 4 pages over 2 days
        val memo = listOf(582, 583, 584, 585).map { MemorizedPage(it, 0, sat) }
        val done = Planner.plan(q, s, memo, sat + 2, emptyList(), emptyList(), com.karim.hosoon.plan.Halaqa.info(s, listOf(session), sat + 2))
        assertTrue(done.assignmentDone)
        assertTrue(done.newPages.isEmpty())
    }

    @Test fun audioFileNameIgnoresArabicLocale() {
        val old = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale("ar", "EG"))
            assertEquals("002255.mp3", com.karim.hosoon.player.AudioCache.name(2, 255))
        } finally {
            java.util.Locale.setDefault(old)
        }
    }

    @Test fun mushafLayoutCoversEveryWordOnce() {
        val seen = HashSet<Pair<Int, Int>>()
        var total = 0
        for (p in 1..604) {
            val lines = q.pageLines(p)
            if (p > 2) assertEquals("page $p", 15, lines.size)
            for (l in lines) if (l is com.karim.hosoon.data.PageLine.Words) for (w in l.words) {
                assertEquals(p, w.ayah.page)
                assertTrue(seen.add(w.ayah.index to w.index)); total++
            }
        }
        assertEquals(q.ayahs.sumOf { it.words.size }, total)
        // Surah headers: 114, the ones starting a page sit at the bottom of the previous page.
        val headers = (1..604).flatMap { q.pageLines(it) }.count { it is com.karim.hosoon.data.PageLine.Header }
        assertEquals(114, headers)
    }

    @Test fun pagesTextCompressesRanges() {
        assertEquals("ص ١–٣، ٥", pagesText(listOf(3, 1, 2, 5)))
    }
}
