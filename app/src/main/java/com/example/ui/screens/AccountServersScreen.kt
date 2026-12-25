package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ServerProfile
import com.example.data.model.ServerType
import com.example.data.model.SyncState
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountServersScreen(
    servers: List<ServerProfile>,
    syncState: SyncState,
    renderPanelUrl: String,
    strings: AppStrings,
    onAddXtream: (String, String, String, String, String) -> Unit,
    onAddM3u: (String, String, String) -> Unit,
    onSyncServer: (ServerProfile) -> Unit,
    onActivateServer: (String) -> Unit,
    onDeleteServer: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenLoginScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showXtreamDialog by remember { mutableStateOf(false) }
    var showM3uDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("servers_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.serversTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (strings.isArabic) {
                    "إدارة سيرفرات Xtream Codes وقوائم M3U الضخمة ومتابعة حالة الاشتراكات والاتصالات."
                } else {
                    "Manage Xtream Codes servers, massive M3U playlists, subscription expiry, and active connections."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Action buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showXtreamDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_xtream_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (strings.isArabic) "سيرفر Xtream" else "Xtream Server")
                }
                OutlinedButton(
                    onClick = { showM3uDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_m3u_button")
                ) {
                    Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (strings.isArabic) "قائمة M3U" else "M3U Playlist")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenLoginScreen,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CinemaGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("switch_account_login_button")
            ) {
                Text(if (strings.isArabic) "فتح شاشة تسجيل الدخول / تبديل الحساب" else "Open Login Screen / Switch Account")
            }
        }

        // Sync progress bar
        if (syncState.isSyncing) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CinemaGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(syncState.progressMessage, color = CinemaGold, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            color = CinemaCrimson,
                            trackColor = ObsidianElevated,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Connected Servers List
        items(servers, key = { it.id }) { server ->
            ServerCard(
                server = server,
                strings = strings,
                onSync = { onSyncServer(server) },
                onActivate = { onActivateServer(server.id) },
                onDelete = { onDeleteServer(server.id) }
            )
        }

        // Companion Render Admin & Reseller Dashboard Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Dashboard, contentDescription = null, tint = CinemaGold)
                        Text(
                            text = if (strings.isArabic) "لوحة تحكم الموزعين والمشتركين (Render)" else "Admin & Reseller Panel (Render)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (strings.isArabic) {
                            "ملفات لوحة التحكم الكاملة جاهزة داخل مجلد render-admin-panel في المشروع للنشر الفوري على Render وإدارة الاشتراكات والتحديثات."
                        } else {
                            "Full Node.js admin dashboard included under render-admin-panel/ in the repository for one-click Render deployment."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (renderPanelUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenUrl(renderPanelUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.openAdminPanel, color = CinemaGold)
                        }
                    }
                }
            }
        }
    }

    if (showXtreamDialog) {
        AddXtreamDialog(
            strings = strings,
            defaultAdminUrl = renderPanelUrl,
            onDismiss = { showXtreamDialog = false },
            onSubmit = { name, url, user, pass, admin ->
                onAddXtream(name, url, user, pass, admin)
                showXtreamDialog = false
            }
        )
    }

    if (showM3uDialog) {
        AddM3uDialog(
            strings = strings,
            defaultAdminUrl = renderPanelUrl,
            onDismiss = { showM3uDialog = false },
            onSubmit = { name, url, admin ->
                onAddM3u(name, url, admin)
                showM3uDialog = false
            }
        )
    }
}

@Composable
private fun ServerCard(
    server: ServerProfile,
    strings: AppStrings,
    onSync: () -> Unit,
    onActivate: () -> Unit,
    onDelete: () -> Unit
) {
    val expText = server.expiryDate?.let {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it))
    } ?: if (strings.isArabic) "غير محدود" else "Unlimited"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (server.isActive) 1.5.dp else 1.dp,
                color = if (server.isActive) LiveEmerald else ObsidianBorder,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (server.type == ServerType.XTREAM) Icons.Rounded.Dns else Icons.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = if (server.isActive) LiveEmerald else TextSecondary
                    )
                    Column {
                        Text(server.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${server.type.name} • ${server.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (server.isActive) LiveEmerald else TextSecondary
                        )
                    }
                }
                if (server.isActive) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = strings.activeServer, tint = LiveEmerald)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatChip(if (strings.isArabic) "أفلام" else "Movies", "${server.totalMovies}")
                StatChip(if (strings.isArabic) "مسلسلات" else "Series", "${server.totalSeries}")
                StatChip(if (strings.isArabic) "قنوات" else "Live", "${server.totalLive}")
                StatChip(if (strings.isArabic) "اتصالات" else "Cons", "${server.activeConnections}/${server.maxConnections}")
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = (if (strings.isArabic) "تاريخ الانتهاء: " else "Expiry: ") + expText,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!server.isActive) {
                    Button(
                        onClick = onActivate,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (strings.isArabic) "تفعيل" else "Activate", color = TextPrimary)
                    }
                }
                Button(
                    onClick = onSync,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.syncNow)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AddXtreamDialog(
    strings: AppStrings,
    defaultAdminUrl: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf(com.example.data.repository.DEFAULT_XTREAM_SERVER_URL) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var adminUrl by remember { mutableStateOf(defaultAdminUrl) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CinemaCrimson,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(strings.addXtream, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (strings.isArabic) "اسم السيرفر" else "Server Name") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("http://host:port") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text(if (strings.isArabic) "اسم المستخدم" else "Username") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text(if (strings.isArabic) "كلمة المرور" else "Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, colors = fieldColors)
                OutlinedTextField(value = adminUrl, onValueChange = { adminUrl = it }, label = { Text("Render Panel URL (Optional)") }, singleLine = true, colors = fieldColors)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (host.isNotBlank() && user.isNotBlank()) onSubmit(name, host, user, pass, adminUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson)
            ) {
                Text(strings.syncNow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (strings.isArabic) "إلغاء" else "Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun AddM3uDialog(
    strings: AppStrings,
    defaultAdminUrl: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var adminUrl by remember { mutableStateOf(defaultAdminUrl) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CinemaCrimson,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(strings.addM3u, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (strings.isArabic) "اسم القائمة" else "Playlist Name") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = m3uUrl, onValueChange = { m3uUrl = it }, label = { Text("https://.../playlist.m3u8") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = adminUrl, onValueChange = { adminUrl = it }, label = { Text("Render Panel URL (Optional)") }, singleLine = true, colors = fieldColors)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (m3uUrl.isNotBlank()) onSubmit(name, m3uUrl, adminUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson)
            ) {
                Text(strings.syncNow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (strings.isArabic) "إلغاء" else "Cancel", color = TextSecondary) }
        }
    )
}
