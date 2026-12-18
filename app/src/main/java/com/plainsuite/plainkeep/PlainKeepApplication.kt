package com.plainsuite.plainkeep

import android.app.Application
import com.plainsuite.plainkeep.di.AppContainer

class PlainKeepApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.autoLockManager.startObserving()
    }
}
