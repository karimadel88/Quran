package com.karim.hosoon

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.github.takahirom.roborazzi.captureRoboImage
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.ui.HosoonTheme
import com.karim.hosoon.ui.screens.PageContent
import androidx.compose.foundation.layout.fillMaxSize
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
class MushafPagesTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pages() {
        val q = QuranRepository.parse(File("src/main/assets/surahs.tsv").readText(), File("src/main/assets/quran.tsv").readText(), File("src/main/assets/layout.tsv").readText())
        var page by androidx.compose.runtime.mutableIntStateOf(1)
        rule.setContent { HosoonTheme { PageContent(q, page, 24, androidx.compose.ui.Modifier.fillMaxSize()) } }
        for (p in listOf(1, 2, 3, 50, 586, 604)) {
            page = p
            rule.waitForIdle()
            rule.onRoot().captureRoboImage("build/screens/page_$p.png")
        }
    }
}

