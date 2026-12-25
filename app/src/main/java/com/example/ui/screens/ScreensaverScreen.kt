package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaItemEntity
import com.example.ui.components.MediaArtwork
import com.example.ui.components.QualityBadgePill
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fullscreen ambient showcase screensaver highlighting latest movies & series added to the server.
 * Smooth Ken Burns slow zoom + clock + instant Play or Exit.
 */
@Composable
fun ScreensaverScreen(
    items: List<MediaItemEntity>,
    strings: AppStrings,
    onExit: () -> Unit,
    onWatchItem: (MediaItemEntity) -> Unit
) {
    BackHandler { onExit() }

    val showcase = remember(items) { items.take(8) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    val infiniteTransition = rememberInfiniteTransition(label = "kenBurns")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kbScale"
    )

    LaunchedEffect(showcase.size) {
        if (showcase.isNotEmpty()) {
            while (true) {
                delay(7500)
                currentIndex = (currentIndex + 1) % showcase.size
            }
        }
    }

    LaunchedEffect(strings.isArabic) {
        val locale = if (strings.isArabic) Locale("ar") else Locale.US
        val timeFmt = SimpleDateFormat("HH:mm", locale)
        val dateFmt = SimpleDateFormat("EEEE, d MMMM", locale)
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            delay(1000)
        }
    }

    val currentItem = showcase.getOrNull(currentIndex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .clickable { onExit() }
            .testTag("screensaver_overlay")
    ) {
        if (currentItem != null) {
            Crossfade(
                targetState = currentItem,
                animationSpec = tween(1200),
                label = "ssFade",
                modifier = Modifier.fillMaxSize()
            ) { item ->
                MediaArtwork(
                    posterUrl = item.backdropUrl.ifBlank { item.posterUrl },
                    localDrawableKey = item.localDrawableRes,
                    contentDescription = item.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(kenBurnsScale)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianBg.copy(alpha = 0.55f),
                        0.45f to Color.Transparent,
                        1f to ObsidianBg.copy(alpha = 0.92f)
                    )
                )
        )

        // Top Clock & Brand
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianBg.copy(alpha = 0.65f))
                    .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                Text(
                    text = strings.latestAdditionsRibbon,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = clockText,
                    fontFamily = OutfitFontFamily,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = dateText,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Bottom Showcase Info
        if (currentItem != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 34.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QualityBadgePill(text = currentItem.qualityBadge, containerColor = CinemaCrimson)
                    QualityBadgePill(text = strings.newBadge, containerColor = CinemaGold, contentColor = ObsidianBg)
                    if (currentItem.rating > 0f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(15.dp))
                            Text(
                                text = String.format("%.1f", currentItem.rating),
                                color = CinemaGold,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("${currentItem.year} • ${currentItem.category}", color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = currentItem.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentItem.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = { onWatchItem(currentItem) },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.watchNow, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = strings.exitScreensaverHint,
                        color = TextSecondary.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
