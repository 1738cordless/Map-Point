package com.cordless.mappoint

import android.app.Application
import com.cordless.mappoint.data.repository.MapPreferencesRepository
import com.cordless.mappoint.data.updater.AppUpdater
import com.cordless.mappoint.platform.AndroidPlatformContext

class MapPointApplication : Application() {
    lateinit var preferencesRepository: MapPreferencesRepository
        private set

    lateinit var appUpdater: AppUpdater
        private set

    override fun onCreate() {
        super.onCreate()
        AndroidPlatformContext.init(this)
        preferencesRepository = MapPreferencesRepository(this)
        appUpdater = AppUpdater(this)
    }
}
