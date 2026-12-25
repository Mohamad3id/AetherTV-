package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPreferences
import com.example.data.model.AppUpdateRelease
import com.example.data.model.BufferProfile
import com.example.data.model.UpdateState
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

@Composable
fun SettingsUpdatesScreen(
    prefs: AppPreferences,
    updateState: UpdateState,
    strings: AppStrings,
    onLanguageChange: (String) -> Unit,
    onBufferChange: (BufferProfile) -> Unit,
    onUpdatePrefs: ((AppPreferences) -> AppPreferences) -> Unit,
    onLaunchScreensaver: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenRelease: (AppUpdateRelease) -> Unit,
    modifier: Modifier = Modifier
) {
    var renderUrlDraft by remember(prefs.renderPanelUrl) { mutableStateOf(prefs.renderPanelUrl) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdatePrefs { it.copy(notificationsEnabled = granted) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
        }

        // Language Section
        item {
            SettingsCard(icon = Icons.Rounded.Language, title = strings.languageLabel) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = prefs.language == "ar",
                        onClick = { onLanguageChange("ar") },
                        label = { Text("العربية (RTL)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaCrimson,
                            selectedLabelColor = TextPrimary,
                            containerColor = ObsidianElevated
                        ),
                        modifier = Modifier.testTag("lang_ar_chip")
                    )
                    FilterChip(
                        selected = prefs.language == "en",
                        onClick = { onLanguageChange("en") },
                        label = { Text("English (LTR)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaCrimson,
                            selectedLabelColor = TextPrimary,
                            containerColor = ObsidianElevated
                        ),
                        modifier = Modifier.testTag("lang_en_chip")
                    )
                }
            }
        }

        // Playback & Anti-Stutter Buffer Profile
        item {
            SettingsCard(icon = Icons.Rounded.Speed, title = strings.playbackSection) {
                ToggleRow(strings.autoPlayNext, prefs.autoPlayNext) { checked ->
                    onUpdatePrefs { it.copy(autoPlayNext = checked) }
                }
                ToggleRow(strings.autoPlayPreviews, prefs.autoPlayPreviews) { checked ->
                    onUpdatePrefs { it.copy(autoPlayPreviews = checked) }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.bufferStability, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        BufferProfile.LOW_LATENCY to (if (strings.isArabic) "أقل تأخير" else "Low Latency"),
                        BufferProfile.BALANCED to (if (strings.isArabic) "متوازن" else "Balanced"),
                        BufferProfile.STABILITY_MAX to (if (strings.isArabic) "ثبات أقصى" else "Max Stability")
                    ).forEach { (profile, label) ->
                        FilterChip(
                            selected = prefs.bufferProfile == profile,
                            onClick = { onBufferChange(profile) },
                            label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianElevated
                            )
                        )
                    }
                }
            }
        }

        // Ambient Screensaver
        item {
            SettingsCard(icon = Icons.Rounded.NightlightRound, title = strings.screensaverSection) {
                ToggleRow(strings.enableScreensaver, prefs.screensaverEnabled) { checked ->
                    onUpdatePrefs { it.copy(screensaverEnabled = checked) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onLaunchScreensaver,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("preview_screensaver_button")
                ) {
                    Icon(Icons.Rounded.NightlightRound, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.launchScreensaverNow, color = CinemaGold)
                }
            }
        }

        // Smart Notifications
        item {
            SettingsCard(icon = Icons.Rounded.Notifications, title = strings.notificationsSection) {
                ToggleRow(strings.enableNotifications, prefs.notificationsEnabled) { checked ->
                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onUpdatePrefs { it.copy(notificationsEnabled = checked) }
                    }
                }
            }
        }

        // Update Center & Rollback History
        item {
            SettingsCard(icon = Icons.Rounded.SystemUpdate, title = strings.updateCenter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.currentVersion, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "v${updateState.currentVersionName} (${updateState.currentVersionCode})",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = LiveEmerald
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("stable" to "Stable", "beta" to "Beta").forEach { (ch, label) ->
                            FilterChip(
                                selected = prefs.updateChannel == ch,
                                onClick = { onUpdatePrefs { it.copy(updateChannel = ch) } },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ObsidianBorder,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ObsidianElevated
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = renderUrlDraft,
                    onValueChange = { renderUrlDraft = it },
                    label = { Text(if (strings.isArabic) "رابط لوحة Render للتحديثات" else "Render Update Manifest URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaCrimson,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                ToggleRow(strings.autoCheckUpdates, prefs.autoCheckUpdates) { checked ->
                    onUpdatePrefs { it.copy(autoCheckUpdates = checked) }
                }
                ToggleRow(strings.autoDownloadMetadata, prefs.autoDownloadMetadata) { checked ->
                    onUpdatePrefs { it.copy(autoDownloadMetadata = checked) }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (strings.isArabic) updateState.statusMessageAr else updateState.statusMessageEn,
                    color = if (updateState.hasUpdateAvailable) CinemaGold else TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onUpdatePrefs { it.copy(renderPanelUrl = renderUrlDraft.trim()) }
                        onCheckUpdates()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("check_updates_button")
                ) {
                    if (updateState.isChecking) {
                        CircularProgressIndicator(color = TextPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.checkUpdatesBtn)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                    Text(strings.releaseHistory, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                updateState.releaseHistory.forEach { release ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(
                                1.dp,
                                if (release.isCurrent) LiveEmerald.copy(alpha = 0.5f) else ObsidianBorder,
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "v${release.versionName} • ${release.releaseDate}",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (release.isCurrent) LiveEmerald else TextPrimary
                                )
                                Text(
                                    text = "${release.sizeMb} MB",
                                    fontFamily = OutfitFontFamily,
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (strings.isArabic) release.notesAr else release.notesEn,
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (release.downloadUrl.isNotBlank() && !release.isCurrent) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onOpenRelease(release) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (release.isRollbackTarget) CinemaGold else CinemaCrimson
                                    )
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (release.isRollbackTarget) strings.rollbackTo else strings.downloadUpdate,
                                        color = if (release.isRollbackTarget) CinemaGold else CinemaCrimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = CinemaCrimson, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = CinemaCrimson
            )
        )
    }
}
