package com.karim.hosoon

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.ui.HosoonTheme
import com.karim.hosoon.ui.screens.PageContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h600dp-xhdpi", fontScale = 1.3f)
class SmallScreenMushafTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pages() {
        val q = QuranRepository.parse(File("src/main/assets/surahs.tsv").readText(), File("src/main/assets/quran.tsv").readText(), File("src/main/assets/layout.tsv").readText())
        var page by mutableIntStateOf(3)
        rule.setContent { HosoonTheme { PageContent(q, page, 24, Modifier.fillMaxSize()) } }
        for (p in listOf(3, 106, 262, 442, 586)) {
            page = p
            rule.waitForIdle()
            rule.onRoot().captureRoboImage("build/screens/small_$p.png")
        }
        // The continuous-text option.
        com.karim.hosoon.HosoonApp.instance.settings.update { it.copy(mushafLayout = 1) }
        page = 262
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/small_flowing_262.png")
        com.karim.hosoon.HosoonApp.instance.settings.update { it.copy(mushafLayout = 0) }
    }
}
