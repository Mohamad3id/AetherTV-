package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.WatchHistoryEntity
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.FocusRingColor
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun resolveLocalDrawable(key: String?): Int {
    return when (key) {
        "img_hero_showcase" -> R.drawable.img_hero_showcase_1798166184874
        "img_poster_action" -> R.drawable.img_poster_action_1798166184304
        "img_poster_drama" -> R.drawable.img_poster_drama_1798166185148
        "img_poster_live" -> R.drawable.img_poster_live_1798166184818
        else -> R.drawable.img_hero_showcase_1798166184874
    }
}

@Composable
fun MediaArtwork(
    posterUrl: String,
    localDrawableKey: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallbackRes = resolveLocalDrawable(localDrawableKey)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(fallbackRes)
    } else {
        null
    }
    val model: Any = if (posterUrl.isNotBlank()) posterUrl else fallbackRes

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        fallback = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun QualityBadgePill(
    text: String,
    containerColor: Color = ObsidianElevated.copy(alpha = 0.88f),
    contentColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
fun LatestAdditionsRibbon(
    title: String,
    items: List<MediaItemEntity>,
    newBadgeText: String,
    onItemClick: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        CinemaCrimson.copy(alpha = 0.16f),
                        ObsidianCard.copy(alpha = 0.92f),
                        ObsidianBg
                    )
                )
            )
            .border(
                width = 1.dp,
                color = CinemaCrimson.copy(alpha = 0.25f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(CinemaCrimson)
            )
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = CinemaGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items.take(12), key = { "ribbon_${it.id}" }) { item ->
                var focused by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(
                    targetValue = if (focused) 1.05f else 1f,
                    animationSpec = spring(stiffness = 400f),
                    label = "ribbonScale"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (focused) FocusRingColor else ObsidianBorder,
                    label = "ribbonBorder"
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianElevated,
                    modifier = Modifier
                        .scale(scale)
                        .border(if (focused) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                        .onFocusChanged { focused = it.isFocused }
                        .focusable()
                        .clickable { onItemClick(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaArtwork(
                            posterUrl = item.posterUrl,
                            localDrawableKey = item.localDrawableRes,
                            contentDescription = item.title,
                            modifier = Modifier
                                .width(54.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (item.mediaType == MediaType.LIVE) "LIVE" else newBadgeText,
                                    color = if (item.mediaType == MediaType.LIVE) LiveEmerald else CinemaGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "• ${item.qualityBadge}",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = OutfitFontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaPosterCard(
    item: MediaItemEntity,
    newBadgeText: String,
    liveBadgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = spring(stiffness = 380f),
        label = "cardScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) FocusRingColor else Color.White.copy(alpha = 0.08f),
        label = "cardBorder"
    )

    Column(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianCard)
                .border(if (focused) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
        ) {
            MediaArtwork(
                posterUrl = item.posterUrl,
                localDrawableKey = item.localDrawableRes,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            // Bottom gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
            )
            // Top badge row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QualityBadgePill(
                    text = item.qualityBadge,
                    containerColor = if (item.mediaType == MediaType.LIVE) CinemaCrimson else ObsidianBg.copy(alpha = 0.8f)
                )
                if (item.isNew && item.mediaType != MediaType.LIVE) {
                    QualityBadgePill(
                        text = newBadgeText,
                        containerColor = CinemaGold,
                        contentColor = ObsidianBg
                    )
                } else if (item.mediaType == MediaType.LIVE) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LiveEmerald.copy(alpha = 0.92f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LiveTv,
                            contentDescription = null,
                            tint = ObsidianBg,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = liveBadgeText,
                            color = ObsidianBg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            // Rating & category at bottom
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.category,
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.rating > 0f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = String.format("%.1f", item.rating),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.mediaType == MediaType.LIVE && item.epgNow.isNotBlank()) {
            Text(
                text = item.epgNow,
                style = MaterialTheme.typography.bodySmall,
                color = LiveEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (item.year > 0) {
            Text(
                text = "${item.year}" + if (item.durationMinutes > 0) " • ${item.durationMinutes}m" else "",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    entry: WatchHistoryEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        label = "cwScale"
    )
    Column(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianCard)
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) FocusRingColor else ObsidianBorder,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            MediaArtwork(
                posterUrl = entry.posterUrl,
                localDrawableKey = entry.localDrawableRes,
                contentDescription = entry.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ObsidianBg.copy(alpha = 0.72f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            LinearProgressIndicator(
                progress = { entry.progressFraction },
                color = CinemaCrimson,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (entry.mediaType == MediaType.SERIES) {
                "S${entry.seasonNumber} E${entry.episodeNumber} • ${(entry.progressFraction * 100).toInt()}%"
            } else {
                "${(entry.progressFraction * 100).toInt()}%"
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
