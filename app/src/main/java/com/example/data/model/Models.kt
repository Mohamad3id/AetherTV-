package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MediaType {
    MOVIE,
    SERIES,
    LIVE
}

enum class ServerType {
    XTREAM,
    M3U,
    MAC_DEVICE,
    CUSTOM_API
}

enum class BufferProfile {
    LOW_LATENCY,
    BALANCED,
    STABILITY_MAX
}

@Entity(tableName = "servers")
data class ServerProfile(
    @PrimaryKey val id: String,
    val name: String,
    val type: ServerType,
    val baseUrl: String,
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val adminApiUrl: String = "",
    val isActive: Boolean = false,
    val status: String = "Active",
    val expiryDate: Long? = null,
    val activeConnections: Int = 0,
    val maxConnections: Int = 1,
    val timezone: String = "",
    val totalMovies: Int = 0,
    val totalSeries: Int = 0,
    val totalLive: Int = 0,
    val lastSyncedAt: Long = 0L
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["serverId", "mediaType"]),
        Index(value = ["orderIndex"])
    ]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val mediaType: MediaType,
    val name: String,
    val orderIndex: Int = 0
)

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["serverId", "mediaType"]),
        Index(value = ["category"]),
        Index(value = ["title"]),
        Index(value = ["addedAt"]),
        Index(value = ["serverOrderIndex"]),
        Index(value = ["isFavorite"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val streamId: String,
    val mediaType: MediaType,
    val title: String,
    val originalTitle: String = "",
    val synopsis: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val localDrawableRes: String? = null,
    val streamUrl: String,
    val category: String = "General",
    val rating: Float = 0f,
    val year: Int = 2026,
    val durationMinutes: Int = 0,
    val qualityBadge: String = "4K HDR",
    val audioLanguages: String = "ar,en",
    val subtitleLanguages: String = "ar,en,fr",
    val containerExt: String = "m3u8",
    val isFavorite: Boolean = false,
    val isSampleStream: Boolean = false,
    val isNew: Boolean = false,
    val epgNow: String = "",
    val epgNext: String = "",
    val serverOrderIndex: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val mediaId: String,
    val title: String,
    val mediaType: MediaType,
    val posterUrl: String = "",
    val localDrawableRes: String? = null,
    val streamUrl: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 1L,
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val episodeTitle: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Entity(tableName = "episodes")
data class EpisodeEntity(
    @PrimaryKey val id: String,
    val seriesId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String = "",
    val streamUrl: String,
    val durationMinutes: Int = 45,
    val posterUrl: String = ""
)

data class UserProfile(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val isKids: Boolean = false,
    val accentColorHex: Long = 0xFFE63946
)

data class AppUpdateRelease(
    val versionName: String,
    val versionCode: Int,
    val channel: String = "stable",
    val releaseDate: String,
    val notesAr: String,
    val notesEn: String,
    val downloadUrl: String,
    val sizeMb: Float = 24.5f,
    val isRollbackTarget: Boolean = false,
    val isCurrent: Boolean = false
)

data class UpdateState(
    val currentVersionName: String = "1.0.0",
    val currentVersionCode: Int = 1,
    val isChecking: Boolean = false,
    val lastCheckedAt: Long = 0L,
    val latestRelease: AppUpdateRelease? = null,
    val releaseHistory: List<AppUpdateRelease> = emptyList(),
    val statusMessageAr: String = "أنت تستخدم أحدث إصدار متاح",
    val statusMessageEn: String = "You are on the latest available version",
    val hasUpdateAvailable: Boolean = false,
    val errorMessage: String? = null
)

data class AppPreferences(
    val language: String = "ar",
    val activeProfileId: String = "main",
    val autoPlayNext: Boolean = true,
    val autoPlayPreviews: Boolean = true,
    val defaultQuality: String = "AUTO",
    val subtitleLanguage: String = "ar",
    val audioLanguage: String = "ar",
    val subtitleSizeSp: Float = 18f,
    val bufferProfile: BufferProfile = BufferProfile.STABILITY_MAX,
    val screensaverEnabled: Boolean = true,
    val screensaverTimeoutSec: Int = 120,
    val notificationsEnabled: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val autoDownloadMetadata: Boolean = true,
    val updateChannel: String = "stable",
    val renderPanelUrl: String = "",
    val appBrandName: String = "AetherTV"
)

data class SyncState(
    val isSyncing: Boolean = false,
    val progressMessage: String = "",
    val syncedCount: Int = 0,
    val lastError: String? = null
)
