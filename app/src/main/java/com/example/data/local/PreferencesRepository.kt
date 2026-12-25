package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.BufferProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aethertv_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val AUTO_PLAY_PREVIEWS = booleanPreferencesKey("auto_play_previews")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val SUBTITLE_LANGUAGE = stringPreferencesKey("subtitle_language")
        val AUDIO_LANGUAGE = stringPreferencesKey("audio_language")
        val SUBTITLE_SIZE_SP = floatPreferencesKey("subtitle_size_sp")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val SCREENSAVER_ENABLED = booleanPreferencesKey("screensaver_enabled")
        val SCREENSAVER_TIMEOUT = intPreferencesKey("screensaver_timeout_sec")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_DOWNLOAD_METADATA = booleanPreferencesKey("auto_download_metadata")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val RENDER_PANEL_URL = stringPreferencesKey("render_panel_url")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
        val APP_BRAND_NAME = stringPreferencesKey("app_brand_name")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            language = prefs[Keys.LANGUAGE] ?: "ar",
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "main",
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            autoPlayPreviews = prefs[Keys.AUTO_PLAY_PREVIEWS] ?: true,
            defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "AUTO",
            subtitleLanguage = prefs[Keys.SUBTITLE_LANGUAGE] ?: "ar",
            audioLanguage = prefs[Keys.AUDIO_LANGUAGE] ?: "ar",
            subtitleSizeSp = prefs[Keys.SUBTITLE_SIZE_SP] ?: 18f,
            bufferProfile = runCatching {
                BufferProfile.valueOf(prefs[Keys.BUFFER_PROFILE] ?: BufferProfile.STABILITY_MAX.name)
            }.getOrDefault(BufferProfile.STABILITY_MAX),
            screensaverEnabled = prefs[Keys.SCREENSAVER_ENABLED] ?: true,
            screensaverTimeoutSec = prefs[Keys.SCREENSAVER_TIMEOUT] ?: 120,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoDownloadMetadata = prefs[Keys.AUTO_DOWNLOAD_METADATA] ?: true,
            updateChannel = prefs[Keys.UPDATE_CHANNEL] ?: "stable",
            renderPanelUrl = prefs[Keys.RENDER_PANEL_URL] ?: "",
            appBrandName = prefs[Keys.APP_BRAND_NAME] ?: "AetherTV"
        )
    }

    suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        context.dataStore.edit { prefs ->
            val current = AppPreferences(
                language = prefs[Keys.LANGUAGE] ?: "ar",
                activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "main",
                autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
                autoPlayPreviews = prefs[Keys.AUTO_PLAY_PREVIEWS] ?: true,
                defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "AUTO",
                subtitleLanguage = prefs[Keys.SUBTITLE_LANGUAGE] ?: "ar",
                audioLanguage = prefs[Keys.AUDIO_LANGUAGE] ?: "ar",
                subtitleSizeSp = prefs[Keys.SUBTITLE_SIZE_SP] ?: 18f,
                bufferProfile = runCatching {
                    BufferProfile.valueOf(prefs[Keys.BUFFER_PROFILE] ?: BufferProfile.STABILITY_MAX.name)
                }.getOrDefault(BufferProfile.STABILITY_MAX),
                screensaverEnabled = prefs[Keys.SCREENSAVER_ENABLED] ?: true,
                screensaverTimeoutSec = prefs[Keys.SCREENSAVER_TIMEOUT] ?: 120,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
                autoDownloadMetadata = prefs[Keys.AUTO_DOWNLOAD_METADATA] ?: true,
                updateChannel = prefs[Keys.UPDATE_CHANNEL] ?: "stable",
                renderPanelUrl = prefs[Keys.RENDER_PANEL_URL] ?: "",
                appBrandName = prefs[Keys.APP_BRAND_NAME] ?: "AetherTV"
            )
            val updated = transform(current)
            prefs[Keys.LANGUAGE] = updated.language
            prefs[Keys.ACTIVE_PROFILE_ID] = updated.activeProfileId
            prefs[Keys.AUTO_PLAY_NEXT] = updated.autoPlayNext
            prefs[Keys.AUTO_PLAY_PREVIEWS] = updated.autoPlayPreviews
            prefs[Keys.DEFAULT_QUALITY] = updated.defaultQuality
            prefs[Keys.SUBTITLE_LANGUAGE] = updated.subtitleLanguage
            prefs[Keys.AUDIO_LANGUAGE] = updated.audioLanguage
            prefs[Keys.SUBTITLE_SIZE_SP] = updated.subtitleSizeSp
            prefs[Keys.BUFFER_PROFILE] = updated.bufferProfile.name
            prefs[Keys.SCREENSAVER_ENABLED] = updated.screensaverEnabled
            prefs[Keys.SCREENSAVER_TIMEOUT] = updated.screensaverTimeoutSec
            prefs[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
            prefs[Keys.AUTO_CHECK_UPDATES] = updated.autoCheckUpdates
            prefs[Keys.AUTO_DOWNLOAD_METADATA] = updated.autoDownloadMetadata
            prefs[Keys.UPDATE_CHANNEL] = updated.updateChannel
            prefs[Keys.RENDER_PANEL_URL] = updated.renderPanelUrl
            prefs[Keys.APP_BRAND_NAME] = updated.appBrandName
        }
    }

    suspend fun setLastUpdateCheck(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK] = timestamp }
    }
}
