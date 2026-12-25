package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.data.model.EpisodeEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.ui.components.MediaArtwork
import com.example.ui.components.QualityBadgePill
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailSheet(
    item: MediaItemEntity,
    episodes: List<EpisodeEntity>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onPlay: (EpisodeEntity?, EpisodeEntity?) -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        dragHandle = null
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("media_detail_sheet"),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                ) {
                    MediaArtwork(
                        posterUrl = item.backdropUrl.ifBlank { item.posterUrl },
                        localDrawableKey = item.localDrawableRes,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.6f to Color.Black.copy(alpha = 0.25f),
                                    1f to ObsidianSurface
                                )
                            )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cdBackSafe(), tint = Color.White)
                    }
                    QualityBadgePill(
                        text = item.qualityBadge,
                        containerColor = CinemaCrimson,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    if (item.originalTitle.isNotBlank()) {
                        Text(
                            text = item.originalTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.rating > 0f) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = String.format("%.1f", item.rating),
                                    color = CinemaGold,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text("${item.year}", color = TextSecondary, fontFamily = OutfitFontFamily)
                        Text("• ${item.category}", color = TextSecondary)
                        if (item.durationMinutes > 0) {
                            Text("• ${item.durationMinutes} min", color = TextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    // Audio & Subtitle chips
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianCard,
                            modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                Text(item.audioLanguages.uppercase(), color = TextPrimary, fontSize = 11.sp, fontFamily = OutfitFontFamily)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianCard,
                            modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                Text(item.subtitleLanguages.uppercase(), color = TextPrimary, fontSize = 11.sp, fontFamily = OutfitFontFamily)
                            }
                        }
                        if (item.isSampleStream) {
                            QualityBadgePill(
                                text = strings.sampleBadge,
                                containerColor = CinemaGold.copy(alpha = 0.2f),
                                contentColor = CinemaGold
                            )
                        }
                    }

                    if (item.epgNow.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("EPG: ${item.epgNow}", color = LiveEmerald, fontWeight = FontWeight.SemiBold)
                        if (item.epgNext.isNotBlank()) {
                            Text("Next: ${item.epgNext}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onPlay(episodes.firstOrNull(), episodes.getOrNull(1)) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("detail_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.playNow, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCard)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = strings.addToList,
                                tint = if (item.isFavorite) CinemaGold else TextPrimary
                            )
                        }
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCard)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = strings.shareCast, tint = TextPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = item.synopsis.ifBlank { if (strings.isArabic) "بث مباشر وعالي الجودة من سيرفرك المتصل." else "High-definition stream from your connected server." },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            }

            // Series Episodes List
            if (item.mediaType == MediaType.SERIES && episodes.isNotEmpty()) {
                item {
                    Text(
                        text = strings.episodesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
                    )
                }
                itemsIndexed(episodes, key = { _, ep -> ep.id }) { index, ep ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable { onPlay(ep, episodes.getOrNull(index + 1)) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CinemaCrimson.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${ep.episodeNumber}",
                                    color = CinemaCrimson,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "S${ep.seasonNumber}E${ep.episodeNumber} • ${ep.title}",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ep.overview.isNotBlank()) {
                                    Text(
                                        text = ep.overview,
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = strings.playNow, tint = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

private fun AppStrings.cdBackSafe(): String = if (isArabic) "إغلاق" else "Close"
