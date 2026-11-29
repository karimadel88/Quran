package com.karim.hosoon

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.karim.hosoon.data.AppDatabase
import com.karim.hosoon.data.HadithRepository
import com.karim.hosoon.data.MemorizedHadith
import com.karim.hosoon.ui.screens.todaysHadith
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationAndHadithTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test fun upgradeFromVersion1KeepsData() {
        val name = "migration-test.db"
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO memorized (page, memorizedAt, day) VALUES (582, 1, 0)")
            close()
        }
        helper.runMigrationsAndValidate(name, 2, true, AppDatabase.MIGRATION_1_2).close()
        val db = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_1_2).allowMainThreadQueries().build()
        runBlocking {
            assertEquals(listOf(582), db.memorized().observeAll().first().map { it.page })
            db.hadiths().upsert(MemorizedHadith("1", 0, 10, 0))
            assertEquals(1, db.hadiths().observeAll().first().size)
        }
        db.close()
    }

    @Test fun hadithsAreInBukhariOrderWithExplanations() {
        val d = HadithRepository.parse(File("src/main/assets/hadith.json").readText())
        assertTrue(d.hadiths.size > 400)
        assertEquals(1, d.hadiths.first().bukhari) // إنما الأعمال بالنيات
        assertTrue(d.hadiths.zipWithNext().all { (a, b) -> a.bukhari < b.bukhari })
        assertTrue(d.hadiths.all { it.text.isNotBlank() && it.explanation.isNotBlank() && "البخاري" in it.reference })
        assertEquals("1.8.0", d.version)
        // The text to memorize is Bukhari's own, starting from the companion.
        val h1 = d.hadiths.first()
        assertTrue(h1.text.startsWith("سَمِعْتُ عُمَرَ"))
        val bare = { t: String -> t.filter { it !in '\u064B'..'\u065F' && it != '\u0670' } }
        assertTrue("إنما الأعمال بالنيات" in bare(h1.text))
        assertTrue(bare(h1.isnad).startsWith("حدثنا الحميدي"))
        assertTrue(d.hadiths.all { it.bukhariText.isNotBlank() && it.text.isNotBlank() })
        // Corrected numbers: "لا يزني الزاني" is Bukhari 2475 (the encyclopedia cites 57).
        val zina = d.hadiths.first { it.bukhari == 2475 }
        assertEquals(listOf(57), zina.citedNums)
        assertEquals("search", zina.numberVerifiedBy)
        assertTrue("يَزْنِي" in zina.bukhariText)

        val (first, done) = todaysHadith(d, emptyList(), 100)
        assertEquals(0, first!!.order); assertTrue(!done)
        val memo = listOf(MemorizedHadith(d.hadiths[0].id, 0, 100, 0))
        assertEquals(0 to true, todaysHadith(d, memo, 100).let { it.first!!.order to it.second })
        assertEquals(1, todaysHadith(d, memo, 101).first!!.order)
    }
}
