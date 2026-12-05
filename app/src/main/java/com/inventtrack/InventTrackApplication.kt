package com.inventtrack

import android.app.Application
import android.os.StrictMode
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.inventtrack.di.AppContainer
import com.inventtrack.di.DefaultAppContainer
import com.inventtrack.di.FakeAppContainer
import com.inventtrack.worker.AlertsWorker
import java.util.concurrent.TimeUnit

open class InventTrackApplication : Application() {
    lateinit var container: AppContainer
        protected set

    protected open fun createContainer(): AppContainer =
        if (BuildConfig.USE_FAKE_DATA) FakeAppContainer(this) else DefaultAppContainer(this)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectNetwork()
                    .detectDiskReads()
                    .penaltyLog()
                    .build()
            )
        }
        container = createContainer()

        val alertsWorkRequest = PeriodicWorkRequestBuilder<AlertsWorker>(12, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "InventTrackAlertsWorker",
            ExistingPeriodicWorkPolicy.KEEP,
            alertsWorkRequest
        )
    }
}
