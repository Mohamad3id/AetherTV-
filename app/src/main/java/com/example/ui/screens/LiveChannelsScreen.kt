package com.example.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.MediaItemEntity
import com.example.ui.components.MediaArtwork
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Live TV Channels Screen with:
 * - Server-ordered Bouquets (categories) list
 * - Server-ordered Channels list with quick favorite toggle
 * - Auto-adaptive Mini Live Preview Player (auto resolution selection + fast stable buffering)
 */
@Composable
fun LiveChannelsScreen(
    bouquets: List<CategoryEntity>,
    channels: List<MediaItemEntity>,
    selectedBouquet: String,
    searchQuery: String,
    onlyFavorites: Boolean,
    bufferProfile: BufferProfile,
    strings: AppStrings,
    isWideScreen: Boolean,
    onSelectBouquet: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleOnlyFavorites: (Boolean) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onOpenFullscreen: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewChannel by remember { mutableStateOf<MediaItemEntity?>(null) }

    // Automatically select first channel if none selected yet
    LaunchedEffect(channels) {
        if (previewChannel == null && channels.isNotEmpty()) {
            previewChannel = channels.first()
        } else if (previewChannel != null) {
            // Keep favorite flag synced reactively
            channels.firstOrNull { it.id == previewChannel?.id }?.let { updated ->
                if (updated != previewChannel) previewChannel = updated
            }
        }
    }

    if (isWideScreen) {
        // Google TV / Tablet 3-Pane Split: Bouquets | Channels | Mini Live Preview
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(12.dp)
                .testTag("live_channels_screen"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pane 1: Bouquets List
            Column(
                modifier = Modifier
                    .width(220.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = if (strings.isArabic) "الباقات" else "Bouquets",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
                BouquetVerticalList(
                    bouquets = bouquets,
                    selectedBouquet = selectedBouquet,
                    onlyFavorites = onlyFavorites,
                    strings = strings,
                    onSelectBouquet = onSelectBouquet,
                    onToggleOnlyFavorites = onToggleOnlyFavorites
                )
            }

            // Pane 2: Channels List
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                LiveSearchBar(searchQuery, strings, onSearchQueryChange)
                Spacer(modifier = Modifier.height(8.dp))
                ChannelsVerticalList(
                    channels = channels,
                    selectedChannelId = previewChannel?.id,
                    strings = strings,
                    onSelectChannel = { previewChannel = it },
                    onToggleFavorite = onToggleFavorite,
                    onOpenFullscreen = onOpenFullscreen
                )
            }

            // Pane 3: Auto-Adaptive Mini Live Preview Player
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniLivePreviewCard(
                    channel = previewChannel,
                    bufferProfile = bufferProfile,
                    strings = strings,
                    onToggleFavorite = { previewChannel?.let(onToggleFavorite) },
                    onFullscreen = { previewChannel?.let(onOpenFullscreen) }
                )
            }
        }
    } else {
        // Mobile Compact Layout: Pinned Mini Preview Player -> Bouquets Chips -> Vertical Channels List
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(top = 8.dp)
                .testTag("live_channels_screen")
        ) {
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                MiniLivePreviewCard(
                    channel = previewChannel,
                    bufferProfile = bufferProfile,
                    strings = strings,
                    onToggleFavorite = { previewChannel?.let(onToggleFavorite) },
                    onFullscreen = { previewChannel?.let(onOpenFullscreen) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = !onlyFavorites && selectedBouquet == "ALL",
                        onClick = {
                            onToggleOnlyFavorites(false)
                            onSelectBouquet("ALL")
                        },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaCrimson,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = { onToggleOnlyFavorites(!onlyFavorites) },
                        leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (strings.isArabic) "المفضلة" else "Favorites") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = ObsidianBg,
                            selectedLeadingIconColor = ObsidianBg,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
                items(bouquets, key = { it.id }) { cat ->
                    FilterChip(
                        selected = !onlyFavorites && selectedBouquet == cat.name,
                        onClick = {
                            onToggleOnlyFavorites(false)
                            onSelectBouquet(cat.name)
                        },
                        label = { Text(cat.name, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaCrimson,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                LiveSearchBar(searchQuery, strings, onSearchQueryChange)
            }
            Spacer(modifier = Modifier.height(6.dp))
            ChannelsVerticalList(
                channels = channels,
                selectedChannelId = previewChannel?.id,
                strings = strings,
                onSelectChannel = { previewChannel = it },
                onToggleFavorite = onToggleFavorite,
                onOpenFullscreen = onOpenFullscreen,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
private fun BouquetVerticalList(
    bouquets: List<CategoryEntity>,
    selectedBouquet: String,
    onlyFavorites: Boolean,
    strings: AppStrings,
    onSelectBouquet: (String) -> Unit,
    onToggleOnlyFavorites: (Boolean) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            BouquetRowItem(
                label = strings.allCategories,
                selected = !onlyFavorites && selectedBouquet == "ALL",
                onClick = {
                    onToggleOnlyFavorites(false)
                    onSelectBouquet("ALL")
                }
            )
        }
        item {
            BouquetRowItem(
                label = if (strings.isArabic) "★ القنوات المفضلة" else "★ Favorite Channels",
                selected = onlyFavorites,
                accent = CinemaGold,
                onClick = { onToggleOnlyFavorites(true) }
            )
        }
        items(bouquets, key = { it.id }) { cat ->
            BouquetRowItem(
                label = cat.name,
                selected = !onlyFavorites && selectedBouquet == cat.name,
                onClick = {
                    onToggleOnlyFavorites(false)
                    onSelectBouquet(cat.name)
                }
            )
        }
    }
}

@Composable
private fun BouquetRowItem(
    label: String,
    selected: Boolean,
    accent: Color = CinemaCrimson,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.25f) else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .focusable()
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) TextPrimary else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun LiveSearchBar(
    query: String,
    strings: AppStrings,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(if (strings.isArabic) "ابحث عن قناة..." else "Search channel...", color = TextSecondary) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = null, tint = TextSecondary)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianElevated,
            unfocusedContainerColor = ObsidianElevated,
            focusedBorderColor = CinemaCrimson,
            unfocusedBorderColor = ObsidianBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ChannelsVerticalList(
    channels: List<MediaItemEntity>,
    selectedChannelId: String?,
    strings: AppStrings,
    onSelectChannel: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onOpenFullscreen: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (channels.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(strings.noResults, color = TextSecondary)
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        itemsIndexed(channels, key = { _, ch -> ch.id }) { idx, ch ->
            val selected = ch.id == selectedChannelId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) CinemaCrimson.copy(alpha = 0.22f) else ObsidianElevated.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) CinemaCrimson else ObsidianBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .focusable()
                    .clickable {
                        if (selected) onOpenFullscreen(ch) else onSelectChannel(ch)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${idx + 1}",
                        fontFamily = OutfitFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) CinemaGold else TextSecondary,
                        modifier = Modifier.width(30.dp)
                    )
                    MediaArtwork(
                        posterUrl = ch.posterUrl,
                        localDrawableKey = ch.localDrawableRes,
                        contentDescription = ch.title,
                        modifier = Modifier
                            .size(width = 48.dp, height = 34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianBg)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ch.title,
                            color = TextPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ch.epgNow.ifBlank { ch.category },
                            color = if (selected) LiveEmerald else TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(ch) }) {
                        Icon(
                            imageVector = if (ch.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.addToList,
                            tint = if (ch.isFavorite) CinemaGold else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MiniLivePreviewCard(
    channel: MediaItemEntity?,
    bufferProfile: BufferProfile,
    strings: AppStrings,
    onToggleFavorite: () -> Unit,
    onFullscreen: () -> Unit
) {
    val context = LocalContext.current
    var detectedResolution by remember { mutableStateOf("AUTO") }
    var isBuffering by remember { mutableStateOf(false) }
    var streamError by remember { mutableStateOf(false) }

    val loadControl = remember(bufferProfile) {
        val (minMs, maxMs, playMs, rebufferMs) = when (bufferProfile) {
            BufferProfile.LOW_LATENCY -> listOf(2_500, 12_000, 800, 1_500)
            BufferProfile.BALANCED -> listOf(6_000, 30_000, 1_500, 3_000)
            BufferProfile.STABILITY_MAX -> listOf(12_000, 60_000, 2_000, 4_000)
        }
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(minMs, maxMs, playMs, rebufferMs)
            .build()
    }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowVideoNonSeamlessAdaptiveness(true)
                .setForceHighestSupportedBitrate(false) // Adaptive auto quality for zero stutter!
                .build()
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()
            .apply {
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    detectedResolution = "AUTO • ${videoSize.height}p"
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                streamError = true
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(channel?.streamUrl) {
        val url = channel?.streamUrl.orEmpty()
        streamError = false
        detectedResolution = "AUTO"
        if (url.isNotBlank()) {
            exoPlayer.setMediaItem(MediaItem.fromUri(url))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.stop()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
                    .clickable { if (channel != null) onFullscreen() }
            ) {
                if (channel != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(40.dp))
                    }
                }

                if (isBuffering) {
                    CircularProgressIndicator(
                        color = CinemaCrimson,
                        modifier = Modifier.align(Alignment.Center).size(30.dp),
                        strokeWidth = 2.5.dp
                    )
                }

                if (streamError && channel != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBg.copy(alpha = 0.85f))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (strings.isArabic) "انقطع البث مؤقتاً" else "Stream interrupted",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                streamError = false
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (strings.isArabic) "إعادة" else "Retry", fontSize = 11.sp)
                        }
                    }
                }

                // Live + Auto-Resolution badge
                if (channel != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianBg.copy(alpha = 0.78f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(LiveEmerald))
                        Text(
                            text = detectedResolution,
                            color = LiveEmerald,
                            fontFamily = OutfitFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onFullscreen,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.72f))
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen", tint = Color.White)
                    }
                }
            }

            // Channel Meta Strip below mini preview
            if (channel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.title,
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = channel.epgNow.ifBlank { channel.category },
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = strings.addToList,
                                tint = if (channel.isFavorite) CinemaGold else TextSecondary
                            )
                        }
                        IconButton(onClick = onFullscreen) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = strings.playNow, tint = CinemaCrimson)
                        }
                    }
                }
            }
        }
    }
}
