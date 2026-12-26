package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WeatherInfo(
    val temperatureC: Double,
    val conditionCode: Int,
    val city: String,
    val isAvailable: Boolean = true
) {
    fun label(isArabic: Boolean): String {
        return when (conditionCode) {
            0 -> if (isArabic) "صافي" else "Clear"
            1, 2, 3 -> if (isArabic) "غائم جزئياً" else "Partly Cloudy"
            45, 48 -> if (isArabic) "ضباب" else "Fog"
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> if (isArabic) "ممطر" else "Rain"
            71, 73, 75, 85, 86 -> if (isArabic) "ثلوج" else "Snow"
            95, 96, 99 -> if (isArabic) "عواصف" else "Storm"
            else -> if (isArabic) "معتدل" else "Fair"
        }
    }
}

/**
 * Fetches real live weather via Open-Meteo (zero API key required) using approximate IP geolocation.
 */
class WeatherService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchCurrentWeather(): WeatherInfo? = withContext(Dispatchers.IO) {
        runCatching {
            // Step 1: Approximate city/lat/lon via public HTTPS ipwho.is (no permissions required)
            var lat = 24.7136
            var lon = 46.6753
            var city = "Riyadh"

            runCatching {
                val geoReq = Request.Builder().url("https://ipwho.is/").build()
                httpClient.newCall(geoReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        if (json.optBoolean("success", false)) {
                            lat = json.optDouble("latitude", lat)
                            lon = json.optDouble("longitude", lon)
                            city = json.optString("city", city).ifBlank { city }
                        }
                    }
                }
            }

            // Step 2: Live weather from Open-Meteo
            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code"
            val req = Request.Builder().url(weatherUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body?.string().orEmpty())
                val current = json.optJSONObject("current") ?: return@runCatching null
                WeatherInfo(
                    temperatureC = current.optDouble("temperature_2m", 0.0),
                    conditionCode = current.optInt("weather_code", 0),
                    city = city,
                    isAvailable = true
                )
            }
        }.getOrNull()
    }
}
