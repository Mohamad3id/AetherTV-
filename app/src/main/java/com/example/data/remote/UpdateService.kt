package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.AppUpdateRelease
import com.example.data.model.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches app update manifest and release history (including rollback targets)
 * from the configured Render Admin Panel URL (/api/updates/manifest).
 * Uses compliant zero-permission Intent.ACTION_VIEW download links (no REQUEST_INSTALL_PACKAGES).
 */
class UpdateService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    fun baselineHistory(): List<AppUpdateRelease> = listOf(
        AppUpdateRelease(
            versionName = BuildConfig.VERSION_NAME.ifBlank { "1.0.0" },
            versionCode = BuildConfig.VERSION_CODE.coerceAtLeast(1),
            channel = "stable",
            releaseDate = "2026-12-24",
            notesAr = "الإصدار الأساسي: واجهة سينمائية متكاملة، دعم Xtream وM3U، مشغل Media3 فائق الثبات، شاشة توقف لأحدث الإضافات، ولوحة تحكم Render.",
            notesEn = "Initial release: Cinematic UI, Xtream & M3U engine, high-stability Media3 player, ambient screensaver, and Render admin dashboard.",
            downloadUrl = "",
            sizeMb = 22.4f,
            isRollbackTarget = false,
            isCurrent = true
        )
    )

    suspend fun checkForUpdates(renderPanelUrl: String, channel: String): UpdateState =
        withContext(Dispatchers.IO) {
            val currentName = BuildConfig.VERSION_NAME.ifBlank { "1.0.0" }
            val currentCode = BuildConfig.VERSION_CODE.coerceAtLeast(1)
            val cleanBase = renderPanelUrl.trim().trimEnd('/')

            if (cleanBase.isBlank()) {
                return@withContext UpdateState(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode,
                    isChecking = false,
                    lastCheckedAt = System.currentTimeMillis(),
                    releaseHistory = baselineHistory(),
                    statusMessageAr = "اربط رابط لوحة Render في الإعدادات لفحص التحديثات وسجل الإصدارات",
                    statusMessageEn = "Connect your Render Admin Panel URL to check live updates and rollback history",
                    hasUpdateAvailable = false
                )
            }

            try {
                val manifestUrl = if (cleanBase.endsWith(".json")) {
                    cleanBase
                } else {
                    "$cleanBase/api/updates/manifest?channel=$channel"
                }
                val request = Request.Builder()
                    .url(manifestUrl)
                    .header("User-Agent", "AetherTV/$currentName")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body?.string() ?: throw IllegalStateException("Empty manifest")
                    val root = JSONObject(body)
                    val releasesArr = root.optJSONArray("releases")
                    val parsedHistory = mutableListOf<AppUpdateRelease>()

                    if (releasesArr != null) {
                        for (i in 0 until releasesArr.length()) {
                            val obj = releasesArr.optJSONObject(i) ?: continue
                            val vCode = obj.optInt("versionCode", 1)
                            parsedHistory.add(
                                AppUpdateRelease(
                                    versionName = obj.optString("versionName", "1.0.0"),
                                    versionCode = vCode,
                                    channel = obj.optString("channel", "stable"),
                                    releaseDate = obj.optString("releaseDate", ""),
                                    notesAr = obj.optString("notesAr", ""),
                                    notesEn = obj.optString("notesEn", ""),
                                    downloadUrl = obj.optString("downloadUrl", ""),
                                    sizeMb = obj.optDouble("sizeMb", 22.0).toFloat(),
                                    isRollbackTarget = vCode < currentCode,
                                    isCurrent = vCode == currentCode
                                )
                            )
                        }
                    }

                    val sorted = parsedHistory.sortedByDescending { it.versionCode }
                        .ifEmpty { baselineHistory() }
                    val latest = sorted.firstOrNull { it.channel == channel || channel == "beta" } ?: sorted.firstOrNull()
                    val hasUpdate = latest != null && latest.versionCode > currentCode

                    UpdateState(
                        currentVersionName = currentName,
                        currentVersionCode = currentCode,
                        isChecking = false,
                        lastCheckedAt = System.currentTimeMillis(),
                        latestRelease = latest,
                        releaseHistory = sorted,
                        hasUpdateAvailable = hasUpdate,
                        statusMessageAr = if (hasUpdate) {
                            "يتوفر إصدار جديد ${latest?.versionName}"
                        } else {
                            "أنت تستخدم أحدث إصدار ($currentName)"
                        },
                        statusMessageEn = if (hasUpdate) {
                            "New version ${latest?.versionName} is available"
                        } else {
                            "You are on the latest version ($currentName)"
                        }
                    )
                }
            } catch (e: Exception) {
                UpdateState(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode,
                    isChecking = false,
                    lastCheckedAt = System.currentTimeMillis(),
                    releaseHistory = baselineHistory(),
                    hasUpdateAvailable = false,
                    statusMessageAr = "تعذر الاتصال بخادم التحديثات: ${e.message}",
                    statusMessageEn = "Unable to reach update server: ${e.message}",
                    errorMessage = e.message
                )
            }
        }
}
