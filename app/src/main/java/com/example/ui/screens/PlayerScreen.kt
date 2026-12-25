package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.BufferProfile
import com.example.data.model.EpisodeEntity
import com.example.data.model.MediaType
import com.example.ui.ActivePlayback
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private data class TrackOption(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val trackType: Int
)

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    playback: ActivePlayback,
    bufferProfile: BufferProfile,
    autoPlayNext: Boolean,
    strings: AppStrings,
    onClose: () -> Unit,
    onSaveProgress: (Long, Long) -> Unit,
    onPlayNextEpisode: (EpisodeEntity) -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val streamUrl = playback.overrideStreamUrl?.ifBlank { null } ?: playback.item.streamUrl

    // Tuned LoadControl buffers for stutter-free IPTV & large VOD streaming
    val loadControl = remember(bufferProfile) {
        val (minMs, maxMs, playMs, rebufferMs) = when (bufferProfile) {
            BufferProfile.LOW_LATENCY -> listOf(3_000, 15_000, 1_000, 2_000)
            BufferProfile.BALANCED -> listOf(10_000, 45_000, 2_000, 4_000)
            BufferProfile.STABILITY_MAX -> listOf(20_000, 90_000, 3_000, 6_000)
        }
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(minMs, maxMs, playMs, rebufferMs)
            .build()
    }

    val exoPlayer = remember(streamUrl) {
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(streamUrl))
                if (playback.startPositionMs > 0 && playback.item.mediaType != MediaType.LIVE) {
                    seekTo(playback.startPositionMs)
                }
                prepare()
                playWhenReady = true
            }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1L) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var tracksState by remember { mutableStateOf<Tracks>(Tracks.EMPTY) }
    var showNextCountdown by remember { mutableStateOf(false) }
    var nextCountdownSec by remember { mutableIntStateOf(10) }

    BackHandler {
        onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(1L))
        onClose()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED && autoPlayNext && playback.nextEpisode != null) {
                    showNextCountdown = true
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                tracksState = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                errorText = error.localizedMessage ?: "Stream error"
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(1L))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic position tracker & progress save
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(1L)
            tick++
            if (tick % 5 == 0 && playback.item.mediaType != MediaType.LIVE && positionMs > 2000L) {
                onSaveProgress(positionMs, durationMs)
            }
            delay(1000)
        }
    }

    // Auto-hide controls
    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying && !showAudioDialog && !showSubDialog && !showSpeedDialog) {
            delay(4500)
            controlsVisible = false
        }
    }

    // Auto-play next episode countdown
    LaunchedEffect(showNextCountdown) {
        if (showNextCountdown && playback.nextEpisode != null) {
            nextCountdownSec = 10
            while (nextCountdownSec > 0) {
                delay(1000)
                nextCountdownSec--
            }
            playback.nextEpisode?.let { onPlayNextEpisode(it) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { controlsVisible = !controlsVisible }
            .testTag("video_player_screen")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    this.resizeMode = resizeMode
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view -> view.resizeMode = resizeMode },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = CinemaCrimson,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Error recovery banner
        if (errorText != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianElevated.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (strings.isArabic) "تعذر تشغيل البث حالياً" else "Stream interrupted",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = errorText.orEmpty(), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            errorText = null
                            isBuffering = true
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (strings.isArabic) "إعادة المحاولة" else "Retry")
                    }
                }
            }
        }

        // Custom Cinematic Player Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.72f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.85f)
                        )
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(1L))
                                onClose()
                            },
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                        Column {
                            Text(
                                text = playback.item.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                            val subLine = when {
                                playback.item.mediaType == MediaType.LIVE -> strings.liveBadge + " • " + playback.item.qualityBadge
                                playback.episodeTitle.isNotBlank() -> "S${playback.season}E${playback.episode} • ${playback.episodeTitle}"
                                else -> playback.item.qualityBadge
                            }
                            Text(
                                text = subLine,
                                color = if (playback.item.mediaType == MediaType.LIVE) LiveEmerald else TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                            IconButton(onClick = {
                                runCatching {
                                    activity.enterPictureInPictureMode(
                                        PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                    )
                                }
                            }) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White)
                            }
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Cast, contentDescription = strings.shareCast, tint = Color.White)
                        }
                        IconButton(onClick = { isLocked = !isLocked }) {
                            Icon(
                                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = strings.lockControls,
                                tint = if (isLocked) CinemaGold else Color.White
                            )
                        }
                    }
                }

                // Center Controls
                if (!isLocked) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(28.dp)
                    ) {
                        if (playback.item.mediaType != MediaType.LIVE) {
                            IconButton(
                                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Rounded.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(CinemaCrimson)
                                .testTag("player_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        if (playback.item.mediaType != MediaType.LIVE) {
                            IconButton(
                                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs)) },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Rounded.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }

                    // Bottom Scrubber & Pro Tool Row
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        if (playback.item.mediaType != MediaType.LIVE) {
                            Slider(
                                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                onValueChange = { exoPlayer.seekTo(it.toLong()) },
                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = CinemaCrimson,
                                    activeTrackColor = CinemaCrimson,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatTime(positionMs), color = Color.White, fontFamily = OutfitFontFamily, fontSize = 12.sp)
                                Text(formatTime(durationMs), color = TextSecondary, fontFamily = OutfitFontFamily, fontSize = 12.sp)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(LiveEmerald))
                                Text(
                                    text = "${strings.liveBadge} • ${bufferProfile.name}",
                                    color = LiveEmerald,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            PlayerToolButton(Icons.Rounded.Translate, strings.audioTrack) { showAudioDialog = true }
                            PlayerToolButton(Icons.Rounded.Subtitles, strings.subtitles) { showSubDialog = true }
                            PlayerToolButton(Icons.Rounded.Speed, "${speed}x") { showSpeedDialog = true }
                            PlayerToolButton(Icons.Rounded.AspectRatio, strings.aspectRatio) {
                                resizeMode = when (resizeMode) {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            }
                        }
                    }
                }
            }
        }

        // Next Episode Auto-Play Countdown
        if (showNextCountdown && playback.nextEpisode != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianElevated.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .border(1.dp, CinemaCrimson, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(
                            text = if (strings.isArabic) "الحلقة التالية خلال $nextCountdownSec ث" else "Next episode in ${nextCountdownSec}s",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(playback.nextEpisode.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                    }
                    Button(
                        onClick = { onPlayNextEpisode(playback.nextEpisode) },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson)
                    ) {
                        Text(strings.playNow)
                    }
                    TextButton(onClick = { showNextCountdown = false }) {
                        Text(if (strings.isArabic) "إلغاء" else "Cancel", color = TextSecondary)
                    }
                }
            }
        }
    }

    if (showAudioDialog) {
        TrackPickerDialog(
            title = strings.audioTrack,
            tracks = extractTracks(tracksState, C.TRACK_TYPE_AUDIO),
            emptyLabel = if (strings.isArabic) "المسار الافتراضي نشط" else "Default audio track active",
            onDismiss = { showAudioDialog = false },
            onSelect = { opt ->
                applyTrackSelection(exoPlayer, tracksState, opt)
                showAudioDialog = false
            }
        )
    }

    if (showSubDialog) {
        TrackPickerDialog(
            title = strings.subtitles,
            tracks = extractTracks(tracksState, C.TRACK_TYPE_TEXT),
            emptyLabel = if (strings.isArabic) "لا توجد ترجمة مدمجة في هذا البث" else "No embedded subtitles in this stream",
            onDismiss = { showSubDialog = false },
            onSelect = { opt ->
                applyTrackSelection(exoPlayer, tracksState, opt)
                showSubDialog = false
            }
        )
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = ObsidianElevated,
            title = { Text(strings.speed, color = TextPrimary) },
            text = {
                Column {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { value ->
                        TextButton(
                            onClick = {
                                speed = value
                                exoPlayer.setPlaybackSpeed(value)
                                showSpeedDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${value}x",
                                color = if (speed == value) CinemaCrimson else TextPrimary,
                                fontWeight = if (speed == value) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("OK", color = CinemaCrimson) }
            }
        )
    }
}

@Composable
private fun PlayerToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun TrackPickerDialog(
    title: String,
    tracks: List<TrackOption>,
    emptyLabel: String,
    onDismiss: () -> Unit,
    onSelect: (TrackOption) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(title, color = TextPrimary) },
        text = {
            if (tracks.isEmpty()) {
                Text(emptyLabel, color = TextSecondary)
            } else {
                Column {
                    tracks.forEach { opt ->
                        TextButton(onClick = { onSelect(opt) }, modifier = Modifier.fillMaxWidth()) {
                            Text(opt.label, color = TextPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK", color = CinemaCrimson) }
        }
    )
}

private fun extractTracks(tracks: Tracks, type: Int): List<TrackOption> {
    val result = mutableListOf<TrackOption>()
    tracks.groups.forEachIndexed { gIdx, group ->
        if (group.type == type) {
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val lang = fmt.language ?: "und"
                val label = fmt.label ?: lang.uppercase()
                result.add(TrackOption("$label (${tIdx + 1})", gIdx, tIdx, type))
            }
        }
    }
    return result
}

private fun applyTrackSelection(player: ExoPlayer, tracks: Tracks, option: TrackOption) {
    val group = tracks.groups.getOrNull(option.groupIndex) ?: return
    val override = TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .setOverrideForType(override)
        .build()
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
