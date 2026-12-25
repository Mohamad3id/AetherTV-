package com.example.data.repository

import com.example.data.local.MediaDao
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

    fun observeMediaById(id: String): Flow<MediaItemEntity?> = dao.observeMediaById(id)
    fun observeEpisodes(seriesId: String): Flow<List<EpisodeEntity>> = dao.observeEpisodes(seriesId)
    fun observeCategories(type: MediaType?): Flow<List<String>> = dao.observeCategories(type)

    fun searchCatalog(
        query: String,
        typeFilter: MediaType?,
        category: String,
        sortBy: String
    ): Flow<List<MediaItemEntity>> = dao.searchCatalog(query.trim(), typeFilter, category, sortBy)

    suspend fun ensureStarterShowcaseIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.countAllMedia() > 0) return@withContext
        val now = System.currentTimeMillis()
        val demoServerId = "sample_showcase"

        // Clearly labeled public sample server using open-source Mux/Blender HLS test streams
        // so playback, buffering profiles, screensaver & search work immediately out of the box.
        dao.upsertServer(
            ServerProfile(
                id = demoServerId,
                name = "AetherTV Sample Showcase",
                type = ServerType.M3U,
                baseUrl = "https://test-streams.mux.dev",
                m3uUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                isActive = true,
                status = "Demo",
                activeConnections = 1,
                maxConnections = 4,
                totalMovies = 4,
                totalSeries = 3,
                totalLive = 3,
                lastSyncedAt = now
            )
        )

        val hlsMain = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
        val hlsSintel = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8"
        val hlsAlt = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"

        val starterItems = listOf(
            MediaItemEntity(
                id = "demo_m1",
                serverId = demoServerId,
                streamId = "m1",
                mediaType = MediaType.MOVIE,
                title = "واحة الأفق",
                originalTitle = "Dune Citadel (Sample HLS)",
                synopsis = "بث تجريبي عام بدقة عالية لاستعراض مشغل AetherTV، شريط أحدث الإضافات، والترجمات المتعددة قبل ربط سيرفرك الخاص.",
                localDrawableRes = "img_hero_showcase",
                streamUrl = hlsMain,
                category = "خيال علمي",
                rating = 9.1f,
                year = 2026,
                durationMinutes = 138,
                qualityBadge = "4K HDR",
                audioLanguages = "ar,en",
                subtitleLanguages = "ar,en,fr",
                isSampleStream = true,
                isNew = true,
                addedAt = now
            ),
            MediaItemEntity(
                id = "demo_m2",
                serverId = demoServerId,
                streamId = "m2",
                mediaType = MediaType.MOVIE,
                title = "السرعة القصوى: نفق النيون",
                originalTitle = "Velocity Midnight (Sample HLS)",
                synopsis = "مطاردة ليلية مشوقة لاختبار ثبات البث التكيفي وتدفق الإطارات السريعة في وضع الثبات الأقصى.",
                localDrawableRes = "img_poster_action",
                streamUrl = hlsSintel,
                category = "أكشن",
                rating = 8.6f,
                year = 2026,
                durationMinutes = 114,
                qualityBadge = "4K Dolby",
                audioLanguages = "en,ar",
                subtitleLanguages = "ar,en",
                isSampleStream = true,
                isNew = true,
                addedAt = now - 60_000L
            ),
            MediaItemEntity(
                id = "demo_s1",
                serverId = demoServerId,
                streamId = "s1",
                mediaType = MediaType.SERIES,
                title = "المنارة الأخيرة",
                originalTitle = "The Last Beacon (Sample HLS)",
                synopsis = "مسلسل درامي غامض على الساحل الشمالي. يدعم التشغيل التلقائي للحلقة التالية واختيار مسارات الصوت والترجمة.",
                localDrawableRes = "img_poster_drama",
                streamUrl = hlsAlt,
                category = "دراما",
                rating = 8.9f,
                year = 2026,
                durationMinutes = 52,
                qualityBadge = "FHD",
                audioLanguages = "ar,en",
                subtitleLanguages = "ar,en,es",
                isSampleStream = true,
                isNew = true,
                addedAt = now - 120_000L
            ),
            MediaItemEntity(
                id = "demo_l1",
                serverId = demoServerId,
                streamId = "l1",
                mediaType = MediaType.LIVE,
                title = "أثير الرياضية 4K",
                originalTitle = "Aether Sports UHD (Sample)",
                synopsis = "قناة بث مباشر تجريبية لاختبار سرعة التنقل وتقليل التقطيع في القنوات الرياضية.",
                localDrawableRes = "img_poster_live",
                streamUrl = hlsMain,
                category = "رياضة مباشرة",
                rating = 9.4f,
                year = 2026,
                qualityBadge = "LIVE 4K",
                isSampleStream = true,
                isNew = true,
                epgNow = "بطولة النخبة - تغطية مباشرة",
                epgNext = "استوديو التحليل الكروي",
                addedAt = now - 180_000L
            ),
            MediaItemEntity(
                id = "demo_m3",
                serverId = demoServerId,
                streamId = "m3",
                mediaType = MediaType.MOVIE,
                title = "صدى الرمال",
                originalTitle = "Echoes of Sand (Sample)",
                synopsis = "عرض سينمائي تجريبي عالي الدقة مع دعم كامل للتحكم عبر ريموت Google TV.",
                localDrawableRes = "img_hero_showcase",
                streamUrl = hlsSintel,
                category = "مغامرة",
                rating = 8.4f,
                year = 2025,
                durationMinutes = 126,
                qualityBadge = "4K HDR",
                isSampleStream = true,
                isNew = true,
                addedAt = now - 240_000L
            ),
            MediaItemEntity(
                id = "demo_m4",
                serverId = demoServerId,
                streamId = "m4",
                mediaType = MediaType.MOVIE,
                title = "مطاردة الساحل",
                originalTitle = "Coastal Pursuit (Sample)",
                synopsis = "تجربة فيلم أكشن تفاعلية لاختبار جودة الصوت والصورة والترجمة المدمجة.",
                localDrawableRes = "img_poster_action",
                streamUrl = hlsAlt,
                category = "أكشن",
                rating = 8.2f,
                year = 2025,
                durationMinutes = 109,
                qualityBadge = "FHD",
                isSampleStream = true,
                addedAt = now - 300_000L
            ),
            MediaItemEntity(
                id = "demo_s2",
                serverId = demoServerId,
                streamId = "s2",
                mediaType = MediaType.SERIES,
                title = "ظلال المتوسط",
                originalTitle = "Mediterranean Shadows (Sample)",
                synopsis = "دراما بوليسية متعددة المواسم لاختبار قائمة الحلقات واستئناف المشاهدة.",
                localDrawableRes = "img_poster_drama",
                streamUrl = hlsMain,
                category = "دراما",
                rating = 8.7f,
                year = 2026,
                durationMinutes = 48,
                qualityBadge = "4K",
                isSampleStream = true,
                isNew = true,
                addedAt = now - 360_000L
            ),
            MediaItemEntity(
                id = "demo_s3",
                serverId = demoServerId,
                streamId = "s3",
                mediaType = MediaType.SERIES,
                title = "بوابة المستقبل",
                originalTitle = "Future Gate (Sample)",
                synopsis = "سلسلة وثائقية علمية تستعرض أحدث تقنيات البث الفضائي والسينمائي.",
                localDrawableRes = "img_hero_showcase",
                streamUrl = hlsSintel,
                category = "وثائقي",
                rating = 9.0f,
                year = 2026,
                durationMinutes = 42,
                qualityBadge = "HDR10",
                isSampleStream = true,
                addedAt = now - 420_000L
            ),
            MediaItemEntity(
                id = "demo_l2",
                serverId = demoServerId,
                streamId = "l2",
                mediaType = MediaType.LIVE,
                title = "أثير سينما المباشرة",
                originalTitle = "Aether Cinema Live (Sample)",
                synopsis = "بث متواصل للأفلام الكلاسيكية والحديثة مع دليل برامج إلكتروني EPG.",
                localDrawableRes = "img_poster_action",
                streamUrl = hlsSintel,
                category = "أفلام مباشرة",
                rating = 8.8f,
                year = 2026,
                qualityBadge = "LIVE FHD",
                isSampleStream = true,
                epgNow = "سهرة السينما العالمية",
                epgNext = "وثائقي خلف الكواليس",
                addedAt = now - 480_000L
            ),
            MediaItemEntity(
                id = "demo_l3",
                serverId = demoServerId,
                streamId = "l3",
                mediaType = MediaType.LIVE,
                title = "أثير الوثائقية HD",
                originalTitle = "Aether Docs HD (Sample)",
                synopsis = "قناة بث مباشر مخصصة للطبيعة والعلوم بجودة عالية وثبات كامل.",
                localDrawableRes = "img_poster_live",
                streamUrl = hlsAlt,
                category = "وثائقيات مباشرة",
                rating = 8.5f,
                year = 2026,
                qualityBadge = "LIVE HD",
                isSampleStream = true,
                epgNow = "أعماق المحيط الهادئ",
                epgNext = "أسرار الفضاء السحيق",
                addedAt = now - 540_000L
            )
        )

        dao.insertMediaBatch(starterItems)

        // Seed sample episodes for series demo_s1
        val episodes = listOf(
            EpisodeEntity(
                id = "demo_s1_e1",
                seriesId = "demo_s1",
                seasonNumber = 1,
                episodeNumber = 1,
                title = "الوميض الأول",
                overview = "انقطاع غامض لإشارة المنارة يفتح باب التحقيق في البلدة الساحلية.",
                streamUrl = hlsMain,
                durationMinutes = 52
            ),
            EpisodeEntity(
                id = "demo_s1_e2",
                seriesId = "demo_s1",
                seasonNumber = 1,
                episodeNumber = 2,
                title = "ما وراء العاصفة",
                overview = "ظهور رسائل مشفرة من البحر تغير مسار البحث بالكامل.",
                streamUrl = hlsSintel,
                durationMinutes = 49
            ),
            EpisodeEntity(
                id = "demo_s1_e3",
                seriesId = "demo_s1",
                seasonNumber = 1,
                episodeNumber = 3,
                title = "سجل الحارس",
                overview = "مذكرات قديمة تكشف حقيقة الأحداث التي جرت قبل ثلاثين عاماً.",
                streamUrl = hlsAlt,
                durationMinutes = 54
            )
        )
        dao.insertEpisodes(episodes)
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
    ): Result<Int> = withContext(Dispatchers.IO) {
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Authenticating with Xtream server...")
        try {
            val info = xtreamClient.authenticate(baseUrl, username, password)
            val serverId = "xt_${UUID.nameUUIDFromBytes("$baseUrl|$username".toByteArray())}"

            dao.deactivateAllServers()
            val server = ServerProfile(
                id = serverId,
                name = name.ifBlank { baseUrl },
                type = ServerType.XTREAM,
                baseUrl = baseUrl.trim(),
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
            Result.success(total)
        } catch (e: Exception) {
            _syncState.value = SyncState(isSyncing = false, lastError = e.message ?: "Sync failed")
            Result.failure(e)
        }
    }

    suspend fun addAndSyncM3uServer(
        name: String,
        m3uUrl: String,
        adminApiUrl: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Downloading and indexing M3U playlist...")
        try {
            val serverId = "m3u_${UUID.nameUUIDFromBytes(m3uUrl.trim().toByteArray())}"
            dao.deactivateAllServers()
            val server = ServerProfile(
                id = serverId,
                name = name.ifBlank { "M3U Playlist" },
                type = ServerType.M3U,
                baseUrl = m3uUrl.trim(),
                m3uUrl = m3uUrl.trim(),
                adminApiUrl = adminApiUrl.trim(),
                isActive = true,
                status = "Active",
                lastSyncedAt = System.currentTimeMillis()
            )
            dao.upsertServer(server)

            val total = syncM3uServerInternal(server)
            Result.success(total)
        } catch (e: Exception) {
            _syncState.value = SyncState(isSyncing = false, lastError = e.message ?: "M3U sync failed")
            Result.failure(e)
        }
    }

    suspend fun syncServer(server: ServerProfile): Result<Int> = withContext(Dispatchers.IO) {
        if (server.id == "sample_showcase") {
            return@withContext Result.success(dao.countAllMedia())
        }
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing ${server.name}...")
        try {
            val count = when (server.type) {
                ServerType.XTREAM -> syncXtreamServerInternal(server)
                ServerType.M3U, ServerType.CUSTOM_API -> syncM3uServerInternal(server)
            }
            Result.success(count)
        } catch (e: Exception) {
            _syncState.value = SyncState(isSyncing = false, lastError = e.message ?: "Sync failed")
            Result.failure(e)
        }
    }

    suspend fun activateServer(serverId: String) = withContext(Dispatchers.IO) {
        dao.deactivateAllServers()
        dao.activateServer(serverId)
    }

    suspend fun deleteServer(serverId: String) = withContext(Dispatchers.IO) {
        dao.deleteByServer(serverId)
        dao.deleteServer(serverId)
    }

    suspend fun refreshSeriesEpisodes(seriesItem: MediaItemEntity) = withContext(Dispatchers.IO) {
        val server = dao.getActiveServer() ?: return@withContext
        if (server.type != ServerType.XTREAM || seriesItem.isSampleStream) return@withContext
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
        val now = System.currentTimeMillis()
        var inserted = 0

        // Live categories & streams
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing Live TV channels...")
        val liveCats = runCatching {
            xtreamClient.fetchCategories(server.baseUrl, server.username, server.password, "get_live_categories")
        }.getOrDefault(emptyMap())
        val liveItems = runCatching {
            xtreamClient.fetchStreams(
                server.baseUrl, server.username, server.password,
                "get_live_streams", "stream_id", "stream_icon", "m3u8"
            )
        }.getOrDefault(emptyList())

        liveItems.chunked(400).forEach { chunk ->
            dao.insertMediaBatch(
                chunk.map { s ->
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
                        addedAt = if (s.addedAtEpochSec > 0) s.addedAtEpochSec * 1000L else now - inserted
                    )
                }
            )
            inserted += chunk.size
            _syncState.value = SyncState(isSyncing = true, progressMessage = "Cached $inserted items...", syncedCount = inserted)
        }

        // VOD movies
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing Movies...", syncedCount = inserted)
        val vodCats = runCatching {
            xtreamClient.fetchCategories(server.baseUrl, server.username, server.password, "get_vod_categories")
        }.getOrDefault(emptyMap())
        val vodItems = runCatching {
            xtreamClient.fetchStreams(
                server.baseUrl, server.username, server.password,
                "get_vod_streams", "stream_id", "stream_icon", "mp4"
            )
        }.getOrDefault(emptyList())

        vodItems.chunked(400).forEach { chunk ->
            dao.insertMediaBatch(
                chunk.map { s ->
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
                        addedAt = if (s.addedAtEpochSec > 0) s.addedAtEpochSec * 1000L else now - inserted
                    )
                }
            )
            inserted += chunk.size
            _syncState.value = SyncState(isSyncing = true, progressMessage = "Cached $inserted items...", syncedCount = inserted)
        }

        // Series
        _syncState.value = SyncState(isSyncing = true, progressMessage = "Syncing Series...", syncedCount = inserted)
        val seriesCats = runCatching {
            xtreamClient.fetchCategories(server.baseUrl, server.username, server.password, "get_series_categories")
        }.getOrDefault(emptyMap())
        val seriesItems = runCatching {
            xtreamClient.fetchStreams(
                server.baseUrl, server.username, server.password,
                "get_series", "series_id", "cover", "mp4"
            )
        }.getOrDefault(emptyList())

        seriesItems.chunked(400).forEach { chunk ->
            dao.insertMediaBatch(
                chunk.map { s ->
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
                        addedAt = if (s.addedAtEpochSec > 0) s.addedAtEpochSec * 1000L else now - inserted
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
}
