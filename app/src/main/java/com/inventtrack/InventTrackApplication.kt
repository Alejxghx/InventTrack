package com.inventtrack

import android.app.Application
import com.inventtrack.di.AppContainer
import com.inventtrack.di.DefaultAppContainer
import com.inventtrack.di.FakeAppContainer

class InventTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = if (BuildConfig.USE_FAKE_DATA) FakeAppContainer() else DefaultAppContainer()
    }
}
