package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MediaType
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.screens.AccountServersScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveChannelsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MediaDetailSheet
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ScreensaverScreen
import com.example.ui.screens.SettingsUpdatesScreen
import com.example.ui.screens.VerticalMediaListScreen
import com.example.ui.theme.AetherTvTheme
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AetherTvRoot()
        }
    }
}

private data class NavItem(
    val destination: AppDestination,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun AetherTvRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val activity = context as? Activity
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val strings by vm.strings.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val latest by vm.latestAdditions.collectAsStateWithLifecycle()
    val movies by vm.movies.collectAsStateWithLifecycle()
    val series by vm.series.collectAsStateWithLifecycle()
    val live by vm.liveChannels.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val history by vm.watchHistory.collectAsStateWithLifecycle()
    val servers by vm.servers.collectAsStateWithLifecycle()
    val syncState by vm.syncState.collectAsStateWithLifecycle()
    val detailItem by vm.selectedDetailItem.collectAsStateWithLifecycle()
    val episodes by vm.selectedEpisodes.collectAsStateWithLifecycle()
    val activePlayback by vm.activePlayback.collectAsStateWithLifecycle()
    val isScreensaver by vm.isScreensaverActive.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val sortBy by vm.sortBy.collectAsStateWithLifecycle()
    val searchType by vm.searchTypeFilter.collectAsStateWithLifecycle()
    val catalogResults by vm.catalogResults.collectAsStateWithLifecycle()
    val categories by vm.availableCategories.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()
    val showLoginOverride by vm.showLoginOverride.collectAsStateWithLifecycle()
    val isReady by vm.isReady.collectAsStateWithLifecycle()
    val weatherInfo by vm.weatherInfo.collectAsStateWithLifecycle()
    val macChecking by vm.macChecking.collectAsStateWithLifecycle()
    val macStatusMessage by vm.macStatusMessage.collectAsStateWithLifecycle()
    val liveBouquets by vm.liveBouquets.collectAsStateWithLifecycle()
    val liveFilteredChannels by vm.liveFilteredChannels.collectAsStateWithLifecycle()
    val liveSelectedBouquet by vm.liveSelectedBouquet.collectAsStateWithLifecycle()
    val liveSearchQuery by vm.liveSearchQuery.collectAsStateWithLifecycle()
    val liveOnlyFavorites by vm.liveOnlyFavorites.collectAsStateWithLifecycle()

    var showExitDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    val activeServer = remember(servers) {
        servers.firstOrNull { it.isActive } ?: servers.firstOrNull()
    }

    AetherTvTheme(isRtl = prefs.language == "ar") {
        if (!isReady) {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianBg))
            return@AetherTvTheme
        }

        val hasConnectedServer = servers.isNotEmpty()
        if (!hasConnectedServer || showLoginOverride) {
            if (hasConnectedServer && showLoginOverride) {
                BackHandler { vm.dismissLoginScreen() }
            } else {
                BackHandler { showExitDialog = true }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                LoginScreen(
                    appBrandName = prefs.appBrandName,
                    strings = strings,
                    syncState = syncState,
                    deviceIdentity = vm.deviceIdentity,
                    defaultPanelUrl = prefs.renderPanelUrl,
                    macChecking = macChecking,
                    macStatusMessage = macStatusMessage,
                    onLanguageChange = { vm.updateLanguage(it) },
                    onLoginXtream = { name, url, user, pass ->
                        vm.addXtreamServer(name, url, user, pass, prefs.renderPanelUrl)
                    },
                    onLoginM3u = { name, m3uUrl ->
                        vm.addM3uServer(name, m3uUrl, prefs.renderPanelUrl)
                    },
                    onActivateMac = { panelUrl, serverName, serverUrl ->
                        vm.activateWithMac(panelUrl, serverName, serverUrl)
                    }
                )
            }
            if (showExitDialog) {
                ExitConfirmationDialog(
                    isArabic = strings.isArabic,
                    onConfirm = { activity?.finish() },
                    onDismiss = { showExitDialog = false }
                )
            }
            return@AetherTvTheme
        }

        // Fullscreen Video Player Mode
        val playback = activePlayback
        if (playback != null) {
            PlayerScreen(
                playback = playback,
                bufferProfile = prefs.bufferProfile,
                autoPlayNext = prefs.autoPlayNext,
                strings = strings,
                onClose = { vm.closePlayer() },
                onSaveProgress = { pos, dur -> vm.saveProgress(pos, dur) },
                onPlayNextEpisode = { nextEp ->
                    val idx = episodes.indexOfFirst { it.id == nextEp.id }
                    vm.playMedia(
                        item = playback.item,
                        episode = nextEp,
                        nextEpisode = episodes.getOrNull(idx + 1)
                    )
                },
                onShare = { vm.shareStream(context, playback.item) }
            )
            return@AetherTvTheme
        }

        // Ambient Screensaver Showcase Mode
        if (isScreensaver) {
            ScreensaverScreen(
                items = latest,
                strings = strings,
                onExit = { vm.setScreensaverActive(false) },
                onWatchItem = { vm.playMedia(it) }
            )
            return@AetherTvTheme
        }

        // Back handling: secondary tabs return to Home; Home triggers Exit Confirmation
        if (destination != AppDestination.HOME) {
            BackHandler { vm.navigateTo(AppDestination.HOME) }
        } else {
            BackHandler { showExitDialog = true }
        }

        val allNavItems = listOf(
            NavItem(AppDestination.HOME, strings.navHome, Icons.Rounded.Home),
            NavItem(AppDestination.LIVE, strings.navLive, Icons.Rounded.LiveTv),
            NavItem(AppDestination.MOVIES, strings.navMovies, Icons.Rounded.Movie),
            NavItem(AppDestination.SERIES, strings.navSeries, Icons.Rounded.Tv),
            NavItem(AppDestination.FAVORITES, strings.myList, Icons.Rounded.Favorite),
            NavItem(AppDestination.SEARCH, strings.navSearch, Icons.Rounded.Search),
            NavItem(AppDestination.SERVERS, strings.navServers, Icons.Rounded.Dns),
            NavItem(AppDestination.SETTINGS, strings.navSettings, Icons.Rounded.Settings)
        )
        val phoneNavItems = listOf(
            NavItem(AppDestination.HOME, strings.navHome, Icons.Rounded.Home),
            NavItem(AppDestination.MOVIES, strings.navMovies, Icons.Rounded.Movie),
            NavItem(AppDestination.SEARCH, strings.navSearch, Icons.Rounded.Search),
            NavItem(AppDestination.SERVERS, strings.navServers, Icons.Rounded.Dns),
            NavItem(AppDestination.SETTINGS, strings.navSettings, Icons.Rounded.Settings)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = ObsidianSurface.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            phoneNavItems.forEach { item ->
                                val selected = destination == item.destination ||
                                    (item.destination == AppDestination.MOVIES && (
                                        destination == AppDestination.SERIES ||
                                            destination == AppDestination.LIVE ||
                                            destination == AppDestination.FAVORITES
                                        ))
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.navigateTo(item.destination) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TextPrimary,
                                        selectedTextColor = CinemaCrimson,
                                        indicatorColor = CinemaCrimson.copy(alpha = 0.25f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = ObsidianSurface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            allNavItems.forEach { item ->
                                NavigationRailItem(
                                    selected = destination == item.destination,
                                    onClick = { vm.navigateTo(item.destination) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = TextPrimary,
                                        selectedTextColor = CinemaCrimson,
                                        indicatorColor = CinemaCrimson.copy(alpha = 0.28f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (destination) {
                            AppDestination.HOME -> HomeScreen(
                                appBrandName = prefs.appBrandName,
                                strings = strings,
                                activeServer = activeServer,
                                weatherInfo = weatherInfo,
                                syncState = syncState,
                                latestAdditions = latest,
                                movies = movies,
                                series = series,
                                liveChannels = live,
                                favorites = favorites,
                                watchHistory = history,
                                autoPlayPreviews = prefs.autoPlayPreviews,
                                isWideScreen = isWideScreen,
                                onPlay = { vm.playMedia(it) },
                                onOpenDetails = { vm.openDetails(it) },
                                onResumeHistory = { vm.resumeHistory(it) },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onLaunchScreensaver = { vm.setScreensaverActive(true) },
                                onNavigateLive = { vm.navigateTo(AppDestination.LIVE) },
                                onNavigateMovies = { vm.navigateTo(AppDestination.MOVIES) },
                                onNavigateSeries = { vm.navigateTo(AppDestination.SERIES) },
                                onNavigateFavorites = { vm.navigateTo(AppDestination.FAVORITES) },
                                onRefreshServer = { vm.refreshActiveServer() },
                                onRefreshWeather = { vm.refreshWeather() },
                                onNavigateSettings = { vm.navigateTo(AppDestination.SETTINGS) },
                                onRequestExit = { showExitDialog = true }
                            )

                            AppDestination.LIVE -> LiveChannelsScreen(
                                bouquets = liveBouquets,
                                channels = liveFilteredChannels,
                                selectedBouquet = liveSelectedBouquet,
                                searchQuery = liveSearchQuery,
                                onlyFavorites = liveOnlyFavorites,
                                bufferProfile = prefs.bufferProfile,
                                strings = strings,
                                isWideScreen = isWideScreen,
                                onSelectBouquet = { vm.selectLiveBouquet(it) },
                                onSearchQueryChange = { vm.updateLiveSearchQuery(it) },
                                onToggleOnlyFavorites = { vm.setLiveOnlyFavorites(it) },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onOpenFullscreen = { vm.playMedia(it) }
                            )

                            AppDestination.FAVORITES -> VerticalMediaListScreen(
                                title = strings.myList,
                                strings = strings,
                                items = favorites.filter { item ->
                                    (searchType == null || item.mediaType == searchType) &&
                                        (searchQuery.isBlank() || item.title.contains(searchQuery, ignoreCase = true))
                                },
                                categories = emptyList(),
                                selectedCategory = "ALL",
                                sortBy = sortBy,
                                searchQuery = searchQuery,
                                showTypeSelector = true,
                                selectedType = searchType,
                                onSearchQueryChange = { vm.updateSearchQuery(it) },
                                onCategorySelected = { vm.selectCategory(it) },
                                onSortSelected = { vm.selectSort(it) },
                                onTypeSelected = { vm.setSearchTypeFilter(it) },
                                onItemClick = { item ->
                                    if (item.mediaType == MediaType.LIVE) vm.playMedia(item) else vm.openDetails(item)
                                },
                                onPlayClick = { vm.playMedia(it) },
                                onToggleFavorite = { vm.toggleFavorite(it) }
                            )

                            AppDestination.MOVIES,
                            AppDestination.SERIES,
                            AppDestination.SEARCH -> {
                                val title = when (destination) {
                                    AppDestination.MOVIES -> strings.navMovies
                                    AppDestination.SERIES -> strings.navSeries
                                    else -> strings.navSearch
                                }
                                VerticalMediaListScreen(
                                    title = title,
                                    strings = strings,
                                    items = catalogResults,
                                    categories = categories,
                                    selectedCategory = selectedCategory,
                                    sortBy = sortBy,
                                    searchQuery = searchQuery,
                                    showTypeSelector = destination == AppDestination.SEARCH,
                                    selectedType = searchType,
                                    onSearchQueryChange = { vm.updateSearchQuery(it) },
                                    onCategorySelected = { vm.selectCategory(it) },
                                    onSortSelected = { vm.selectSort(it) },
                                    onTypeSelected = { vm.setSearchTypeFilter(it) },
                                    onItemClick = { item ->
                                        if (item.mediaType == MediaType.LIVE) vm.playMedia(item) else vm.openDetails(item)
                                    },
                                    onPlayClick = { vm.playMedia(it) },
                                    onToggleFavorite = { vm.toggleFavorite(it) }
                                )
                            }

                            AppDestination.SERVERS -> AccountServersScreen(
                                servers = servers,
                                syncState = syncState,
                                renderPanelUrl = prefs.renderPanelUrl,
                                strings = strings,
                                onAddXtream = { n, h, u, p, a -> vm.addXtreamServer(n, h, u, p, a) },
                                onAddM3u = { n, url, a -> vm.addM3uServer(n, url, a) },
                                onSyncServer = { vm.syncServer(it) },
                                onActivateServer = { vm.activateServer(it) },
                                onDeleteServer = { vm.deleteServer(it) },
                                onOpenUrl = { vm.openUrl(context, it) },
                                onOpenLoginScreen = { vm.openLoginScreen() }
                            )

                            AppDestination.SETTINGS -> SettingsUpdatesScreen(
                                prefs = prefs,
                                updateState = updateState,
                                strings = strings,
                                onLanguageChange = { vm.updateLanguage(it) },
                                onBufferChange = { vm.setBufferProfile(it) },
                                onUpdatePrefs = { vm.updatePrefs(it) },
                                onLaunchScreensaver = { vm.setScreensaverActive(true) },
                                onCheckUpdates = { vm.checkForUpdates() },
                                onOpenRelease = { vm.openReleaseLink(context, it) }
                            )
                        }
                    }
                }
            }
        }

        // Detail Bottom Sheet
        detailItem?.let { item ->
            MediaDetailSheet(
                item = item,
                episodes = episodes,
                strings = strings,
                onDismiss = { vm.closeDetails() },
                onPlay = { ep, nextEp -> vm.playMedia(item, episode = ep, nextEpisode = nextEp) },
                onToggleFavorite = { vm.toggleFavorite(item) },
                onShare = { vm.shareStream(context, item) }
            )
        }

        // Exit Confirmation Dialog
        if (showExitDialog) {
            ExitConfirmationDialog(
                isArabic = strings.isArabic,
                onConfirm = { activity?.finish() },
                onDismiss = { showExitDialog = false }
            )
        }
    }
}

@Composable
private fun ExitConfirmationDialog(
    isArabic: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Text(
                text = if (isArabic) "تأكيد الخروج" else "Exit Application",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isArabic) {
                    "هل أنت متأكد من أنك تريد الخروج من التطبيق؟"
                } else {
                    "Are you sure you want to exit the app?"
                },
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson, contentColor = Color.White)
            ) {
                Text(if (isArabic) "نعم، خروج" else "Exit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel", color = TextPrimary)
            }
        }
    )
}
