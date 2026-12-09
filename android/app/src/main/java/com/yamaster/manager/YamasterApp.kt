package com.yamaster.manager

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.yamaster.manager.core.work.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Точка входа приложения: инициализация Hilt и WorkManager. */
@HiltAndroidApp
class YamasterApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Каналы уведомлений создаём заранее (Android 8+)
        NotificationHelper(this).createChannels()
    }
}
