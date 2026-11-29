package com.karim.hosoon

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import com.github.takahirom.roborazzi.captureRoboImage
import com.karim.hosoon.data.Actions
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.data.SheikhSession
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun launch() { scenario = ActivityScenario.launch(MainActivity::class.java) }
    private fun back() { scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }
    private fun waitText(t: String) = rule.waitUntil(15_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    private fun seed() = runBlocking {
        if (QuranRepository.data.value == null) {
            QuranRepository.set(QuranRepository.parse(File("src/main/assets/surahs.tsv").readText(), File("src/main/assets/quran.tsv").readText(), File("src/main/assets/layout.tsv").readText()))
        }
        if (com.karim.hosoon.data.HadithRepository.data.value == null) {
            com.karim.hosoon.data.HadithRepository.set(com.karim.hosoon.data.HadithRepository.parse(File("src/main/assets/hadith.json").readText()))
        }
        val app = HosoonApp.instance
        val t = today()
        app.settings.update {
            it.copy(
                onboarded = true, sheikhName = "أحمد", userName = "يوسف", lastPage = 3,
                sheikhDays = setOf(com.karim.hosoon.plan.dayOfWeek(t), com.karim.hosoon.plan.dayOfWeek(t + 3)),
                seenBadges = com.karim.hosoon.motivation.BADGES.map { b -> b.id }.toSet(),
            )
        }
        for (i in 1..6) app.db.dayLog().upsert(com.karim.hosoon.data.DayLog(t - i, reading = true, nearReview = true, newMemo = i % 2 == 0, farReview = i % 3 == 0, prepNightly = i < 4))
        val juz30 = QuranRepository.data.value!!.pagesOfJuz(30)
        Actions.setMemorized(juz30, true, day = 0L)
        app.db.sessions().upsert(SheikhSession(day = today() - 4, sheikh = "أحمد", newFrom = 590, newTo = 591, reviewFrom = 582, reviewTo = 589,
            grade = 1, mistakes = 2, hints = 3, notes = "ركّز على المدود", nextNewFrom = 592, nextNewTo = 593, nextReviewFrom = 582, nextReviewTo = 591, nextDay = today() + 5))
        app.db.mistakes().insert(Mistake(surah = 78, ayah = 3, page = 582, wordIndex = 1, type = 1, note = "", createdAt = 0))
        Actions.updateDay { it.copy(nearReview = true) }
    }

    @Test fun setupScreen() {
        launch()
        waitText("يلا نبدأ بإذن الله")
        shot("01_setup")
    }

    @Test fun walkThroughScreens() {
        seed()
        launch()
        waitText("حديث اليوم")
        rule.mainClock.advanceTimeBy(2000)
        shot("02_home")
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(2)
        shot("03_home_scrolled")
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(4)
        shot("03b_home_bottom")
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(0)

        rule.onNodeWithText("المصحف").performClick()
        waitText("الحزب")
        shot("04_mushaf")

        rule.onNodeWithText("التكرار").performClick()
        shot("05_player")

        rule.onNodeWithText("الحلقات").performClick()
        shot("06_sessions")
        rule.onNodeWithText("حلقة جديدة", useUnmergedTree = true).performClick()
        shot("07_session_edit")
        back()

        rule.onNodeWithText("اختبرني").performClick()
        shot("08_tests")
        rule.onNodeWithText("إيه الآية اللي بعدها؟").performClick()
        shot("09_quiz_next")
        back()
        waitText("هتختبر نفسك في إيه؟")
        rule.onNodeWithText("كمّل الآية").performClick()
        waitText("اظهر الإجابة")
        rule.onNodeWithText("اظهر الإجابة").performClick()
        shot("10_quiz_complete")
        back()
        rule.onNodeWithText("الإخفاء التدريجي").performClick()
        rule.onNodeWithText("أول حرف").performClick()
        shot("11_hide")
        back()
        rule.onNodeWithText("أخطائي").performScrollTo().performClick()
        shot("12_mistakes")
    }

    @Test fun motivation() {
        seed()
        runBlocking {
            HosoonApp.instance.settings.update { it.copy(seenBadges = emptySet()) }
        }
        launch()
        waitText("جديد")
        shot("14_new_badges")
        rule.onNodeWithText("كمّل").performClick()
        runBlocking { Actions.updateDay { it.copy(reading = true, prepNightly = true, nearReview = true, farReview = true, newMemo = true) } }
        waitText("الحمد لله")
        shot("15_celebration")
        rule.onNodeWithText("الحمد لله").performClick()
        rule.mainClock.advanceTimeBy(2000)
        shot("16_home_full")
        rule.onNodeWithContentDescription("إنجازاتي").performClick()
        waitText("الأوسمة")
        shot("17_achievements")
    }

    @Test fun hadithAndPlayer() {
        seed()
        launch()
        waitText("حديث اليوم")
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(1)
        shot("18_home_hadith")
        rule.onNodeWithText("احفظه").performClick()
        waitText("حديث للحفظ")
        shot("19_hadith")
        rule.onNodeWithText("أول حرف").performClick()
        rule.onNodeWithText("الفوائد").performClick()
        shot("20_hadith_hidden_benefits")
        back()
        rule.onNodeWithText("التكرار").performClick()
        waitText("كرر كل آية")
        shot("21_player_toggles")
    }

    @Test fun otherScreens() {
        seed()
        launch()
        waitText("حديث اليوم")
        rule.onNodeWithText("المصحف").performClick()
        waitText("الحزب")
        shot("04b_mushaf_p3")
        rule.onNodeWithContentDescription("المزيد").performClick()
        rule.onNodeWithText("سجّل تسميعك").performClick()
        waitText("سجّل تسميعك")
        shot("13_record")
        back()
        rule.onNodeWithText("الحصون").performClick()
        waitText("حديث اليوم")
    }
}
