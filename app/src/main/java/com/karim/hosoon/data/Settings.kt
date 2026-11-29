package com.karim.hosoon.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Settings(
    val onboarded: Boolean = false,
    /** 0 = من الفاتحة للناس، 1 = من جزء عم للبقرة (جزء جزء). */
    val direction: Int = 1,
    val newPagesPerDay: Int = 1,
    val nearCount: Int = 20,
    val farCycleDays: Int = 7,
    val readingHizbsPerDay: Int = 1,
    /** Next hizb (1..60) to read for the reading fortress. */
    val readingHizb: Int = 1,
    val readingAdvancedDay: Long = -1,
    val reciter: String = RECITERS.first().id,
    val sheikhName: String = "",
    /** Minutes after midnight, or -1 when off. */
    val morningReminder: Int = 6 * 60,
    val nightReminder: Int = 21 * 60 + 30,
    val repeatEach: Int = 5,
    val repeatRange: Int = 3,
    /** 0 بدون وقفة، 1 وقفة بطول الآية، 2 وقفة بضعف طول الآية */
    val pauseMode: Int = 1,
    val speed: Float = 1f,
    val fontSize: Int = 24,
    val lastPage: Int = 1,
    val userName: String = "",
    /** ISO days of week (1 = Monday … 7 = Sunday) the user recites to the sheikh. */
    val sheikhDays: Set<Int> = emptySet(),
    /** Split the sheikh's new-memorization assignment over the days before the next session. */
    val followAssignment: Boolean = true,
    /** "Don't break the streak" reminder time (minutes), or -1. */
    val streakReminder: Int = 20 * 60 + 30,
    val halaqaReminder: Boolean = true,
    val seenBadges: Set<String> = emptySet(),
    val celebratedDay: Long = -1,
    val hadithEnabled: Boolean = true,
    /** Mushaf colors: 0 تلقائي (بالليل أو لو الموبايل داكن)، 1 نهاري، 2 ليلي. */
    val mushafNightMode: Int = 0,
    /** 0 = صفحات المصحف (١٥ سطر)، 1 = نص متصل. */
    val mushafLayout: Int = 0,
)

class SettingsRepo(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(read())
    val flow: StateFlow<Settings> = _flow
    val value: Settings get() = _flow.value

    private fun read(): Settings {
        val d = Settings()
        return Settings(
            onboarded = prefs.getBoolean("onboarded", d.onboarded),
            direction = prefs.getInt("direction", d.direction),
            newPagesPerDay = prefs.getInt("newPagesPerDay", d.newPagesPerDay),
            nearCount = prefs.getInt("nearCount", d.nearCount),
            farCycleDays = prefs.getInt("farCycleDays", d.farCycleDays),
            readingHizbsPerDay = prefs.getInt("readingHizbsPerDay", d.readingHizbsPerDay),
            readingHizb = prefs.getInt("readingHizb", d.readingHizb),
            readingAdvancedDay = prefs.getLong("readingAdvancedDay", d.readingAdvancedDay),
            reciter = prefs.getString("reciter", d.reciter)!!.let { id -> if (RECITERS.any { it.id == id }) id else d.reciter },
            sheikhName = prefs.getString("sheikhName", d.sheikhName)!!,
            morningReminder = prefs.getInt("morningReminder", d.morningReminder),
            nightReminder = prefs.getInt("nightReminder", d.nightReminder),
            repeatEach = prefs.getInt("repeatEach", d.repeatEach),
            repeatRange = prefs.getInt("repeatRange", d.repeatRange),
            pauseMode = prefs.getInt("pauseMode", d.pauseMode),
            speed = prefs.getFloat("speed", d.speed),
            fontSize = prefs.getInt("fontSize", d.fontSize),
            lastPage = prefs.getInt("lastPage", d.lastPage),
            userName = prefs.getString("userName", d.userName)!!,
            sheikhDays = prefs.getString("sheikhDays", "")!!.split(',').mapNotNull { it.toIntOrNull() }.toSet(),
            followAssignment = prefs.getBoolean("followAssignment", d.followAssignment),
            streakReminder = prefs.getInt("streakReminder", d.streakReminder),
            halaqaReminder = prefs.getBoolean("halaqaReminder", d.halaqaReminder),
            seenBadges = prefs.getString("seenBadges", "")!!.split(',').filter { it.isNotBlank() }.toSet(),
            celebratedDay = prefs.getLong("celebratedDay", d.celebratedDay),
            hadithEnabled = prefs.getBoolean("hadithEnabled", d.hadithEnabled),
            mushafNightMode = prefs.getInt("mushafNightMode", d.mushafNightMode),
            mushafLayout = prefs.getInt("mushafLayout", d.mushafLayout),
        )
    }

    fun update(transform: (Settings) -> Settings) {
        val s = transform(_flow.value)
        prefs.edit()
            .putBoolean("onboarded", s.onboarded)
            .putInt("direction", s.direction)
            .putInt("newPagesPerDay", s.newPagesPerDay)
            .putInt("nearCount", s.nearCount)
            .putInt("farCycleDays", s.farCycleDays)
            .putInt("readingHizbsPerDay", s.readingHizbsPerDay)
            .putInt("readingHizb", s.readingHizb)
            .putLong("readingAdvancedDay", s.readingAdvancedDay)
            .putString("reciter", s.reciter)
            .putString("sheikhName", s.sheikhName)
            .putInt("morningReminder", s.morningReminder)
            .putInt("nightReminder", s.nightReminder)
            .putInt("repeatEach", s.repeatEach)
            .putInt("repeatRange", s.repeatRange)
            .putInt("pauseMode", s.pauseMode)
            .putFloat("speed", s.speed)
            .putInt("fontSize", s.fontSize)
            .putInt("lastPage", s.lastPage)
            .putString("userName", s.userName)
            .putString("sheikhDays", s.sheikhDays.sorted().joinToString(","))
            .putBoolean("followAssignment", s.followAssignment)
            .putInt("streakReminder", s.streakReminder)
            .putBoolean("halaqaReminder", s.halaqaReminder)
            .putString("seenBadges", s.seenBadges.joinToString(","))
            .putLong("celebratedDay", s.celebratedDay)
            .putBoolean("hadithEnabled", s.hadithEnabled)
            .putInt("mushafNightMode", s.mushafNightMode)
            .putInt("mushafLayout", s.mushafLayout)
            .apply()
        _flow.value = s
    }
}

data class Reciter(val id: String, val name: String)

/** Folder names on everyayah.com (one mp3 per ayah). */
val RECITERS = listOf(
    Reciter("Husary_Muallim_128kbps", "الحصري (المصحف المعلم)"),
    Reciter("Husary_128kbps", "محمود خليل الحصري"),
    Reciter("Minshawy_Murattal_128kbps", "محمد صديق المنشاوي"),
    Reciter("Minshawy_Teacher_128kbps", "المنشاوي (المصحف المعلم)"),
    Reciter("Abdul_Basit_Murattal_192kbps", "عبد الباسط عبد الصمد"),
    Reciter("Mohammad_al_Tablaway_128kbps", "محمد محمود الطبلاوي"),
    Reciter("Alafasy_128kbps", "مشاري العفاسي"),
    Reciter("Ayman_Sowaid_64kbps", "أيمن سويد"),
    Reciter("MaherAlMuaiqly128kbps", "ماهر المعيقلي"),
    Reciter("Abdurrahmaan_As-Sudais_192kbps", "عبد الرحمن السديس"),
    Reciter("Saood_ash-Shuraym_128kbps", "سعود الشريم"),
    Reciter("Muhammad_Ayyoub_128kbps", "محمد أيوب"),
    Reciter("Hudhaify_128kbps", "علي الحذيفي"),
    Reciter("Yasser_Ad-Dussary_128kbps", "ياسر الدوسري"),
)
