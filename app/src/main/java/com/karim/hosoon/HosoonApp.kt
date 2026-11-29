package com.karim.hosoon

import android.app.Application
import com.karim.hosoon.data.AppDatabase
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.data.SettingsRepo
import com.karim.hosoon.reminders.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class HosoonApp : Application() {
    lateinit var db: AppDatabase
        private set
    lateinit var settings: SettingsRepo
        private set
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        instance = this
        db = AppDatabase.create(this)
        settings = SettingsRepo(this)
        scope.launch { QuranRepository.load(this@HosoonApp) }
        scope.launch { com.karim.hosoon.data.HadithRepository.load(this@HosoonApp) }
        Reminders.createChannels(this)
        Reminders.schedule(this, settings.value)
    }

    companion object {
        lateinit var instance: HosoonApp
            private set
    }
}

fun today(): Long = LocalDate.now().toEpochDay()
