package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SyncState
import com.example.data.remote.DeviceIdentity
import com.example.data.repository.DEFAULT_XTREAM_SERVER_URL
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

private enum class LoginMode {
    CREDENTIALS,
    MAC_KEY,
    SERVER_DATA
}

private data class PlatformLogoTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun LoginScreen(
    appBrandName: String,
    strings: AppStrings,
    syncState: SyncState,
    deviceIdentity: DeviceIdentity,
    defaultPanelUrl: String,
    macChecking: Boolean,
    macStatusMessage: String?,
    onLanguageChange: (String) -> Unit,
    onLoginXtream: (serverName: String, baseUrl: String, username: String, password: String) -> Unit,
    onLoginM3u: (serverName: String, m3uUrl: String) -> Unit,
    onActivateMac: (panelUrl: String, serverName: String, serverUrl: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(LoginMode.CREDENTIALS) }
    var serverUrl by remember { mutableStateOf(DEFAULT_XTREAM_SERVER_URL) }
    var serverName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var panelUrl by remember(defaultPanelUrl) { mutableStateOf(defaultPanelUrl) }
    var passwordVisible by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ObsidianElevated.copy(alpha = 0.88f),
        unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.72f),
        focusedBorderColor = CinemaCrimson,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = CinemaGold,
        unfocusedLabelColor = TextSecondary
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("login_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Enchanting Animated Global TV Platforms & Channels Logo Wall Background
        AnimatedPlatformBackdrop(modifier = Modifier.fillMaxSize())

        // Soft glowing vignette overlay so login card pops sharply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        0f to ObsidianBg.copy(alpha = 0.56f),
                        0.6f to ObsidianBg.copy(alpha = 0.78f),
                        1f to ObsidianBg.copy(alpha = 0.96f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xCC0D0508),
                        0.45f to Color.Transparent,
                        1f to ObsidianBg.copy(alpha = 0.96f)
                    )
                )
        )

        // Language Toggle (Top-End)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianCard.copy(alpha = 0.88f))
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                .clickable { onLanguageChange(if (strings.isArabic) "en" else "ar") }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
            Text(
                text = if (strings.isArabic) "English" else "العربية",
                color = TextPrimary,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Emblem & Welcome Hero
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(listOf(CinemaCrimson, Color(0xFF8B1520)))
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = serverName.trim().ifBlank { appBrandName },
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(CinemaGold.copy(alpha = 0.14f))
                    .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                Text(
                    text = if (strings.isArabic) {
                        "مرحباً بك في تجربة البث والترفيه السينمائية"
                    } else {
                        "Welcome to Your Cinematic Streaming Hub"
                    },
                    color = CinemaGold,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Frosted Glass Login Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard.copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 3-Way Authentication Mode Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianBg.copy(alpha = 0.72f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LoginModeTab(
                            label = if (strings.isArabic) "الحساب" else "Account",
                            icon = Icons.Rounded.Person,
                            selected = mode == LoginMode.CREDENTIALS,
                            onClick = { mode = LoginMode.CREDENTIALS; validationError = null },
                            modifier = Modifier.weight(1f)
                        )
                        LoginModeTab(
                            label = if (strings.isArabic) "ماك / مفتاح" else "MAC / Key",
                            icon = Icons.Rounded.Key,
                            selected = mode == LoginMode.MAC_KEY,
                            onClick = { mode = LoginMode.MAC_KEY; validationError = null },
                            modifier = Modifier.weight(1f)
                        )
                        LoginModeTab(
                            label = if (strings.isArabic) "بيانات السيرفر" else "Server / M3U",
                            icon = Icons.Rounded.Dns,
                            selected = mode == LoginMode.SERVER_DATA,
                            onClick = { mode = LoginMode.SERVER_DATA; validationError = null },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Common optional server name (renames app dynamically after login!)
                    OutlinedTextField(
                        value = serverName,
                        onValueChange = { serverName = it },
                        label = {
                            Text(
                                if (strings.isArabic) "اسم السيرفر / اسم التطبيق (اختياري)" else "Server / App Name (optional)"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_server_name_input")
                    )

                    AnimatedContent(targetState = mode, label = "loginModeContent") { currentMode ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            when (currentMode) {
                                LoginMode.CREDENTIALS -> {
                                    OutlinedTextField(
                                        value = serverUrl,
                                        onValueChange = { serverUrl = it },
                                        label = { Text(if (strings.isArabic) "رابط السيرفر" else "Server URL") },
                                        leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null, tint = CinemaGold) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_server_url_input")
                                    )
                                    OutlinedTextField(
                                        value = username,
                                        onValueChange = { username = it; validationError = null },
                                        label = { Text(if (strings.isArabic) "اسم المستخدم" else "Username") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = TextSecondary) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_username_input")
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it; validationError = null },
                                        label = { Text(if (strings.isArabic) "كلمة المرور" else "Password") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextSecondary) },
                                        trailingIcon = {
                                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                Icon(
                                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Toggle password",
                                                    tint = TextSecondary
                                                )
                                            }
                                        },
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_password_input")
                                    )
                                }

                                LoginMode.MAC_KEY -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ObsidianBg.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            DeviceInfoCopyRow(
                                                label = "MAC Address",
                                                value = deviceIdentity.macAddress,
                                                onCopy = { copyText(context, "MAC", deviceIdentity.macAddress) }
                                            )
                                            DeviceInfoCopyRow(
                                                label = if (strings.isArabic) "مفتاح الجهاز (Device Key)" else "Device Key",
                                                value = deviceIdentity.deviceKey,
                                                onCopy = { copyText(context, "Device Key", deviceIdentity.deviceKey) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = panelUrl,
                                        onValueChange = { panelUrl = it },
                                        label = { Text(if (strings.isArabic) "رابط لوحة التحكم للتفعيل (Render)" else "Admin Panel URL for Activation") },
                                        placeholder = { Text("https://aethertv-admin-panel.onrender.com") },
                                        leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = LiveEmerald) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_panel_url_input")
                                    )
                                    if (!macStatusMessage.isNullOrBlank()) {
                                        Text(
                                            text = macStatusMessage,
                                            color = CinemaGold,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = if (strings.isArabic) {
                                            "أرسل الماك أدرس ومفتاح الجهاز للوحة التحكم للتفعيل المباشر، وسيتم حفظهما تلقائياً في قائمة السيرفرات."
                                        } else {
                                            "Share MAC & Device Key with your admin panel for direct activation; both are auto-saved to Servers list."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                LoginMode.SERVER_DATA -> {
                                    OutlinedTextField(
                                        value = m3uUrl,
                                        onValueChange = { m3uUrl = it; validationError = null },
                                        label = { Text(if (strings.isArabic) "رابط M3U / M3U Plus أو بيانات السيرفر" else "M3U / M3U Plus Playlist URL") },
                                        placeholder = { Text("http://r9r.link:2082/get.php?username=...") },
                                        leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = CinemaGold) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_m3u_input")
                                    )
                                    OutlinedTextField(
                                        value = panelUrl,
                                        onValueChange = { panelUrl = it },
                                        label = { Text(if (strings.isArabic) "رابط لوحة التحكم (اختياري للتفعيل والتحديثات)" else "Admin Panel URL (optional)") },
                                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = TextSecondary) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    val shownError = validationError ?: syncState.lastError
                    if (!shownError.isNullOrBlank() && !syncState.isSyncing && mode != LoginMode.MAC_KEY) {
                        Text(
                            text = shownError,
                            color = CinemaCrimson,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (syncState.isSyncing || macChecking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = CinemaGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (macChecking) {
                                    if (strings.isArabic) "جارٍ التحقق من التفعيل في لوحة التحكم..." else "Checking panel activation..."
                                } else syncState.progressMessage,
                                color = CinemaGold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        enabled = !syncState.isSyncing && !macChecking,
                        onClick = {
                            when (mode) {
                                LoginMode.CREDENTIALS -> {
                                    if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
                                        validationError = if (strings.isArabic) {
                                            "يرجى إدخال رابط السيرفر واسم المستخدم وكلمة المرور"
                                        } else {
                                            "Please fill server URL, username, and password"
                                        }
                                        return@Button
                                    }
                                    onLoginXtream(serverName, serverUrl, username, password)
                                }
                                LoginMode.MAC_KEY -> {
                                    onActivateMac(panelUrl, serverName, serverUrl)
                                }
                                LoginMode.SERVER_DATA -> {
                                    if (m3uUrl.isBlank()) {
                                        validationError = if (strings.isArabic) {
                                            "يرجى إدخال رابط M3U أو التبديل لخيار الحساب"
                                        } else {
                                            "Please enter an M3U playlist URL"
                                        }
                                        return@Button
                                    }
                                    onLoginM3u(serverName, m3uUrl)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusable()
                            .testTag("login_submit_button")
                    ) {
                        Text(
                            text = when (mode) {
                                LoginMode.CREDENTIALS -> if (strings.isArabic) "تسجيل الدخول وحفظ السيرفر" else "Sign In & Save Server"
                                LoginMode.MAC_KEY -> if (strings.isArabic) "التحقق والتفعيل من لوحة التحكم" else "Verify & Activate via Panel"
                                LoginMode.SERVER_DATA -> if (strings.isArabic) "تحميل القائمة وحفظ السيرفر" else "Import & Save Server"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginModeTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CinemaCrimson else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) Color.White else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DeviceInfoCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, color = TextSecondary, fontSize = 11.sp)
            Text(
                text = value,
                color = LiveEmerald,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 1.sp
            )
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = CinemaGold, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AnimatedPlatformBackdrop(modifier: Modifier = Modifier) {
    val row1 = remember {
        listOf(
            PlatformLogoTile("CINEMA 4K", "HDR10+", Icons.Rounded.Movie, Color(0xFFE63946)),
            PlatformLogoTile("SPORTS UHD", "LIVE 60FPS", Icons.Rounded.SportsSoccer, Color(0xFF10B981)),
            PlatformLogoTile("GLOBAL NEWS", "24/7 LIVE", Icons.Rounded.Public, Color(0xFF38BDF8)),
            PlatformLogoTile("SERIES+", "ORIGINALS", Icons.Rounded.Tv, Color(0xFFF4C430)),
            PlatformLogoTile("LIVE TV", "WORLD", Icons.Rounded.LiveTv, Color(0xFFA855F7)),
            PlatformLogoTile("MUSIC HITS", "DOLBY", Icons.Rounded.MusicNote, Color(0xFFEC4899))
        )
    }
    val row2 = remember { row1.reversed() }

    val transition = rememberInfiniteTransition(label = "logoMarquee")
    val drift1 by transition.animateFloat(
        initialValue = -120f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift1"
    )
    val drift2 by transition.animateFloat(
        initialValue = 120f,
        targetValue = -120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift2"
    )

    Column(
        modifier = modifier.alpha(0.45f),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        LogoMarqueeRow(row1, drift1.dp)
        LogoMarqueeRow(row2, drift2.dp)
        LogoMarqueeRow(row1, (drift1 * 0.7f).dp)
        LogoMarqueeRow(row2, (drift2 * 0.8f).dp)
    }
}

@Composable
private fun LogoMarqueeRow(tiles: List<PlatformLogoTile>, offsetX: androidx.compose.ui.unit.Dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .offset(x = offsetX),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        (tiles + tiles).forEach { tile ->
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                tile.accent.copy(alpha = 0.24f),
                                ObsidianCard.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .border(1.dp, tile.accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(tile.accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(tile.icon, contentDescription = null, tint = tile.accent, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = tile.title,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = tile.subtitle,
                        fontFamily = OutfitFontFamily,
                        fontSize = 9.sp,
                        color = tile.accent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
