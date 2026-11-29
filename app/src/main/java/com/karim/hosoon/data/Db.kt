package com.karim.hosoon.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "memorized")
data class MemorizedPage(
    @PrimaryKey val page: Int,
    val memorizedAt: Long,
    /** Epoch day the page was marked memorized. */
    val day: Long,
)

/** Checklist of the five fortresses for one day. */
@Entity(tableName = "day_log")
data class DayLog(
    @PrimaryKey val day: Long,
    val reading: Boolean = false,
    val prepWeekly: Boolean = false,
    val prepNightly: Boolean = false,
    val nearReview: Boolean = false,
    val farReview: Boolean = false,
    val newMemo: Boolean = false,
) {
    val doneCount: Int get() = listOf(reading, prepNightly, nearReview, farReview, newMemo).count { it }
    val active: Boolean get() = nearReview || farReview || newMemo || reading
}

@Entity(tableName = "sessions")
data class SheikhSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val sheikh: String,
    val attended: Boolean = true,
    val newFrom: Int? = null,
    val newTo: Int? = null,
    val reviewFrom: Int? = null,
    val reviewTo: Int? = null,
    /** 0 ممتاز .. 4 إعادة */
    val grade: Int = 0,
    val mistakes: Int = 0,
    val hints: Int = 0,
    val notes: String = "",
    val nextNewFrom: Int? = null,
    val nextNewTo: Int? = null,
    val nextReviewFrom: Int? = null,
    val nextReviewTo: Int? = null,
    val nextDay: Long? = null,
)

@Entity(tableName = "mistakes", indices = [Index("page")])
data class Mistake(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    /** Word index in the ayah, or -1 for the whole ayah. */
    val wordIndex: Int,
    /** See [MISTAKE_TYPES]. */
    val type: Int,
    val note: String,
    val createdAt: Long,
    val resolved: Boolean = false,
)

val MISTAKE_TYPES = listOf("نسيان", "خطأ في الحفظ", "تشكيل", "تجويد", "متشابه")
val GRADES = listOf("ممتاز", "جيد جدًا", "جيد", "مقبول", "إعادة")

@Entity(tableName = "test_results", indices = [Index("at")])
data class TestResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val kind: Int,
    val page: Int,
    val surah: Int,
    val ayah: Int,
    val correct: Boolean,
)

@Entity(tableName = "hadith_memorized")
data class MemorizedHadith(
    @PrimaryKey val id: String,
    /** Position in the memorization order. */
    val position: Int,
    val day: Long,
    val memorizedAt: Long,
)

@Dao
interface HadithDao {
    @Query("SELECT * FROM hadith_memorized ORDER BY position")
    fun observeAll(): Flow<List<MemorizedHadith>>

    @Upsert
    suspend fun upsert(h: MemorizedHadith)

    @Query("DELETE FROM hadith_memorized WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface MemorizedDao {
    @Query("SELECT * FROM memorized")
    fun observeAll(): Flow<List<MemorizedPage>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(pages: List<MemorizedPage>)

    @Query("DELETE FROM memorized WHERE page IN (:pages)")
    suspend fun deletePages(pages: List<Int>)
}

@Dao
interface DayLogDao {
    @Query("SELECT * FROM day_log WHERE day = :day")
    fun observe(day: Long): Flow<DayLog?>

    @Query("SELECT * FROM day_log WHERE day = :day")
    suspend fun get(day: Long): DayLog?

    @Query("SELECT * FROM day_log WHERE day >= :from ORDER BY day DESC")
    fun observeSince(from: Long): Flow<List<DayLog>>

    @Upsert
    suspend fun upsert(log: DayLog)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY day DESC, id DESC")
    fun observeAll(): Flow<List<SheikhSession>>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun get(id: Long): SheikhSession?

    @Upsert
    suspend fun upsert(s: SheikhSession): Long

    @Delete
    suspend fun delete(s: SheikhSession)
}

@Dao
interface MistakeDao {
    @Query("SELECT * FROM mistakes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Mistake>>

    @Insert
    suspend fun insert(m: Mistake): Long

    @Upsert
    suspend fun upsert(m: Mistake)

    @Delete
    suspend fun delete(m: Mistake)
}

@Dao
interface TestDao {
    @Insert
    suspend fun insertAll(r: List<TestResult>)

    @Query("SELECT COUNT(*) FROM test_results WHERE correct = 1")
    fun observeCorrectCount(): Flow<Int>

    @Query("SELECT * FROM test_results WHERE at >= :since ORDER BY at DESC")
    fun observeSince(since: Long): Flow<List<TestResult>>
}

@Database(
    entities = [MemorizedPage::class, DayLog::class, SheikhSession::class, Mistake::class, TestResult::class, MemorizedHadith::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memorized(): MemorizedDao
    abstract fun dayLog(): DayLogDao
    abstract fun sessions(): SessionDao
    abstract fun mistakes(): MistakeDao
    abstract fun tests(): TestDao
    abstract fun hadiths(): HadithDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "hosoon.db").addMigrations(MIGRATION_1_2).build()

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `hadith_memorized` (`id` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                        "`day` INTEGER NOT NULL, `memorizedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }
    }
}
