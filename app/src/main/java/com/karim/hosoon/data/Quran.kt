package com.karim.hosoon.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

const val PAGE_COUNT = 604
const val JUZ_COUNT = 30
const val HIZB_COUNT = 60

data class Ayah(
    /** Global index 0..6235 in mushaf order. */
    val index: Int,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val juz: Int,
    /** Rub' al-hizb (quarter) 1..240. */
    val rub: Int,
    val sajda: Boolean,
    val text: String,
    val simple: String,
) {
    val hizb: Int get() = (rub - 1) / 4 + 1
    val words: List<String> by lazy { text.split(' ').filter { it.isNotBlank() } }
    val simpleWords: List<String> by lazy { simple.split(' ').filter { it.isNotBlank() } }
}

data class Surah(val number: Int, val name: String, val ayahCount: Int, val type: String)

class QuranData(val ayahs: List<Ayah>, val surahs: List<Surah>) {
    private val pageAyahs: Array<List<Ayah>> = Array(PAGE_COUNT + 1) { emptyList() }
    private val surahStart = IntArray(115)

    init {
        ayahs.groupBy { it.page }.forEach { (p, list) -> pageAyahs[p] = list }
        for (a in ayahs) if (a.ayah == 1) surahStart[a.surah] = a.index
    }

    fun surah(n: Int): Surah = surahs[n - 1]
    fun page(p: Int): List<Ayah> = pageAyahs[p.coerceIn(1, PAGE_COUNT)]
    fun ayah(surah: Int, ayah: Int): Ayah = ayahs[surahStart[surah] + ayah - 1]
    fun surahAyahs(surah: Int): List<Ayah> =
        ayahs.subList(surahStart[surah], surahStart[surah] + surahs[surah - 1].ayahCount)

    fun surahStartPage(surah: Int): Int = ayahs[surahStart[surah]].page
    fun juzOfPage(p: Int): Int = page(p).first().juz
    fun pagesOfJuz(juz: Int): List<Int> = (1..PAGE_COUNT).filter { juzOfPage(it) == juz }
    fun juzStartPage(juz: Int): Int = ayahs.first { it.juz == juz }.page

    /** Pages that contain the ayahs of the given hizb (1..60). */
    fun hizbPages(hizb: Int): IntRange {
        val list = ayahs.filter { it.hizb == hizb }
        return list.first().page..list.last().page
    }

    /** Ayah index range for a range of pages. */
    fun pagesIndexRange(from: Int, to: Int): IntRange {
        val a = page(minOf(from, to)).first().index
        val b = page(maxOf(from, to)).last().index
        return a..b
    }

    /** "البقرة" or "البقرة - آل عمران" for the surahs on a page. */
    fun pageSurahNames(p: Int): String =
        page(p).map { it.surah }.distinct().joinToString(" - ") { surah(it).name }

    fun ayahLabel(a: Ayah): String = "${surah(a.surah).name} ${a.ayah.ar()}"
}

object QuranRepository {
    fun parse(surahsTsv: String, quranTsv: String): QuranData {
        val surahs = surahsTsv.lineSequence().filter { it.isNotBlank() }.map {
            val c = it.split('\t')
            Surah(c[0].toInt(), c[1], c[2].toInt(), c[3])
        }.toList()
        val ayahs = ArrayList<Ayah>(6236)
        quranTsv.lineSequence().filter { it.isNotBlank() }.forEach {
            val c = it.split('\t')
            ayahs += Ayah(
                index = ayahs.size,
                surah = c[0].toInt(), ayah = c[1].toInt(), page = c[2].toInt(),
                juz = c[3].toInt(), rub = c[4].toInt(), sajda = c[5] == "1",
                text = c[6], simple = c[7],
            )
        }
        return QuranData(ayahs, surahs)
    }

    /** For tests. */
    fun set(data: QuranData) { _data.value = data }

    private val _data = MutableStateFlow<QuranData?>(null)
    val data: StateFlow<QuranData?> = _data

    suspend fun load(context: Context) {
        if (_data.value != null) return
        val loaded = withContext(Dispatchers.IO) {
            parse(
                context.assets.open("surahs.tsv").bufferedReader(Charsets.UTF_8).readText(),
                context.assets.open("quran.tsv").bufferedReader(Charsets.UTF_8).readText(),
            )
        }
        _data.value = loaded
    }
}

private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

/** Arabic-Indic digits. */
fun Int.ar(): String = toString().map { if (it in '0'..'9') AR_DIGITS[it - '0'] else it }.joinToString("")

fun Long.ar(): String = toString().map { if (it in '0'..'9') AR_DIGITS[it - '0'] else it }.joinToString("")

/** Compress a list of pages into "ص ١-٢٠، ٣٥" style text. */
fun pagesText(pages: List<Int>): String {
    if (pages.isEmpty()) return "—"
    val sorted = pages.distinct().sorted()
    val parts = mutableListOf<String>()
    var start = sorted[0]
    var prev = sorted[0]
    for (p in sorted.drop(1) + Int.MIN_VALUE) {
        if (p == prev + 1) { prev = p; continue }
        parts += if (start == prev) start.ar() else "${start.ar()}–${prev.ar()}"
        start = p; prev = p
    }
    return "ص " + parts.joinToString("، ")
}

/** Strips Arabic diacritics/Quranic marks, keeping base letters (for first-letter hints). */
fun firstLetter(word: String): String {
    val c = word.firstOrNull { Character.getType(it) == Character.OTHER_LETTER.toInt() } ?: return word.take(1)
    return c.toString()
}
