package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AetherTvApp
import com.example.data.model.AppPreferences
import com.example.data.model.AppUpdateRelease
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.ServerProfile
import com.example.data.model.SyncState
import com.example.data.model.UpdateState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntity
import com.example.data.remote.DeviceIdentity
import com.example.data.remote.WeatherInfo
import com.example.ui.localization.AppStrings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination {
    HOME,
    MOVIES,
    SERIES,
    LIVE,
    FAVORITES,
    SEARCH,
    SERVERS,
    SETTINGS
}

data class ActivePlayback(
    val item: MediaItemEntity,
    val overrideStreamUrl: String? = null,
    val season: Int = 1,
    val episode: Int = 1,
    val episodeTitle: String = "",
    val startPositionMs: Long = 0L,
    val nextEpisode: EpisodeEntity? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AetherTvApp
    private val repo = app.container.mediaRepository
    private val prefsRepo = app.container.preferencesRepository
    private val updateService = app.container.updateService
    private val weatherService = app.container.weatherService
    private val deviceService = app.container.deviceActivationService

    val deviceIdentity: DeviceIdentity = deviceService.getDeviceIdentity(application)

    val profiles: List<UserProfile> = listOf(
        UserProfile("main", "الرئيسية 4K", "Main 4K", isKids = false, accentColorHex = 0xFFE63946),
        UserProfile("family", "العائلة", "Family", isKids = false, accentColorHex = 0xFF38BDF8),
        UserProfile("kids", "الأطفال", "Kids", isKids = true, accentColorHex = 0xFF10B981)
    )

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppPreferences()
    )

    val strings: StateFlow<AppStrings> = preferences
        .combine(MutableStateFlow(Unit)) { prefs, _ -> AppStrings(isArabic = prefs.language == "ar") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppStrings(isArabic = true))

    val latestAdditions: StateFlow<List<MediaItemEntity>> = repo.latestAdditions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val movies: StateFlow<List<MediaItemEntity>> = repo.movies.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val series: StateFlow<List<MediaItemEntity>> = repo.series.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val liveChannels: StateFlow<List<MediaItemEntity>> = repo.liveChannels.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val favorites: StateFlow<List<MediaItemEntity>> = repo.favorites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repo.watchHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val servers: StateFlow<List<ServerProfile>> = repo.servers.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val syncState: StateFlow<SyncState> = repo.syncState

    // Navigation & overlays
    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _selectedDetailItem = MutableStateFlow<MediaItemEntity?>(null)
    val selectedDetailItem: StateFlow<MediaItemEntity?> = _selectedDetailItem.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedEpisodes: StateFlow<List<EpisodeEntity>> = _selectedDetailItem
        .flatMapLatest { item ->
            if (item != null && item.mediaType == MediaType.SERIES) {
                repo.observeEpisodes(item.id)
            } else {
                MutableStateFlow(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activePlayback = MutableStateFlow<ActivePlayback?>(null)
    val activePlayback: StateFlow<ActivePlayback?> = _activePlayback.asStateFlow()

    private val _isScreensaverActive = MutableStateFlow(false)
    val isScreensaverActive: StateFlow<Boolean> = _isScreensaverActive.asStateFlow()

    // Search & filter state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("ALL")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _sortBy = MutableStateFlow("LATEST")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    private val _searchTypeFilter = MutableStateFlow<MediaType?>(null)
    val searchTypeFilter: StateFlow<MediaType?> = _searchTypeFilter.asStateFlow()

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val catalogResults: StateFlow<List<MediaItemEntity>> = combine(
        _searchQuery.debounce(180),
        _searchTypeFilter,
        _selectedCategory,
        _sortBy
    ) { q, type, cat, sort ->
        SearchParams(q, type, cat, sort)
    }.flatMapLatest { params ->
        repo.searchCatalog(params.query, params.type, params.category, params.sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live TV bouquet & channel state (exact server order!)
    val liveBouquets: StateFlow<List<CategoryEntity>> = repo.observeOrderedCategories(MediaType.LIVE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _liveSelectedBouquet = MutableStateFlow("ALL")
    val liveSelectedBouquet: StateFlow<String> = _liveSelectedBouquet.asStateFlow()

    private val _liveSearchQuery = MutableStateFlow("")
    val liveSearchQuery: StateFlow<String> = _liveSearchQuery.asStateFlow()

    private val _liveOnlyFavorites = MutableStateFlow(false)
    val liveOnlyFavorites: StateFlow<Boolean> = _liveOnlyFavorites.asStateFlow()

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val liveFilteredChannels: StateFlow<List<MediaItemEntity>> = combine(
        _liveSelectedBouquet,
        _liveSearchQuery.debounce(150),
        _liveOnlyFavorites
    ) { cat, q, onlyFav ->
        Triple(cat, q, onlyFav)
    }.flatMapLatest { (cat, q, onlyFav) ->
        repo.observeLiveChannelsFiltered(cat, q, onlyFav)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectLiveBouquet(bouquet: String) {
        _liveSelectedBouquet.value = bouquet
    }

    fun updateLiveSearchQuery(q: String) {
        _liveSearchQuery.value = q
    }

    fun setLiveOnlyFavorites(onlyFav: Boolean) {
        _liveOnlyFavorites.value = onlyFav
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val availableCategories: StateFlow<List<String>> = _searchTypeFilter
        .flatMapLatest { type ->
            combine(
                repo.observeOrderedCategories(type),
                repo.observeCategories(type)
            ) { ordered, fallback ->
                if (ordered.isNotEmpty()) ordered.map { it.name } else fallback
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Update Center state
    private val _updateState = MutableStateFlow(
        UpdateState(releaseHistory = updateService.baselineHistory())
    )
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    // Transient banner/toast message
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _weatherInfo = MutableStateFlow<WeatherInfo?>(null)
    val weatherInfo: StateFlow<WeatherInfo?> = _weatherInfo.asStateFlow()

    private val _macChecking = MutableStateFlow(false)
    val macChecking: StateFlow<Boolean> = _macChecking.asStateFlow()

    private val _macStatusMessage = MutableStateFlow<String?>(null)
    val macStatusMessage: StateFlow<String?> = _macStatusMessage.asStateFlow()

    private val _showLoginOverride = MutableStateFlow(false)
    val showLoginOverride: StateFlow<Boolean> = _showLoginOverride.asStateFlow()

    val isReady = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repo.purgeSampleShowcase()
            isReady.value = true
        }
        viewModelScope.launch {
            _weatherInfo.value = weatherService.fetchCurrentWeather()
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _weatherInfo.value = weatherService.fetchCurrentWeather()
        }
    }

    fun refreshActiveServer() {
        val active = servers.value.firstOrNull { it.isActive } ?: servers.value.firstOrNull() ?: return
        syncServer(active)
    }

    fun activateWithMac(panelUrl: String, serverName: String, serverUrl: String) {
        viewModelScope.launch {
            _macChecking.value = true
            _macStatusMessage.value = null
            // Always persist MAC/Device Key record into the Servers list
            val cleanPanel = panelUrl.trim().ifBlank { preferences.value.renderPanelUrl }
            val result = deviceService.registerAndCheckActivation(cleanPanel, deviceIdentity)
            result.onSuccess { res ->
                when (res.status.lowercase()) {
                    "approved" -> {
                        _macStatusMessage.value = if (preferences.value.language == "ar") {
                            "تم التفعيل بنجاح من لوحة التحكم!"
                        } else {
                            "Activated by admin panel!"
                        }
                        val finalName = serverName.ifBlank { res.serverName }
                        if (res.m3uUrl.isNotBlank()) {
                            addM3uServer(finalName, res.m3uUrl, cleanPanel)
                        } else if (res.serverUrl.isNotBlank() && res.username.isNotBlank()) {
                            addXtreamServer(finalName, res.serverUrl, res.username, res.password, cleanPanel)
                        } else {
                            repo.saveMacDeviceProfile(
                                macAddress = deviceIdentity.macAddress,
                                deviceKey = deviceIdentity.deviceKey,
                                panelUrl = cleanPanel,
                                displayName = finalName,
                                serverUrl = serverUrl
                            )
                            _showLoginOverride.value = false
                            prefsRepo.updatePreferences {
                                it.copy(
                                    appBrandName = finalName.ifBlank { it.appBrandName },
                                    renderPanelUrl = cleanPanel
                                )
                            }
                        }
                    }
                    "blocked" -> {
                        _macStatusMessage.value = if (preferences.value.language == "ar") {
                            "تم حظر هذا الجهاز من لوحة التحكم"
                        } else {
                            "This device is blocked by the admin panel"
                        }
                    }
                    else -> {
                        repo.saveMacDeviceProfile(
                            macAddress = deviceIdentity.macAddress,
                            deviceKey = deviceIdentity.deviceKey,
                            panelUrl = cleanPanel,
                            displayName = serverName,
                            serverUrl = serverUrl
                        )
                        _macStatusMessage.value = if (preferences.value.language == "ar") {
                            "تم تسجيل الجهاز وحفظه في قائمة السيرفرات بانتظار التفعيل من لوحة التحكم"
                        } else {
                            "Device registered & saved to Servers list. Waiting for admin approval."
                        }
                    }
                }
            }.onFailure { err ->
                // Save MAC profile locally even when offline/unreachable panel
                repo.saveMacDeviceProfile(
                    macAddress = deviceIdentity.macAddress,
                    deviceKey = deviceIdentity.deviceKey,
                    panelUrl = cleanPanel,
                    displayName = serverName,
                    serverUrl = serverUrl
                )
                _macStatusMessage.value = if (preferences.value.language == "ar") {
                    "تعذر الوصول للوحة التفعيل (${err.message}). تم حفظ الماك أدرس ومفتاح الجهاز في قائمة السيرفرات."
                } else {
                    "Could not reach panel (${err.message}). MAC & Device Key saved to Servers list."
                }
            }
            _macChecking.value = false
        }
    }

    fun openLoginScreen() {
        _showLoginOverride.value = true
    }

    fun dismissLoginScreen() {
        _showLoginOverride.value = false
    }

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
        _selectedCategory.value = "ALL"
        _searchTypeFilter.value = when (destination) {
            AppDestination.MOVIES -> MediaType.MOVIE
            AppDestination.SERIES -> MediaType.SERIES
            AppDestination.LIVE -> MediaType.LIVE
            else -> null
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun selectCategory(cat: String) {
        _selectedCategory.value = cat
    }

    fun selectSort(sort: String) {
        _sortBy.value = sort
    }

    fun setSearchTypeFilter(type: MediaType?) {
        _searchTypeFilter.value = type
        _selectedCategory.value = "ALL"
    }

    fun openDetails(item: MediaItemEntity) {
        _selectedDetailItem.value = item
        if (item.mediaType == MediaType.SERIES) {
            viewModelScope.launch { repo.refreshSeriesEpisodes(item) }
        }
    }

    fun closeDetails() {
        _selectedDetailItem.value = null
    }

    fun playMedia(
        item: MediaItemEntity,
        startPositionMs: Long = 0L,
        episode: EpisodeEntity? = null,
        nextEpisode: EpisodeEntity? = null
    ) {
        _isScreensaverActive.value = false
        _selectedDetailItem.value = null
        val streamUrl = episode?.streamUrl ?: item.streamUrl
        if (streamUrl.isBlank() && item.mediaType == MediaType.SERIES) {
            openDetails(item)
            return
        }
        _activePlayback.value = ActivePlayback(
            item = item,
            overrideStreamUrl = episode?.streamUrl,
            season = episode?.seasonNumber ?: 1,
            episode = episode?.episodeNumber ?: 1,
            episodeTitle = episode?.title.orEmpty(),
            startPositionMs = startPositionMs,
            nextEpisode = nextEpisode
        )
    }

    fun resumeHistory(entry: WatchHistoryEntity) {
        viewModelScope.launch {
            val allItems = latestAdditions.value + movies.value + series.value
            val match = allItems.firstOrNull { it.id == entry.mediaId } ?: MediaItemEntity(
                id = entry.mediaId,
                serverId = "history",
                streamId = entry.mediaId,
                mediaType = entry.mediaType,
                title = entry.title,
                posterUrl = entry.posterUrl,
                localDrawableRes = entry.localDrawableRes,
                streamUrl = entry.streamUrl
            )
            playMedia(match, startPositionMs = entry.positionMs)
        }
    }

    fun closePlayer() {
        _activePlayback.value = null
    }

    fun saveProgress(positionMs: Long, durationMs: Long) {
        val active = _activePlayback.value ?: return
        viewModelScope.launch {
            repo.saveWatchProgress(
                item = active.item,
                positionMs = positionMs,
                durationMs = durationMs,
                season = active.season,
                episode = active.episode,
                episodeTitle = active.episodeTitle
            )
        }
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            repo.toggleFavorite(item)
            if (_selectedDetailItem.value?.id == item.id) {
                _selectedDetailItem.value = item.copy(isFavorite = !item.isFavorite)
            }
        }
    }

    fun setScreensaverActive(active: Boolean) {
        _isScreensaverActive.value = active
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    // Servers & Login
    fun addXtreamServer(name: String, baseUrl: String, user: String, pass: String, adminUrl: String) {
        viewModelScope.launch {
            val res = repo.addAndSyncXtreamServer(name, baseUrl, user, pass, adminUrl)
            res.onSuccess { auth ->
                _showLoginOverride.value = false
                _currentDestination.value = AppDestination.HOME
                prefsRepo.updatePreferences {
                    it.copy(
                        appBrandName = auth.server.name.ifBlank { it.appBrandName },
                        renderPanelUrl = adminUrl.trim().ifBlank { it.renderPanelUrl }
                    )
                }
                _feedbackMessage.value = if (preferences.value.language == "ar") {
                    "تم الاتصال بـ ${auth.server.name} ومزامنة ${auth.syncedCount} عنصر"
                } else {
                    "Connected to ${auth.server.name}! Synced ${auth.syncedCount} items."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to connect"
            }
        }
    }

    fun addM3uServer(name: String, m3uUrl: String, adminUrl: String) {
        viewModelScope.launch {
            val res = repo.addAndSyncM3uServer(name, m3uUrl, adminUrl)
            res.onSuccess { auth ->
                _showLoginOverride.value = false
                _currentDestination.value = AppDestination.HOME
                prefsRepo.updatePreferences {
                    it.copy(
                        appBrandName = auth.server.name.ifBlank { it.appBrandName },
                        renderPanelUrl = adminUrl.trim().ifBlank { it.renderPanelUrl }
                    )
                }
                _feedbackMessage.value = if (preferences.value.language == "ar") {
                    "تم استيراد ${auth.syncedCount} رابط من ${auth.server.name}"
                } else {
                    "Imported ${auth.syncedCount} streams from ${auth.server.name}."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "M3U import failed"
            }
        }
    }

    fun syncServer(server: ServerProfile) {
        viewModelScope.launch {
            val res = repo.syncServer(server)
            res.onSuccess { count ->
                _feedbackMessage.value = if (preferences.value.language == "ar") {
                    "اكتملت المزامنة ($count عنصر)"
                } else {
                    "Sync complete ($count items)"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.message
            }
        }
    }

    fun activateServer(serverId: String) {
        viewModelScope.launch {
            val active = repo.activateServer(serverId)
            if (active != null && active.name.isNotBlank()) {
                prefsRepo.updatePreferences { it.copy(appBrandName = active.name) }
            }
        }
    }

    fun deleteServer(serverId: String) {
        viewModelScope.launch { repo.deleteServer(serverId) }
    }

    // Preferences
    fun updateLanguage(lang: String) {
        viewModelScope.launch { prefsRepo.updatePreferences { it.copy(language = lang) } }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch { prefsRepo.updatePreferences { it.copy(activeProfileId = profileId) } }
    }

    fun setBufferProfile(profile: BufferProfile) {
        viewModelScope.launch { prefsRepo.updatePreferences { it.copy(bufferProfile = profile) } }
    }

    fun updatePrefs(transform: (AppPreferences) -> AppPreferences) {
        viewModelScope.launch { prefsRepo.updatePreferences(transform) }
    }

    // Updates & Rollback
    fun checkForUpdates() {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(isChecking = true)
            val result = updateService.checkForUpdates(
                renderPanelUrl = preferences.value.renderPanelUrl,
                channel = preferences.value.updateChannel
            )
            prefsRepo.setLastUpdateCheck(System.currentTimeMillis())
            _updateState.value = result
        }
    }

    fun openReleaseLink(context: Context, release: AppUpdateRelease) {
        val url = release.downloadUrl.trim()
        if (url.isBlank()) {
            _feedbackMessage.value = if (preferences.value.language == "ar") {
                "لا يوجد رابط تنزيل مباشر مهيأ لهذا الإصدار بعد"
            } else {
                "No direct download link configured for this release yet"
            }
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            _feedbackMessage.value = it.message
        }
    }

    fun openUrl(context: Context, rawUrl: String) {
        val url = rawUrl.trim().let {
            if (it.isNotBlank() && !it.startsWith("http://") && !it.startsWith("https://")) "https://$it" else it
        }
        if (url.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            _feedbackMessage.value = it.message
        }
    }

    fun shareStream(context: Context, item: MediaItemEntity) {
        val brand = preferences.value.appBrandName.ifBlank { "AetherTV" }
        val text = buildString {
            append("$brand — ${item.title}")
            if (item.streamUrl.isNotBlank()) {
                append("\n${item.streamUrl}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(intent, strings.value.shareCast)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private data class SearchParams(
        val query: String,
        val type: MediaType?,
        val category: String,
        val sort: String
    )
}
