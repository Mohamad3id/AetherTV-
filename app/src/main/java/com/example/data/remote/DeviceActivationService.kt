package com.example.data.remote

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class DeviceIdentity(
    val macAddress: String,
    val deviceKey: String
)

data class DeviceActivationResult(
    val status: String, // "approved", "pending", "blocked", "not_found"
    val serverName: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val allowManualEntry: Boolean = true,
    val message: String = ""
)

/**
 * Generates a deterministic app-scoped MAC-style address & Device Key (no privileged permissions)
 * and communicates with the Render Admin Panel for direct device activation / provisioning.
 */
class DeviceActivationService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    fun getDeviceIdentity(context: Context): DeviceIdentity {
        val rawId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "aethertv-fallback-device" }

        val digest = MessageDigest.getInstance("SHA-256").digest(rawId.toByteArray())
        val hex = digest.joinToString("") { "%02X".format(it) }
        val mac = listOf(
            hex.substring(0, 2),
            hex.substring(2, 4),
            hex.substring(4, 6),
            hex.substring(6, 8),
            hex.substring(8, 10),
            hex.substring(10, 12)
        ).joinToString(":")
        val key = "${hex.substring(12, 16)}-${hex.substring(16, 20)}"
        return DeviceIdentity(macAddress = mac, deviceKey = key)
    }

    suspend fun registerAndCheckActivation(
        panelBaseUrl: String,
        identity: DeviceIdentity
    ): Result<DeviceActivationResult> = withContext(Dispatchers.IO) {
        val cleanBase = panelBaseUrl.trim().trimEnd('/')
        if (cleanBase.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing admin panel URL"))
        }
        val normalized = if (!cleanBase.startsWith("http://") && !cleanBase.startsWith("https://")) {
            "https://$cleanBase"
        } else cleanBase

        try {
            // Register device first (idempotent on server)
            val payload = JSONObject().apply {
                put("mac", identity.macAddress)
                put("deviceKey", identity.deviceKey)
            }.toString()
            val regReq = Request.Builder()
                .url("$normalized/api/devices/register")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            runCatching { httpClient.newCall(regReq).execute().close() }

            // Query activation status
            val encMac = URLEncoder.encode(identity.macAddress, "UTF-8")
            val encKey = URLEncoder.encode(identity.deviceKey, "UTF-8")
            val req = Request.Builder()
                .url("$normalized/api/devices/activate?mac=$encMac&key=$encKey")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                Result.success(
                    DeviceActivationResult(
                        status = json.optString("status", "pending"),
                        serverName = json.optString("serverName", ""),
                        serverUrl = json.optString("serverUrl", ""),
                        username = json.optString("username", ""),
                        password = json.optString("password", ""),
                        m3uUrl = json.optString("m3uUrl", ""),
                        allowManualEntry = json.optBoolean("allowManualEntry", true),
                        message = json.optString("message", "")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
