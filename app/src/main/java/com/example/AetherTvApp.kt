package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.DeviceActivationService
import com.example.data.remote.UpdateService
import com.example.data.remote.WeatherService
import com.example.data.repository.MediaRepository
import com.example.workers.CatalogSyncWorker
import com.example.workers.NotificationHelper

class AppContainer(app: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(app) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(app) }
    val updateService: UpdateService by lazy { UpdateService() }
    val weatherService: WeatherService by lazy { WeatherService() }
    val deviceActivationService: DeviceActivationService by lazy { DeviceActivationService() }
    val mediaRepository: MediaRepository by lazy { MediaRepository(database.mediaDao()) }
}

class AetherTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        CatalogSyncWorker.schedule(this)
    }
}
