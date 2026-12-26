package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.ServerProfile
import com.example.data.model.SyncState
import com.example.data.model.WatchHistoryEntity
import com.example.data.remote.WeatherInfo
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.QualityBadgePill
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    appBrandName: String,
    strings: AppStrings,
    activeServer: ServerProfile?,
    weatherInfo: WeatherInfo?,
    syncState: SyncState,
    latestAdditions: List<MediaItemEntity>,
    movies: List<MediaItemEntity>,
    series: List<MediaItemEntity>,
    liveChannels: List<MediaItemEntity>,
    favorites: List<MediaItemEntity>,
    watchHistory: List<WatchHistoryEntity>,
    autoPlayPreviews: Boolean,
    isWideScreen: Boolean,
    onPlay: (MediaItemEntity) -> Unit,
    onOpenDetails: (MediaItemEntity) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onLaunchScreensaver: () -> Unit,
    onNavigateLive: () -> Unit,
    onNavigateMovies: () -> Unit,
    onNavigateSeries: () -> Unit,
    onNavigateFavorites: () -> Unit,
    onRefreshServer: () -> Unit,
    onRefreshWeather: () -> Unit,
    onNavigateSettings: () -> Unit,
    onRequestExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Latest movies & series for fullscreen hero carousel
    val heroCandidates = remember(latestAdditions, movies, series) {
        val vod = latestAdditions.filter { it.mediaType != MediaType.LIVE }
        (vod.ifEmpty { movies + series }.ifEmpty { latestAdditions }).take(15)
    }
    var heroIndex by remember { mutableIntStateOf(0) }
    if (heroIndex >= heroCandidates.size && heroCandidates.isNotEmpty()) {
        heroIndex = 0
    }

    LaunchedEffect(heroCandidates.size, autoPlayPreviews) {
        if (autoPlayPreviews && heroCandidates.size > 1) {
            while (true) {
                delay(9000)
                heroIndex = (heroIndex + 1) % heroCandidates.size
            }
        }
    }

    // Live clock
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    LaunchedEffect(strings.isArabic) {
        val locale = if (strings.isArabic) Locale("ar") else Locale.US
        val timeFmt = SimpleDateFormat("HH:mm", locale)
        val dateFmt = SimpleDateFormat("EEE, d MMM", locale)
        while (true) {
            val now = Date()
            currentTime = timeFmt.format(now)
            currentDate = dateFmt.format(now)
            delay(15_000L)
        }
    }

    val expiryLabel = remember(activeServer?.expiryDate, strings.isArabic) {
        val exp = activeServer?.expiryDate
        if (exp == null || exp <= 0L) {
            if (strings.isArabic) "غير محدود" else "Unlimited"
        } else {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(exp))
            val daysLeft = ((exp - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
            if (strings.isArabic) "$fmt ($daysLeft يوم)" else "$fmt (${daysLeft}d)"
        }
    }

    val heroItem = heroCandidates.getOrNull(heroIndex)
    val cardWidth = if (isWideScreen) 236.dp else 196.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // FULLSCREEN HERO SHOWCASE + HUD + PRIMARY QUICK DOCK
        item(key = "fullscreen_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWideScreen) 640.dp else 660.dp)
            ) {
                // Fullscreen Backdrop Artwork
                if (heroItem != null) {
                    Crossfade(
                        targetState = heroItem,
                        animationSpec = tween(700),
                        label = "heroBackdropFade",
                        modifier = Modifier.fillMaxSize()
                    ) { current ->
                        MediaArtwork(
                            posterUrl = current.backdropUrl.ifBlank { current.posterUrl },
                            localDrawableKey = current.localDrawableRes,
                            contentDescription = current.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF1A0E12), ObsidianBg))
                            )
                    )
                }

                // Multi-layered cinematic scrims for razor-sharp readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to ObsidianBg.copy(alpha = 0.86f),
                                0.24f to ObsidianBg.copy(alpha = 0.25f),
                                0.52f to ObsidianBg.copy(alpha = 0.30f),
                                0.82f to ObsidianBg.copy(alpha = 0.90f),
                                1f to ObsidianBg
                            )
                        )
                )

                // TOP HUD BAR: Brand, Clock, Weather, Subscription Expiry, Screensaver, Settings, Exit
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Server / App Brand Name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CinemaCrimson),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Column {
                                Text(
                                    text = appBrandName,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (strings.isArabic) "أحدث إضافات السيرفر" else "Latest Server Additions",
                                    color = CinemaGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Utility buttons: Screensaver, Settings, Exit
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onLaunchScreensaver,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ObsidianCard.copy(alpha = 0.72f))
                                    .testTag("home_screensaver_button")
                            ) {
                                Icon(Icons.Rounded.NightlightRound, contentDescription = strings.screensaver, tint = CinemaGold, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onNavigateSettings,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ObsidianCard.copy(alpha = 0.72f))
                                    .testTag("home_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = strings.navSettings, tint = TextPrimary, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onRequestExit,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CinemaCrimson.copy(alpha = 0.28f))
                                    .border(1.dp, CinemaCrimson.copy(alpha = 0.6f), CircleShape)
                                    .testTag("home_exit_button")
                            ) {
                                Icon(Icons.Rounded.ExitToApp, contentDescription = if (strings.isArabic) "خروج" else "Exit", tint = CinemaCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Status Pills Row: Live Time + Weather + Subscription Expiry
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            HudStatusPill(
                                icon = Icons.Rounded.Schedule,
                                text = "$currentTime • $currentDate",
                                accent = TextPrimary
                            )
                        }
                        item {
                            val weatherText = if (weatherInfo != null) {
                                "${weatherInfo.city}: ${weatherInfo.temperatureC.toInt()}°C • ${weatherInfo.label(strings.isArabic)}"
                            } else {
                                if (strings.isArabic) "الطقس: --°" else "Weather: --°"
                            }
                            HudStatusPill(
                                icon = Icons.Rounded.Cloud,
                                text = weatherText,
                                accent = CinemaCyan,
                                onClick = onRefreshWeather
                            )
                        }
                        item {
                            HudStatusPill(
                                icon = Icons.Rounded.DateRange,
                                text = (if (strings.isArabic) "الاشتراك: " else "Expires: ") + expiryLabel,
                                accent = LiveEmerald
                            )
                        }
                    }
                }

                // PREV / NEXT SLIDE BUTTONS on edges
                if (heroCandidates.size > 1) {
                    IconButton(
                        onClick = {
                            heroIndex = if (heroIndex > 0) heroIndex - 1 else heroCandidates.lastIndex
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 12.dp)
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.62f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .testTag("hero_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = if (strings.isArabic) "السابقة" else "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            heroIndex = (heroIndex + 1) % heroCandidates.size
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp)
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.62f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .testTag("hero_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (strings.isArabic) "التالية" else "Next",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // BOTTOM AREA: Latest Addition Details + Watch Now + Primary Navigation Dock
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (heroItem != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QualityBadgePill(text = heroItem.qualityBadge, containerColor = CinemaCrimson)
                                QualityBadgePill(
                                    text = if (heroItem.mediaType == MediaType.SERIES) strings.navSeries else strings.navMovies,
                                    containerColor = CinemaGold,
                                    contentColor = ObsidianBg
                                )
                                if (heroItem.rating > 0f) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ObsidianBg.copy(alpha = 0.72f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = String.format("%.1f", heroItem.rating),
                                            color = TextPrimary,
                                            fontFamily = OutfitFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = "${heroItem.year} • ${heroItem.category}",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Text(
                                text = heroItem.title,
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (heroItem.synopsis.isNotBlank()) {
                                Text(
                                    text = heroItem.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onPlay(heroItem) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .focusable()
                                        .testTag("hero_watch_now_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (strings.isArabic) "شاهد الآن" else "Watch Now",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onOpenDetails(heroItem) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = ObsidianCard.copy(alpha = 0.82f),
                                        contentColor = TextPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .focusable()
                                        .testTag("hero_details_button")
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.moreInfo)
                                }

                                IconButton(
                                    onClick = { onToggleFavorite(heroItem) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianCard.copy(alpha = 0.82f))
                                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                ) {
                                    Icon(
                                        imageVector = if (heroItem.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = strings.addToList,
                                        tint = if (heroItem.isFavorite) CinemaGold else TextPrimary
                                    )
                                }

                                if (heroCandidates.size > 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "${heroIndex + 1} / ${heroCandidates.size}",
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        // Clean state when server is connected (e.g. MAC awaiting approval)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianCard.copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (strings.isArabic) "لا توجد إضافات متاحة حالياً" else "No additions loaded yet",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (strings.isArabic) "اضغط على تحديث السيرفر لجلب أحدث القنوات والأفلام والمسلسلات" else "Tap Refresh Server to fetch channels, movies, and series",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // PRIMARY HOME ACTION DOCK: Live TV, Movies, Series, Favorites, Refresh Server
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            HomeActionTile(
                                icon = Icons.Rounded.LiveTv,
                                label = if (strings.isArabic) "القنوات" else "Live TV",
                                accent = LiveEmerald,
                                onClick = onNavigateLive,
                                testTag = "dock_live_button"
                            )
                        }
                        item {
                            HomeActionTile(
                                icon = Icons.Rounded.Movie,
                                label = strings.navMovies,
                                accent = CinemaCrimson,
                                onClick = onNavigateMovies,
                                testTag = "dock_movies_button"
                            )
                        }
                        item {
                            HomeActionTile(
                                icon = Icons.Rounded.Tv,
                                label = strings.navSeries,
                                accent = CinemaCyan,
                                onClick = onNavigateSeries,
                                testTag = "dock_series_button"
                            )
                        }
                        item {
                            HomeActionTile(
                                icon = Icons.Rounded.Favorite,
                                label = if (strings.isArabic) "المفضلة" else "Favorites",
                                accent = CinemaGold,
                                badge = if (favorites.isNotEmpty()) "${favorites.size}" else null,
                                onClick = onNavigateFavorites,
                                testTag = "dock_favorites_button"
                            )
                        }
                        item {
                            HomeActionTile(
                                icon = Icons.Rounded.Refresh,
                                label = if (strings.isArabic) "تحديث السيرفر" else "Refresh Server",
                                accent = Color(0xFFA855F7),
                                isLoading = syncState.isSyncing,
                                onClick = onRefreshServer,
                                testTag = "dock_refresh_button"
                            )
                        }
                    }
                }
            }
        }

        // Continue Watching Carousel
        if (watchHistory.isNotEmpty()) {
            item(key = "continue_watching") {
                SectionHeader(title = strings.continueWatching)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(watchHistory, key = { "cw_${it.mediaId}" }) { entry ->
                        ContinueWatchingCard(
                            entry = entry,
                            onClick = { onResumeHistory(entry) },
                            modifier = Modifier.width(cardWidth)
                        )
                    }
                }
            }
        }

        if (movies.isNotEmpty()) {
            item(key = "movies_row") {
                SectionHeader(title = strings.trendingMovies)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(movies.take(25), key = { "mov_${it.id}" }) { item ->
                        MediaPosterCard(
                            item = item,
                            newBadgeText = strings.newBadge,
                            liveBadgeText = strings.liveBadge,
                            onClick = { onOpenDetails(item) },
                            modifier = Modifier.width(cardWidth)
                        )
                    }
                }
            }
        }

        if (series.isNotEmpty()) {
            item(key = "series_row") {
                SectionHeader(title = strings.topSeries)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(series.take(25), key = { "ser_${it.id}" }) { item ->
                        MediaPosterCard(
                            item = item,
                            newBadgeText = strings.newBadge,
                            liveBadgeText = strings.liveBadge,
                            onClick = { onOpenDetails(item) },
                            modifier = Modifier.width(cardWidth)
                        )
                    }
                }
            }
        }

        if (liveChannels.isNotEmpty()) {
            item(key = "live_row") {
                SectionHeader(title = strings.liveChannels)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(liveChannels.take(25), key = { "live_${it.id}" }) { item ->
                        MediaPosterCard(
                            item = item,
                            newBadgeText = strings.newBadge,
                            liveBadgeText = strings.liveBadge,
                            onClick = { onPlay(item) },
                            modifier = Modifier.width(cardWidth)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStatusPill(
    icon: ImageVector,
    text: String,
    accent: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = ObsidianBg.copy(alpha = 0.72f),
        modifier = Modifier
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
            .let { if (onClick != null) it.clickable { onClick() } else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = text,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    badge: String? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard.copy(alpha = 0.90f),
        modifier = Modifier
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .focusable()
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(19.dp))
                }
            }
            Text(
                text = label,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(badge, color = ObsidianBg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CinemaCrimson)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
    }
}
