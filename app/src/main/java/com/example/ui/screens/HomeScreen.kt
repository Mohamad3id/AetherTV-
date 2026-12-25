package com.example.ui.screens

import androidx.compose.animation.Crossfade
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaItemEntity
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntity
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.LatestAdditionsRibbon
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.QualityBadgePill
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    strings: AppStrings,
    latestAdditions: List<MediaItemEntity>,
    movies: List<MediaItemEntity>,
    series: List<MediaItemEntity>,
    liveChannels: List<MediaItemEntity>,
    favorites: List<MediaItemEntity>,
    watchHistory: List<WatchHistoryEntity>,
    profiles: List<UserProfile>,
    activeProfileId: String,
    autoPlayPreviews: Boolean,
    isWideScreen: Boolean,
    onPlay: (MediaItemEntity) -> Unit,
    onOpenDetails: (MediaItemEntity) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onShare: (MediaItemEntity) -> Unit,
    onLaunchScreensaver: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onNavigateServers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heroCandidates = remember(latestAdditions, movies) {
        (latestAdditions.filter { !it.localDrawableRes.isNullOrBlank() || it.posterUrl.isNotBlank() }
            .ifEmpty { movies }).take(4)
    }
    var heroIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(heroCandidates.size, autoPlayPreviews) {
        if (autoPlayPreviews && heroCandidates.size > 1) {
            while (true) {
                delay(7000)
                heroIndex = (heroIndex + 1) % heroCandidates.size
            }
        }
    }

    val heroItem = heroCandidates.getOrNull(heroIndex)
    val cardWidth = if (isWideScreen) 236.dp else 196.dp
    var showProfileMenu by remember { mutableStateOf(false) }
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Hero Showcase Banner with Top Overlay Bar
        item(key = "hero_section") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWideScreen) 430.dp else 400.dp)
            ) {
                if (heroItem != null) {
                    Crossfade(
                        targetState = heroItem,
                        label = "heroCrossfade",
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
                    Box(modifier = Modifier.fillMaxSize().background(ObsidianCard))
                }

                // Cinematic top + bottom gradient fades
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to ObsidianBg.copy(alpha = 0.72f),
                                0.28f to Color.Transparent,
                                0.58f to ObsidianBg.copy(alpha = 0.35f),
                                0.88f to ObsidianBg.copy(alpha = 0.92f),
                                1f to ObsidianBg
                            )
                        )
                )

                // Top Brand & Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(CinemaCrimson),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "AetherTV",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = if (heroItem?.isSampleStream == true) strings.sampleBadge else "PRO STREAMING",
                                fontSize = 10.sp,
                                color = if (heroItem?.isSampleStream == true) CinemaGold else TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onLaunchScreensaver,
                            modifier = Modifier.testTag("launch_screensaver_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightlightRound,
                                contentDescription = strings.screensaver,
                                tint = CinemaGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (heroItem != null) {
                            IconButton(
                                onClick = { onShare(heroItem) },
                                modifier = Modifier.testTag("hero_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cast,
                                    contentDescription = strings.shareCast,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = Color(activeProfile.accentColorHex).copy(alpha = 0.28f),
                                modifier = Modifier
                                    .border(1.5.dp, Color(activeProfile.accentColorHex), CircleShape)
                                    .clickable { showProfileMenu = true }
                                    .testTag("profile_switcher_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = activeProfile.nameAr,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showProfileMenu,
                                onDismissRequest = { showProfileMenu = false },
                                modifier = Modifier.background(ObsidianElevated)
                            ) {
                                profiles.forEach { profile ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (strings.isArabic) profile.nameAr else profile.nameEn,
                                                color = if (profile.id == activeProfileId) CinemaCrimson else TextPrimary,
                                                fontWeight = if (profile.id == activeProfileId) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSelectProfile(profile.id)
                                            showProfileMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Hero Content Overlay
                if (heroItem != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QualityBadgePill(
                                text = heroItem.qualityBadge,
                                containerColor = CinemaCrimson
                            )
                            if (heroItem.isNew) {
                                QualityBadgePill(
                                    text = strings.newBadge,
                                    containerColor = CinemaGold,
                                    contentColor = ObsidianBg
                                )
                            }
                            if (heroItem.rating > 0f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ObsidianBg.copy(alpha = 0.72f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = CinemaGold,
                                        modifier = Modifier.size(13.dp)
                                    )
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = heroItem.title,
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = heroItem.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onPlay(heroItem) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaCrimson,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .focusable()
                                    .testTag("hero_play_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = strings.playNow, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenDetails(heroItem) },
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ObsidianCard.copy(alpha = 0.78f),
                                    contentColor = TextPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .focusable()
                                    .testTag("hero_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = strings.moreInfo)
                            }
                            IconButton(
                                onClick = { onToggleFavorite(heroItem) },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianCard.copy(alpha = 0.78f))
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                    .testTag("hero_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (heroItem.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = strings.addToList,
                                    tint = if (heroItem.isFavorite) CinemaGold else TextPrimary
                                )
                            }
                        }
                        if (heroCandidates.size > 1) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                heroCandidates.forEachIndexed { idx, _ ->
                                    Box(
                                        modifier = Modifier
                                            .height(3.dp)
                                            .width(if (idx == heroIndex) 26.dp else 10.dp)
                                            .clip(CircleShape)
                                            .background(if (idx == heroIndex) CinemaCrimson else Color.White.copy(alpha = 0.35f))
                                            .clickable { heroIndex = idx }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Latest Additions Ribbon (prominently requested on Home/TV screen!)
        item(key = "latest_ribbon") {
            LatestAdditionsRibbon(
                title = strings.latestAdditionsRibbon,
                items = latestAdditions,
                newBadgeText = strings.newBadge,
                onItemClick = onOpenDetails,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        // Connect private server callout strip if only sample items exist
        if (latestAdditions.all { it.isSampleStream }) {
            item(key = "connect_server_hint") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable { onNavigateServers() }
                        .testTag("connect_server_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isArabic) "تصفح تجريبي جاهز • اربط سيرفرك الخاص الآن" else "Sample Showcase Active • Connect Your Server",
                                style = MaterialTheme.typography.titleSmall,
                                color = CinemaGold
                            )
                            Text(
                                text = if (strings.isArabic) "يدعم Xtream Codes وروابط M3U الضخمة مع مزامنة فائقة السرعة" else "Connect Xtream Codes or large M3U playlists for instant catalog sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (strings.isArabic) "ربط" else "Add",
                            color = CinemaCrimson,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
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

        // My List / Favorites
        if (favorites.isNotEmpty()) {
            item(key = "my_list") {
                SectionHeader(title = strings.myList)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favorites, key = { "fav_${it.id}" }) { item ->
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

        // Featured Movies Row
        item(key = "movies_row") {
            SectionHeader(title = strings.trendingMovies)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(movies, key = { "mov_${it.id}" }) { item ->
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

        // Latest Series Row
        item(key = "series_row") {
            SectionHeader(title = strings.topSeries)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(series, key = { "ser_${it.id}" }) { item ->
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

        // Live Channels Row
        item(key = "live_row") {
            SectionHeader(title = strings.liveChannels)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(liveChannels, key = { "live_${it.id}" }) { item ->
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
