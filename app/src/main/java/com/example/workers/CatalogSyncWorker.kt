package com.example.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.AetherTvApp
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class CatalogSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AetherTvApp ?: return Result.success()
        val prefs = app.container.preferencesRepository.preferencesFlow.first()

        // 1. Check active server for new content
        val servers = app.container.mediaRepository.servers.first()
        val active = servers.firstOrNull { it.isActive }
        if (active != null && active.id != "sample_showcase") {
            val result = app.container.mediaRepository.syncServer(active)
            result.onSuccess { count ->
                if (prefs.notificationsEnabled && count > 0) {
                    NotificationHelper.showContentNotification(
                        applicationContext,
                        title = if (prefs.language == "ar") "تم تحديث المكتبة" else "Library Updated",
                        message = if (prefs.language == "ar") {
                            "تمت مزامنة $count عنصر من ${active.name}"
                        } else {
                            "Synced $count items from ${active.name}"
                        }
                    )
                }
            }
        }

        // 2. Check Render update manifest if enabled
        if (prefs.autoCheckUpdates && prefs.renderPanelUrl.isNotBlank()) {
            val update = app.container.updateService.checkForUpdates(
                prefs.renderPanelUrl,
                prefs.updateChannel
            )
            app.container.preferencesRepository.setLastUpdateCheck(System.currentTimeMillis())
            if (update.hasUpdateAvailable && prefs.notificationsEnabled) {
                val ver = update.latestRelease?.versionName.orEmpty()
                NotificationHelper.showUpdateNotification(
                    applicationContext,
                    title = if (prefs.language == "ar") "تحديث جديد متوفر ($ver)" else "New Update Available ($ver)",
                    message = if (prefs.language == "ar") {
                        "افتح مركز التحديثات للاطلاع على المزايا الجديدة أو التبديل بين الإصدارات"
                    } else {
                        "Open Update Center to review release notes or rollback history"
                    }
                )
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "aethertv_periodic_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<CatalogSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
