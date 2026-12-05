package com.inventtrack

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

class InventTrackTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader?,
        className: String?,
        context: Context?
    ): Application {
        return super.newApplication(cl, TestInventTrackApplication::class.java.name, context)
    }
}
