package com.karim.hosoon

import android.app.Activity
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import com.karim.hosoon.data.Actions
import com.karim.hosoon.data.HadithRepository
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.player.PlayerBus
import com.karim.hosoon.player.PlayerState
import com.karim.hosoon.player.RepeatRequest
import com.karim.hosoon.widget.HosoonWidget
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class FollowWidgetNightTest {
    @get:Rule val rule = createEmptyComposeRule()

    private fun seed(nightMode: Int, lastPage: Int) = runBlocking {
        if (QuranRepository.data.value == null) QuranRepository.set(
            QuranRepository.parse(File("src/main/assets/surahs.tsv").readText(), File("src/main/assets/quran.tsv").readText(), File("src/main/assets/layout.tsv").readText())
        )
        if (HadithRepository.data.value == null) HadithRepository.set(HadithRepository.parse(File("src/main/assets/hadith.json").readText()))
        val app = HosoonApp.instance
        app.settings.update {
            it.copy(onboarded = true, userName = "يوسف", lastPage = lastPage, mushafNightMode = nightMode,
                sheikhDays = setOf(com.karim.hosoon.plan.dayOfWeek(today() + 1)),
                seenBadges = com.karim.hosoon.motivation.BADGES.map { b -> b.id }.toSet())
        }
        Actions.setMemorized(QuranRepository.data.value!!.pagesOfJuz(30), true, day = 0L)
        for (i in 1..4) app.db.dayLog().upsert(com.karim.hosoon.data.DayLog(today() - i, reading = true, nearReview = true))
        Actions.updateDay { it.copy(reading = true, nearReview = true, newMemo = true) }
    }

    private fun waitText(t: String) = rule.waitUntil(15_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun mushafNightWithFollowAlong() {
        seed(nightMode = 2, lastPage = 3)
        val q = QuranRepository.data.value!!
        // Simulate the reciter on 2:10 (page 3): the page highlights it and shows the mini player.
        val cur = q.ayah(2, 10).index
        PlayerBus._state.value = PlayerState(
            running = true, request = RepeatRequest(cur, cur + 20, "Husary_Muallim_128kbps", 1, 1, 0, 1f),
            current = cur, eachCount = 1, rangeCount = 1,
        )
        ActivityScenario.launch(MainActivity::class.java)
        waitText("ورد النهارده")
        rule.onNodeWithText("المصحف").performClick()
        waitText("الصفحة بتقلب مع القارئ")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/22_mushaf_night_follow.png")
        // The reciter moves to page 4 (2:17): the mushaf turns the page by itself.
        val next = q.ayah(2, 17).index
        PlayerBus._state.value = PlayerBus._state.value.copy(current = next)
        rule.mainClock.advanceTimeBy(2000)
        waitText("صفحة ٤")
        rule.onRoot().captureRoboImage("build/screens/23_mushaf_follow_turned.png")
        PlayerBus._state.value = PlayerState()
    }

    @Test fun widget() {
        seed(nightMode = 0, lastPage = 1)
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val views = runBlocking { HosoonWidget.buildViews(activity) }
        val frame = FrameLayout(activity)
        val v: View = views.apply(activity, frame)
        val d = activity.resources.displayMetrics.density
        frame.addView(v, FrameLayout.LayoutParams((340 * d).toInt(), (150 * d).toInt()))
        activity.setContentView(frame)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val texts = mutableListOf<String>()
        fun walk(x: View) { if (x is android.widget.TextView) texts += x.text.toString(); if (x is android.view.ViewGroup) for (i in 0 until x.childCount) walk(x.getChildAt(i)) }
        walk(v)
        assertTrue(texts.toString(), texts.any { "من ٥ حصون" in it } && texts.any { "بكرة الحلقة" in it } && texts.any { "الجديد" in it })
        v.captureRoboImage("build/screens/24_widget.png")
    }
}
