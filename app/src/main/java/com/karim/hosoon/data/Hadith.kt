package com.karim.hosoon.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * A hadith to memorize: its text is Sahih al-Bukhari's own (verified against the number), and its
 * explanation, word meanings, benefits and takhrij are HadeethEnc.com's, shown exactly as published.
 */
data class Hadith(
    /** Position in the memorization order (0-based). */
    val order: Int,
    val id: String,
    val bukhari: Int,
    /** Numbers the encyclopedia cites (may differ when the number was corrected by matching the text). */
    val citedNums: List<Int>,
    /** "cited" (the cited number matched) or "search" (found by matching the text in all of Bukhari). */
    val numberVerifiedBy: String,
    val title: String,
    /** Full text from Sahih al-Bukhari, with its chain of narrators. */
    val bukhariText: String,
    /** Where the narration from the companion starts in [bukhariText], if detected. */
    val matnStart: Int?,
    /** The hadith's wording as given by the encyclopedia (which the explanation follows). */
    val encText: String,
    val explanation: String,
    val meanings: String,
    val benefits: String,
    val grade: String,
    val takhrij: String,
    val reference: String,
    val link: String,
    val categories: List<String>,
) {
    /** What to memorize: Bukhari's text from the companion onward (or all of it). */
    val text: String get() = bukhariText.substring(matnStart ?: 0).trim()
    val isnad: String get() = matnStart?.let { bukhariText.substring(0, it).trim() } ?: ""
    val words: List<String> by lazy { text.split(' ').filter { it.isNotBlank() } }
}

class HadithData(val hadiths: List<Hadith>, val source: String, val sourceUrl: String, val version: String, val info: String, val textSource: String)

object HadithRepository {
    private val _data = MutableStateFlow<HadithData?>(null)
    val data: StateFlow<HadithData?> = _data

    fun parse(json: String): HadithData {
        val o = JSONObject(json)
        val arr = o.getJSONArray("hadiths")
        val list = (0 until arr.length()).map { i ->
            val h = arr.getJSONObject(i)
            val nums = h.getJSONArray("citedNums")
            val cats = h.getJSONArray("categories")
            Hadith(
                order = i,
                id = h.getString("id"),
                bukhari = h.getInt("bukhari"),
                citedNums = (0 until nums.length()).map { nums.getInt(it) },
                numberVerifiedBy = h.getString("numberVerifiedBy"),
                title = h.getString("title"),
                bukhariText = h.getString("bukhariText"),
                matnStart = if (h.isNull("matnStart")) null else h.getInt("matnStart"),
                encText = h.getString("encText"),
                explanation = h.getString("explanation"),
                meanings = h.getString("meanings"),
                benefits = h.getString("benefits"),
                grade = h.getString("grade"),
                takhrij = h.getString("takhrij"),
                reference = h.getString("reference"),
                link = h.getString("link"),
                categories = (0 until cats.length()).map { cats.getString(it) },
            )
        }
        return HadithData(list, o.getString("source"), o.getString("sourceUrl"), o.getString("version"), o.getString("info"), o.getString("textSource"))
    }

    fun set(d: HadithData) { _data.value = d }

    suspend fun load(context: Context) {
        if (_data.value != null) return
        val d = withContext(Dispatchers.IO) {
            parse(context.assets.open("hadith.json").bufferedReader(Charsets.UTF_8).readText())
        }
        _data.value = d
    }
}

/** True when a source field holds real text (the source uses "..." for empty fields). */
fun String.hasContent(): Boolean = isNotBlank() && trim().trim('.', '…').isNotBlank()
