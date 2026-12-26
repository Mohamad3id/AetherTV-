package com.example.data.repository

import android.net.Uri
import com.example.data.local.MediaDao
import com.example.data.model.CategoryEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.ServerProfile
import com.example.data.model.ServerType
import com.example.data.model.SyncState
import com.example.data.model.WatchHistoryEntity
import com.example.data.remote.M3uParser
import com.example.data.remote.XtreamApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

const val DEFAULT_XTREAM_SERVER_URL = "http://r9r.link:2082"

data class ServerAuthResult(
    val server: ServerProfile,
    val syncedCount: Int
)

class MediaRepository(
    private val dao: MediaDao,
    private val xtreamClient: XtreamApiClient = XtreamApiClient(),
    private val m3uParser: M3uParser = M3uParser()
) {
    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    val latestAdditions: Flow<List<MediaItemEntity>> = dao.observeLatestAdditions(24)
    val movies: Flow<List<MediaItemEntity>> = dao.observeByType(MediaType.MOVIE, 150)
    val series: Flow<List<MediaItemEntity>> = dao.observeByType(MediaType.SERIES, 150)
    val liveChannels: Flow<List<MediaItemEntity>> = dao.observeByType(MediaType.LIVE, 150)
    val favorites: Flow<List<MediaItemEntity>> = dao.observeFavorites()
    val watchHistory: Flow<List<WatchHistoryEntity>> = dao.observeWatchHistory()
    val servers: Flow<List<ServerProfile>> = dao.observeServers()

    fun observeEpisodes(seriesId: String): Flow<List<EpisodeEntity>> = dao.observeEpisodes(seriesId)
    fun observeOrderedCategories(type: MediaType?): Flow<List<CategoryEntity>> = dao.observeOrderedCategories(type)
    fun observeLiveChannelsFiltered(category: String, query: String, onlyFavorites: Boolean): Flow<List<MediaItemEntity>> =
        dao.observeLiveChannelsFiltered(category, query.trim(), onlyFavorites)
    fun observeCategories(type: MediaType?): Flow<List<String>> = dao.observeCategoriesFallback(type)

    fun searchCatalog(
        query: String,
        typeFilter: MediaType?,
        category: String,
        sortBy: String
    ): Flow<List<MediaItemEntity>> = dao.searchCatalog(query.trim(), typeFilter, category, sortBy)

    /**
     * Purges any legacy promotional/sample showcase content so the app strictly displays
     * data fetched from the user's connected server.
     */
    suspend fun purgeSampleShowcase() = withContext(Dispatchers.IO) {
        dao.deleteByServer("sample_showcase")
        dao.deleteServer("sample_showcase")
    }

    suspend fun toggleFavorite(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        dao.setFavorite(item.id, !item.isFavorite)
    }

    suspend fun saveWatchProgress(
        item: MediaItemEntity,
        positionMs: Long,
        durationMs: Long,
        season: Int = 1,
        episode: Int = 1,
        episodeTitle: String = ""
    ) = withContext(Dispatchers.IO) {
        if (item.mediaType == MediaType.LIVE) return@withContext
        dao.upsertWatchHistory(
            WatchHistoryEntity(
                mediaId = item.id,
                title = item.title,
                mediaType = item.mediaType,
                posterUrl = item.posterUrl,
                localDrawableRes = item.localDrawableRes,
                streamUrl = item.streamUrl,
                positionMs = positionMs,
                durationMs = durationMs.coerceAtLeast(1L),
                seasonNumber = season,
                episodeNumber = episode,
                episodeTitle = episodeTitle,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addAndSyncXtreamServer(
        name: String,
        baseUrl: String,
        username: String,
        password: String,
        adminApiUrl: String = ""
    ): Result<ServerAuthResult> = withContext(Dispatchers.IO) {
        val targetUrl = baseUrl.trim().ifBlank { DEFAULT_XTREAM_SERVER_URL }
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Authenticating with $targetUrl...")
        try {
            val info = xtreamClient.authenticate(targetUrl, username.trim(), password.trim())
            val resolvedName = name.trim()
                .ifBlank { info.serverName.trim() }
                .ifBlank { extractHostLabel(targetUrl) }

            val serverId = "xt_${UUID.nameUUIDFromBytes("$targetUrl|${username.trim()}".toByteArray())}"

            dao.deactivateAllServers()
            val server = ServerProfile(
                id = serverId,
                name = resolvedName,
                type = ServerType.XTREAM,
                baseUrl = targetUrl,
                username = username.trim(),
                password = password.trim(),
                adminApiUrl = adminApiUrl.trim(),
                isActive = true,
                status = info.status,
                expiryDate = info.expiryDateEpochSec?.times(1000L),
                activeConnections = info.activeConnections,
                maxConnections = info.maxConnections,
                timezone = info.timezone,
                lastSyncedAt = System.currentTimeMillis()
            )
            dao.upsertServer(server)

            val total = syncXtreamServerInternal(server)
            val refreshed = dao.getActiveServer() ?: server
            Result.success(ServerAuthResult(refreshed, total))
        } catch (e: Exception) {
            _syncState.value = SyncState(isSyncing = false, lastError = e.message ?: "Authentication failed")
            Result.failure(e)
        }
    }

    suspend fun addAndSyncM3uServer(
        name: String,
        m3uUrl: String,
        adminApiUrl: String = ""
    ): Result<ServerAuthResult> = withContext(Dispatchers.IO) {
        val cleanUrl = m3uUrl.trim()
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Downloading and indexing M3U playlist...")
        try {
            val resolvedName = name.trim().ifBlank { extractHostLabel(cleanUrl) }
            val serverId = "m3u_${UUID.nameUUIDFromBytes(cleanUrl.toByteArray())}"
            dao.deactivateAllServers()
            val server = ServerProfile(
                id = serverId,
                name = resolvedName,
                type = ServerType.M3U,
                baseUrl = cleanUrl,
                m3uUrl = cleanUrl,
                adminApiUrl = adminApiUrl.trim(),
                isActive = true,
                status = "Active",
                lastSyncedAt = System.currentTimeMillis()
            )
            dao.upsertServer(server)

            val total = syncM3uServerInternal(server)
            val refreshed = dao.getActiveServer() ?: server
            Result.success(ServerAuthResult(refreshed, total))
        } catch (e: Exception) {
            _syncState.value = SyncState(isSyncing = false, lastError = e.message ?: "M3U sync failed")
            Result.failure(e)
        }
    }

    suspend fun saveMacDeviceProfile(
        macAddress: String,
        deviceKey: String,
        panelUrl: String,
        displayName: String,
        serverUrl: String = DEFAULT_XTREAM_SERVER_URL
    ): ServerProfile = withContext(Dispatchers.IO) {
        val resolvedName = displayName.trim().ifBlank { extractHostLabel(serverUrl) }
        val serverId = "mac_${UUID.nameUUIDFromBytes("$macAddress|$deviceKey".toByteArray())}"
        dao.deactivateAllServers()
        val profile = ServerProfile(
            id = serverId,
            name = resolvedName,
            type = ServerType.MAC_DEVICE,
            baseUrl = serverUrl.trim().ifBlank { DEFAULT_XTREAM_SERVER_URL },
            username = macAddress,
            password = deviceKey,
            adminApiUrl = panelUrl.trim(),
            isActive = true,
            status = "Pending Panel",
            lastSyncedAt = System.currentTimeMillis()
        )
        dao.upsertServer(profile)
        profile
    }

    suspend fun syncServer(server: ServerProfile): Result<Int> = withContext(Dispatchers.IO) {
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing ${server.name}...")
        try {
            val count = when (server.type) {
                ServerType.XTREAM -> syncXtreamServerInternal(server)
                ServerType.M3U, ServerType.CUSTOM_API -> syncM3uServerInternal(server)
                ServerType.MAC_DEVICE -> {
                    _syncState.value = SyncState(isSyncing = false, progressMessage = "Awaiting panel activation")
                    0
                }
            }
            Result.success(count)
        } catch (e: Exception) {
            _syncState.value = SyncState(isSyncing = false, lastError = e.message ?: "Sync failed")
            Result.failure(e)
        }
    }

    suspend fun activateServer(serverId: String): ServerProfile? = withContext(Dispatchers.IO) {
        dao.deactivateAllServers()
        dao.activateServer(serverId)
        dao.getActiveServer()
    }

    suspend fun deleteServer(serverId: String) = withContext(Dispatchers.IO) {
        dao.deleteByServer(serverId)
        dao.deleteServer(serverId)
    }

    suspend fun refreshSeriesEpisodes(seriesItem: MediaItemEntity) = withContext(Dispatchers.IO) {
        val server = dao.getActiveServer() ?: return@withContext
        if (server.type != ServerType.XTREAM) return@withContext
        runCatching {
            val eps = xtreamClient.fetchSeriesEpisodes(
                server.baseUrl,
                server.username,
                server.password,
                seriesItem.streamId
            ).map { ep ->
                EpisodeEntity(
                    id = "${seriesItem.id}_s${ep.season}_e${ep.episodeNum}",
                    seriesId = seriesItem.id,
                    seasonNumber = ep.season,
                    episodeNumber = ep.episodeNum,
                    title = ep.title,
                    overview = ep.overview,
                    streamUrl = xtreamClient.buildSeriesEpisodeUrl(
                        server.baseUrl,
                        server.username,
                        server.password,
                        ep.id,
                        ep.extension
                    ),
                    durationMinutes = ep.durationMinutes,
                    posterUrl = ep.posterUrl.ifBlank { seriesItem.posterUrl }
                )
            }
            if (eps.isNotEmpty()) {
                dao.insertEpisodes(eps)
            }
        }
    }

    private suspend fun syncXtreamServerInternal(server: ServerProfile): Int {
        dao.deleteByServer(server.id)
        dao.deleteCategoriesByServer(server.id)
        val now = System.currentTimeMillis()
        var inserted = 0

        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing Live TV bouquets & channels...")
        val liveCatsList = runCatching {
            xtreamClient.fetchCategories(server.baseUrl, server.username, server.password, "get_live_categories")
        }.getOrDefault(emptyList())
        if (liveCatsList.isNotEmpty()) {
            dao.insertCategoriesBatch(
                liveCatsList.mapIndexed { idx, cat ->
                    CategoryEntity(
                        id = "${server.id}_live_cat_${cat.id}",
                        serverId = server.id,
                        mediaType = MediaType.LIVE,
                        name = cat.name,
                        orderIndex = idx
                    )
                }
            )
        }
        val liveCats = liveCatsList.associate { it.id to it.name }
        val liveItems = runCatching {
            xtreamClient.fetchStreams(
                server.baseUrl, server.username, server.password,
                "get_live_streams", "stream_id", "stream_icon", "m3u8"
            )
        }.getOrDefault(emptyList())

        var liveOrder = 0
        liveItems.chunked(400).forEach { chunk ->
            dao.insertMediaBatch(
                chunk.map { s ->
                    val ord = liveOrder++
                    MediaItemEntity(
                        id = "${server.id}_live_${s.id}",
                        serverId = server.id,
                        streamId = s.id,
                        mediaType = MediaType.LIVE,
                        title = s.name,
                        posterUrl = s.iconUrl,
                        backdropUrl = s.iconUrl,
                        streamUrl = xtreamClient.buildLiveUrl(server.baseUrl, server.username, server.password, s.id, "m3u8"),
                        category = liveCats[s.categoryId] ?: "Live TV",
                        rating = s.rating,
                        qualityBadge = "LIVE",
                        containerExt = "m3u8",
                        serverOrderIndex = ord,
                        addedAt = if (s.addedAtEpochSec > 0) s.addedAtEpochSec * 1000L else now - ord
                    )
                }
            )
            inserted += chunk.size
            _syncState.value = SyncState(isSyncing = true, progressMessage = "Cached $inserted items...", syncedCount = inserted)
        }

        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing Movies...", syncedCount = inserted)
        val vodCatsList = runCatching {
            xtreamClient.fetchCategories(server.baseUrl, server.username, server.password, "get_vod_categories")
        }.getOrDefault(emptyList())
        if (vodCatsList.isNotEmpty()) {
            dao.insertCategoriesBatch(
                vodCatsList.mapIndexed { idx, cat ->
                    CategoryEntity(
                        id = "${server.id}_vod_cat_${cat.id}",
                        serverId = server.id,
                        mediaType = MediaType.MOVIE,
                        name = cat.name,
                        orderIndex = idx
                    )
                }
            )
        }
        val vodCats = vodCatsList.associate { it.id to it.name }
        val vodItems = runCatching {
            xtreamClient.fetchStreams(
                server.baseUrl, server.username, server.password,
                "get_vod_streams", "stream_id", "stream_icon", "mp4"
            )
        }.getOrDefault(emptyList())

        var vodOrder = 0
        vodItems.chunked(400).forEach { chunk ->
            dao.insertMediaBatch(
                chunk.map { s ->
                    val ord = vodOrder++
                    MediaItemEntity(
                        id = "${server.id}_vod_${s.id}",
                        serverId = server.id,
                        streamId = s.id,
                        mediaType = MediaType.MOVIE,
                        title = s.name,
                        synopsis = s.plot,
                        posterUrl = s.iconUrl,
                        backdropUrl = s.iconUrl,
                        streamUrl = xtreamClient.buildMovieUrl(server.baseUrl, server.username, server.password, s.id, s.extension),
                        category = vodCats[s.categoryId] ?: "Movies",
                        rating = s.rating,
                        year = s.year,
                        qualityBadge = if (s.name.contains("4K", true)) "4K HDR" else "FHD",
                        containerExt = s.extension,
                        isNew = true,
                        serverOrderIndex = ord,
                        addedAt = if (s.addedAtEpochSec > 0) s.addedAtEpochSec * 1000L else (now - (vodItems.size - ord) * 1000L)
                    )
                }
            )
            inserted += chunk.size
            _syncState.value = SyncState(isSyncing = true, progressMessage = "Cached $inserted items...", syncedCount = inserted)
        }

        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing Series...", syncedCount = inserted)
        val seriesCatsList = runCatching {
            xtreamClient.fetchCategories(server.baseUrl, server.username, server.password, "get_series_categories")
        }.getOrDefault(emptyList())
        if (seriesCatsList.isNotEmpty()) {
            dao.insertCategoriesBatch(
                seriesCatsList.mapIndexed { idx, cat ->
                    CategoryEntity(
                        id = "${server.id}_series_cat_${cat.id}",
                        serverId = server.id,
                        mediaType = MediaType.SERIES,
                        name = cat.name,
                        orderIndex = idx
                    )
                }
            )
        }
        val seriesCats = seriesCatsList.associate { it.id to it.name }
        val seriesItems = runCatching {
            xtreamClient.fetchStreams(
                server.baseUrl, server.username, server.password,
                "get_series", "series_id", "cover", "mp4"
            )
        }.getOrDefault(emptyList())

        var seriesOrder = 0
        seriesItems.chunked(400).forEach { chunk ->
            dao.insertMediaBatch(
                chunk.map { s ->
                    val ord = seriesOrder++
                    MediaItemEntity(
                        id = "${server.id}_series_${s.id}",
                        serverId = server.id,
                        streamId = s.id,
                        mediaType = MediaType.SERIES,
                        title = s.name,
                        synopsis = s.plot,
                        posterUrl = s.iconUrl,
                        backdropUrl = s.iconUrl,
                        streamUrl = "",
                        category = seriesCats[s.categoryId] ?: "Series",
                        rating = s.rating,
                        year = s.year,
                        qualityBadge = "HD",
                        containerExt = s.extension,
                        isNew = true,
                        serverOrderIndex = ord,
                        addedAt = if (s.addedAtEpochSec > 0) s.addedAtEpochSec * 1000L else (now - (seriesItems.size - ord) * 1000L)
                    )
                }
            )
            inserted += chunk.size
            _syncState.value = SyncState(isSyncing = true, progressMessage = "Cached $inserted items...", syncedCount = inserted)
        }

        dao.upsertServer(
            server.copy(
                totalLive = liveItems.size,
                totalMovies = vodItems.size,
                totalSeries = seriesItems.size,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        _syncState.value = SyncState(isSyncing = false, progressMessage = "Synced $inserted items", syncedCount = inserted)
        return inserted
    }

    private suspend fun syncM3uServerInternal(server: ServerProfile): Int {
        dao.deleteByServer(server.id)
        var inserted = 0
        m3uParser.parseFromUrlBatched(server.m3uUrl.ifBlank { server.baseUrl }, server.id) { batch ->
            dao.insertMediaBatch(batch)
            inserted += batch.size
            _syncState.value = SyncState(isSyncing = true, progressMessage = "Indexed $inserted M3U streams...", syncedCount = inserted)
        }
        dao.upsertServer(
            server.copy(
                totalLive = dao.countByServerAndType(server.id, MediaType.LIVE),
                totalMovies = dao.countByServerAndType(server.id, MediaType.MOVIE),
                totalSeries = dao.countByServerAndType(server.id, MediaType.SERIES),
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        _syncState.value = SyncState(isSyncing = false, progressMessage = "Indexed $inserted streams", syncedCount = inserted)
        return inserted
    }

    private fun extractHostLabel(rawUrl: String): String {
        val withScheme = if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) "http://$rawUrl" else rawUrl
        val host = runCatching { Uri.parse(withScheme).host }.getOrNull().orEmpty()
        return host.ifBlank { "My Server" }
    }
}
