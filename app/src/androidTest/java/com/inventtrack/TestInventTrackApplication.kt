package com.inventtrack

import com.inventtrack.di.AppContainer
import com.inventtrack.di.FakeAppContainer

class TestInventTrackApplication : InventTrackApplication() {
    override fun createContainer(): AppContainer = FakeAppContainer(this)

    fun resetContainer() {
        container = createContainer()
    }
}
