package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SyncState
import com.example.data.repository.DEFAULT_XTREAM_SERVER_URL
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

@Composable
fun LoginScreen(
    appBrandName: String,
    strings: AppStrings,
    syncState: SyncState,
    onLanguageChange: (String) -> Unit,
    onLoginXtream: (serverName: String, baseUrl: String, username: String, password: String) -> Unit,
    onLoginM3u: (serverName: String, m3uUrl: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var useM3uMode by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(DEFAULT_XTREAM_SERVER_URL) }
    var serverName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ObsidianElevated,
        unfocusedContainerColor = ObsidianElevated,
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
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF150A0E),
                        ObsidianBg,
                        ObsidianBg
                    )
                )
            )
            .testTag("login_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Top-end Language toggle
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianCard)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                .clickable { onLanguageChange(if (strings.isArabic) "en" else "ar") }
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand emblem
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(CinemaCrimson),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = serverName.trim().ifBlank { appBrandName },
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (strings.isArabic) {
                    "أدخل بيانات اشتراكك للاتصال بالسيرفر وعرض المحتوى"
                } else {
                    "Enter your account credentials to connect to your server"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Login Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mode Switcher (Xtream / M3U)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !useM3uMode,
                            onClick = {
                                useM3uMode = false
                                validationError = null
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Xtream Codes") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = ObsidianElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = useM3uMode,
                            onClick = {
                                useM3uMode = true
                                validationError = null
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("M3U Link") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = ObsidianElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Server display name (updates app name after login)
                    OutlinedTextField(
                        value = serverName,
                        onValueChange = { serverName = it },
                        label = {
                            Text(
                                if (strings.isArabic) "اسم السيرفر / اسم التطبيق (اختياري)" else "Server / App Name (optional)"
                            )
                        },
                        placeholder = {
                            Text(
                                if (strings.isArabic) "سيُجلب تلقائياً من السيرفر إذا تُرك فارغاً" else "Auto-detected from server if left blank",
                                color = TextSecondary.copy(alpha = 0.6f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_server_name_input")
                    )

                    if (!useM3uMode) {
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
                            onValueChange = {
                                username = it
                                validationError = null
                            },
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
                            onValueChange = {
                                password = it
                                validationError = null
                            },
                            label = { Text(if (strings.isArabic) "كلمة المرور" else "Password") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextSecondary) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (strings.isArabic) "إظهار كلمة المرور" else "Toggle password visibility",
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
                    } else {
                        OutlinedTextField(
                            value = m3uUrl,
                            onValueChange = {
                                m3uUrl = it
                                validationError = null
                            },
                            label = { Text(if (strings.isArabic) "رابط قائمة M3U" else "M3U Playlist URL") },
                            placeholder = { Text("http://.../get.php?username=...&type=m3u_plus") },
                            leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = CinemaGold) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_m3u_input")
                        )
                    }

                    val shownError = validationError ?: syncState.lastError
                    if (!shownError.isNullOrBlank() && !syncState.isSyncing) {
                        Text(
                            text = shownError,
                            color = CinemaCrimson,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (syncState.isSyncing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = CinemaGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(syncState.progressMessage, color = CinemaGold, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        enabled = !syncState.isSyncing,
                        onClick = {
                            if (!useM3uMode) {
                                if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
                                    validationError = if (strings.isArabic) {
                                        "يرجى إدخال رابط السيرفر واسم المستخدم وكلمة المرور"
                                    } else {
                                        "Please enter server URL, username, and password"
                                    }
                                    return@Button
                                }
                                onLoginXtream(serverName, serverUrl, username, password)
                            } else {
                                if (m3uUrl.isBlank()) {
                                    validationError = if (strings.isArabic) {
                                        "يرجى إدخال رابط قائمة M3U"
                                    } else {
                                        "Please enter an M3U playlist URL"
                                    }
                                    return@Button
                                }
                                onLoginM3u(serverName, m3uUrl)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusable()
                            .testTag("login_submit_button")
                    ) {
                        Text(
                            text = if (syncState.isSyncing) {
                                if (strings.isArabic) "جارٍ الاتصال والمزامنة..." else "Connecting & syncing..."
                            } else {
                                if (strings.isArabic) "تسجيل الدخول والاتصال" else "Sign In & Connect"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (strings.isArabic) {
                    "عند تسجيل الدخول باسم المستخدم وكلمة المرور، يتحدث اسم التطبيق تلقائياً ليطابق اسم السيرفر."
                } else {
                    "After signing in, the app branding automatically updates to match your server name."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
