package com.inventtrack

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.inventtrack.di.AppContainer
import com.inventtrack.di.DefaultAppContainer
import com.inventtrack.di.FakeAppContainer
import com.inventtrack.worker.AlertsWorker
import java.util.concurrent.TimeUnit

class InventTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = if (BuildConfig.USE_FAKE_DATA) FakeAppContainer(this) else DefaultAppContainer(this)
        
        val alertsWorkRequest = PeriodicWorkRequestBuilder<AlertsWorker>(12, TimeUnit.HOURS)
            .build()
            
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "InventTrackAlertsWorker",
            ExistingPeriodicWorkPolicy.KEEP,
            alertsWorkRequest
        )
    }
}
