package com.karim.hosoon

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
            QuranRepository.set(QuranRepository.parse(File("src/main/assets/surahs.tsv").readText(), File("src/main/assets/quran.tsv").readText()))
        }
        val app = HosoonApp.instance
        app.settings.update { it.copy(onboarded = true, sheikhName = "أحمد") }
        val juz30 = QuranRepository.data.value!!.pagesOfJuz(30)
        Actions.setMemorized(juz30, true, day = 0L)
        app.db.sessions().upsert(SheikhSession(day = today() - 2, sheikh = "أحمد", newFrom = 590, newTo = 591, reviewFrom = 582, reviewTo = 589,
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
        waitText("الحصن ٥: الحفظ الجديد")
        shot("02_home")
        repeat(3) { rule.onRoot().performTouchInput { swipeUp() } }
        shot("03_home_scrolled")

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
        rule.onNodeWithText("كمّل الآية").performClick()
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

    @Test fun otherScreens() {
        seed()
        launch()
        waitText("الحصن ٥: الحفظ الجديد")
        rule.onNodeWithText("سجّل").performClick()
        shot("13_record")
        back()
        rule.onNodeWithText("الحصون").performClick()
        rule.onNodeWithText("الحصن ٥: الحفظ الجديد").assertExists()
    }
}
