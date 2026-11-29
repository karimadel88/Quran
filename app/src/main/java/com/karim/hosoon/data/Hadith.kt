package com.karim.hosoon.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A hadith from HadeethEnc.com, shown exactly as published (no edits). */
data class Hadith(
    /** Position in the memorization order (0-based). */
    val order: Int,
    val id: String,
    val bukhari: Int,
    val bukhariNums: List<Int>,
    val title: String,
    val text: String,
    val explanation: String,
    val meanings: String,
    val benefits: String,
    val grade: String,
    val takhrij: String,
    val reference: String,
    val link: String,
    val categories: List<String>,
) {
    val words: List<String> by lazy { text.split(' ').filter { it.isNotBlank() } }
}

class HadithData(val hadiths: List<Hadith>, val source: String, val sourceUrl: String, val version: String, val info: String)

object HadithRepository {
    private val _data = MutableStateFlow<HadithData?>(null)
    val data: StateFlow<HadithData?> = _data

    fun parse(json: String): HadithData {
        val o = JSONObject(json)
        val arr = o.getJSONArray("hadiths")
        val list = (0 until arr.length()).map { i ->
            val h = arr.getJSONObject(i)
            val nums = h.getJSONArray("bukhariNums")
            val cats = h.getJSONArray("categories")
            Hadith(
                order = i,
                id = h.getString("id"),
                bukhari = h.getInt("bukhari"),
                bukhariNums = (0 until nums.length()).map { nums.getInt(it) },
                title = h.getString("title"),
                text = h.getString("text"),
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
        return HadithData(list, o.getString("source"), o.getString("sourceUrl"), o.getString("version"), o.getString("info"))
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
