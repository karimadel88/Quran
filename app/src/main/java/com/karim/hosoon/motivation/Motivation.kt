package com.karim.hosoon.motivation

import com.karim.hosoon.data.DayLog
import com.karim.hosoon.data.JUZ_COUNT
import com.karim.hosoon.data.MemorizedPage
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.SheikhSession
import com.karim.hosoon.plan.Planner

/** A daily reminder: either an ayah (text taken from the mushaf data) or a hadith. */
sealed class Reminder {
    data class AyahRef(val surah: Int, val ayah: Int, val note: String) : Reminder()
    data class Hadith(val text: String, val source: String, val note: String) : Reminder()
}

val DAILY_REMINDERS: List<Reminder> = listOf(
    Reminder.AyahRef(54, 17, "ربنا يسّر القرآن للحفظ، فخطوة صغيرة كل يوم كفاية."),
    Reminder.Hadith("خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ", "رواه البخاري", "كل صفحة بتحفظها بتقرّبك من الخيرية دي."),
    Reminder.AyahRef(29, 49, "القرآن بيتحفظ في الصدور، وصدرك واحد منهم بإذن الله."),
    Reminder.Hadith("أَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ", "متفق عليه", "الاستمرار أهم من الكمية. متكسرش السلسلة."),
    Reminder.Hadith("يُقَالُ لِصَاحِبِ الْقُرْآنِ: اقْرَأْ وَارْتَقِ وَرَتِّلْ كَمَا كُنْتَ تُرَتِّلُ فِي الدُّنْيَا، فَإِنَّ مَنْزِلَتَكَ عِنْدَ آخِرِ آيَةٍ تَقْرَؤُهَا", "رواه أبو داود والترمذي", "كل آية بتحفظها النهارده درجة."),
    Reminder.AyahRef(73, 4, "اقرأ على مهلك، والترتيل بيثبّت الحفظ."),
    Reminder.Hadith("تَعَاهَدُوا هَذَا الْقُرْآنَ، فَوَالَّذِي نَفْسُ مُحَمَّدٍ بِيَدِهِ لَهُوَ أَشَدُّ تَفَلُّتًا مِنَ الْإِبِلِ فِي عُقُلِهَا", "متفق عليه", "عشان كدا المراجعة أربع حصون من الخمسة."),
    Reminder.AyahRef(20, 114, "ادعي بآخرها قبل ما تبدأ الورد: رب زدني علمًا."),
    Reminder.Hadith("الْمَاهِرُ بِالْقُرْآنِ مَعَ السَّفَرَةِ الْكِرَامِ الْبَرَرَةِ، وَالَّذِي يَقْرَأُ الْقُرْآنَ وَيَتَتَعْتَعُ فِيهِ وَهُوَ عَلَيْهِ شَاقٌّ لَهُ أَجْرَانِ", "متفق عليه", "لو الحفظ صعب عليك النهارده، ليك أجرين."),
    Reminder.AyahRef(15, 9, "ربنا هو اللي حافظ كتابه، وإنت بتشارك في حفظه."),
    Reminder.Hadith("مَنْ قَرَأَ حَرْفًا مِنْ كِتَابِ اللَّهِ فَلَهُ بِهِ حَسَنَةٌ، وَالْحَسَنَةُ بِعَشْرِ أَمْثَالِهَا", "رواه الترمذي", "ورد التكرار النهارده فيه آلاف الحسنات."),
    Reminder.AyahRef(94, 6, "الصفحة اللي صعبة النهارده هتبقى سهلة بكرة."),
    Reminder.Hadith("اقْرَءُوا الْقُرْآنَ فَإِنَّهُ يَأْتِي يَوْمَ الْقِيَامَةِ شَفِيعًا لِأَصْحَابِهِ", "رواه مسلم", "اللي بتحفظه هيشفع لك."),
    Reminder.AyahRef(29, 69, "المجاهدة في الحفظ طريقها مفتوح."),
    Reminder.Hadith("إِنَّ اللَّهَ يَرْفَعُ بِهَذَا الْكِتَابِ أَقْوَامًا وَيَضَعُ بِهِ آخَرِينَ", "رواه مسلم", "خليك من اللي بيرتفعوا بيه."),
    Reminder.AyahRef(38, 29, "افهم معنى اللي بتحفظه، فالتدبر بيثبّت."),
    Reminder.Hadith("إِنَّ الَّذِي لَيْسَ فِي جَوْفِهِ شَيْءٌ مِنَ الْقُرْآنِ كَالْبَيْتِ الْخَرِبِ", "رواه الترمذي", "كل صفحة حجر في بيتك."),
    Reminder.AyahRef(17, 9, "القرآن بيهدي، فخليه رفيق يومك."),
)

fun reminderOfDay(day: Long): Reminder = DAILY_REMINDERS[(day % DAILY_REMINDERS.size).toInt()]

fun reminderText(q: QuranData, r: Reminder): Pair<String, String> = when (r) {
    is Reminder.AyahRef -> q.ayah(r.surah, r.ayah).let { it.text to "سورة ${q.surah(r.surah).name}" }
    is Reminder.Hadith -> r.text to r.source
}

/** Short encouragement shown after finishing a fortress. */
val FORTRESS_CHEERS = mapOf(
    1 to listOf("ودنك ولسانك اتعودوا على القرآن أكتر النهارده.", "حزب كامل، بارك الله فيك."),
    2 to listOf("التحضير نص الحفظ، بكرة هيبقى أسهل.", "جهزت أرضك قبل ما تبني."),
    3 to listOf("القريب ثابت، كمّل.", "المراجعة القريبة بتحمي الجديد."),
    4 to listOf("البعيد اتراجع، محفوظك القديم في أمان.", "أصعب حصن، وعدّيته."),
    5 to listOf("حجر جديد في القلعة.", "صفحة جديدة في صدرك، الحمد لله."),
)

val ALL_DONE_LINES = listOf(
    "القلعة كاملة النهارده. الخمس حصون اتبنوا.",
    "يوم كامل من غير ما تسيب حصن. ربنا يتقبل.",
    "أحب الأعمال إلى الله أدومها. بكرة نكمّل.",
)

data class Stats(
    val memorized: Int,
    val juzDone: Int,
    val streak: Int,
    val bestStreak: Int,
    val fullDays: Int,
    val activeDays: Int,
    val sessions: Int,
    val excellent: Int,
    val correctAnswers: Int,
    val fixedMistakes: Int,
    val hadiths: Int = 0,
)

fun computeStats(
    q: QuranData,
    memorized: List<MemorizedPage>,
    logs: List<DayLog>,
    sessions: List<SheikhSession>,
    mistakes: List<Mistake>,
    correctAnswers: Int,
    today: Long,
    hadiths: Int = 0,
): Stats {
    val set = memorized.map { it.page }.toSet()
    val juzDone = (1..JUZ_COUNT).count { j -> q.pagesOfJuz(j).all { it in set } }
    val attended = sessions.filter { it.attended }
    return Stats(
        memorized = set.size,
        juzDone = juzDone,
        streak = Planner.streak(logs, today),
        bestStreak = Planner.bestStreak(logs),
        fullDays = logs.count { it.doneCount >= 5 },
        activeDays = logs.count { it.active },
        sessions = attended.size,
        excellent = attended.count { it.grade == 0 },
        correctAnswers = correctAnswers,
        fixedMistakes = mistakes.count { it.resolved },
        hadiths = hadiths,
    )
}

enum class BadgeKind { PAGES, JUZ, STREAK, DAY, HALAQA, TEST, HADITH }

data class Badge(
    val id: String,
    val title: String,
    val desc: String,
    val kind: BadgeKind,
    val target: Int,
    val value: (Stats) -> Int,
) {
    fun earned(s: Stats) = value(s) >= target
    fun progress(s: Stats) = (value(s).toFloat() / target).coerceIn(0f, 1f)
}

val BADGES = listOf(
    Badge("page1", "أول حجر", "حفظت أول صفحة", BadgeKind.PAGES, 1) { it.memorized },
    Badge("page50", "سور القلعة", "٥٠ صفحة محفوظة", BadgeKind.PAGES, 50) { it.memorized },
    Badge("page100", "مئة صفحة", "١٠٠ صفحة محفوظة", BadgeKind.PAGES, 100) { it.memorized },
    Badge("page302", "نص المصحف", "٣٠٢ صفحة محفوظة", BadgeKind.PAGES, 302) { it.memorized },
    Badge("page604", "حافظ لكتاب الله", "المصحف كله", BadgeKind.PAGES, 604) { it.memorized },
    Badge("juz1", "أول جزء", "جزء كامل محفوظ", BadgeKind.JUZ, 1) { it.juzDone },
    Badge("juz5", "خمسة أجزاء", "خمس أجزاء كاملة", BadgeKind.JUZ, 5) { it.juzDone },
    Badge("juz10", "ثلث القرآن", "عشر أجزاء كاملة", BadgeKind.JUZ, 10) { it.juzDone },
    Badge("streak3", "بداية الطريق", "٣ أيام ورا بعض", BadgeKind.STREAK, 3) { it.bestStreak },
    Badge("streak7", "أسبوع كامل", "٧ أيام ورا بعض", BadgeKind.STREAK, 7) { it.bestStreak },
    Badge("streak30", "شهر من غير انقطاع", "٣٠ يوم ورا بعض", BadgeKind.STREAK, 30) { it.bestStreak },
    Badge("streak100", "المداومة", "١٠٠ يوم ورا بعض", BadgeKind.STREAK, 100) { it.bestStreak },
    Badge("full1", "القلعة الكاملة", "خلصت الخمس حصون في يوم", BadgeKind.DAY, 1) { it.fullDays },
    Badge("full10", "عشر قلاع", "١٠ أيام كاملة", BadgeKind.DAY, 10) { it.fullDays },
    Badge("halaqa1", "أول حلقة", "سجّلت أول حلقة مع الشيخ", BadgeKind.HALAQA, 1) { it.sessions },
    Badge("halaqa10", "ملازم الحلقة", "١٠ حلقات", BadgeKind.HALAQA, 10) { it.sessions },
    Badge("excellent5", "ممتاز × ٥", "خمس حلقات بتقدير ممتاز", BadgeKind.HALAQA, 5) { it.excellent },
    Badge("test50", "مختبر نفسه", "٥٠ إجابة صح في الاختبارات", BadgeKind.TEST, 50) { it.correctAnswers },
    Badge("hadith1", "أول حديث", "حفظت أول حديث من البخاري", BadgeKind.HADITH, 1) { it.hadiths },
    Badge("hadith40", "أربعون حديثًا", "٤٠ حديث محفوظ", BadgeKind.HADITH, 40) { it.hadiths },
    Badge("hadith100", "مئة حديث", "١٠٠ حديث محفوظ", BadgeKind.HADITH, 100) { it.hadiths },
    Badge("fix10", "صلّحت أخطائي", "عشر أخطاء اتصلحت", BadgeKind.TEST, 10) { it.fixedMistakes },
)
