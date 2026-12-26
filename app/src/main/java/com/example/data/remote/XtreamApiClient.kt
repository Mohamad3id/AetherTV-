package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class XtreamAccountInfo(
    val status: String,
    val expiryDateEpochSec: Long?,
    val activeConnections: Int,
    val maxConnections: Int,
    val timezone: String,
    val allowedFormats: List<String>,
    val serverName: String = ""
)

data class XtreamCategory(
    val id: String,
    val name: String
)

data class XtreamStreamItem(
    val id: String,
    val name: String,
    val iconUrl: String,
    val categoryId: String,
    val rating: Float,
    val year: Int,
    val extension: String,
    val addedAtEpochSec: Long,
    val plot: String
)

data class XtreamEpisodeItem(
    val id: String,
    val season: Int,
    val episodeNum: Int,
    val title: String,
    val overview: String,
    val extension: String,
    val durationMinutes: Int,
    val posterUrl: String
)

/**
 * Real Xtream Codes API client using OkHttp + streaming JSON parsing for huge server catalogs.
 */
class XtreamApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
) {
    private fun normalizeBaseUrl(raw: String): String {
        var url = raw.trim().trimEnd('/')
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
        }
        return url
    }

    private fun buildApiUrl(
        baseUrl: String,
        username: String,
        password: String,
        action: String? = null,
        extraParams: Map<String, String> = emptyMap()
    ): String {
        val base = normalizeBaseUrl(baseUrl)
        val encUser = URLEncoder.encode(username, "UTF-8")
        val encPass = URLEncoder.encode(password, "UTF-8")
        val sb = StringBuilder("$base/player_api.php?username=$encUser&password=$encPass")
        if (action != null) {
            sb.append("&action=").append(URLEncoder.encode(action, "UTF-8"))
        }
        extraParams.forEach { (k, v) ->
            sb.append("&").append(k).append("=").append(URLEncoder.encode(v, "UTF-8"))
        }
        return sb.toString()
    }

    private suspend fun executeGet(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AetherTV/1.0 (Android; GoogleTV)")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${response.message}")
            }
            response.body?.string() ?: throw IllegalStateException("Empty response body")
        }
    }

    suspend fun authenticate(baseUrl: String, username: String, password: String): XtreamAccountInfo {
        val body = executeGet(buildApiUrl(baseUrl, username, password))
        val root = JSONObject(body)
        val userInfo = root.optJSONObject("user_info")
            ?: throw IllegalStateException("Invalid Xtream response (missing user_info)")
        val serverInfo = root.optJSONObject("server_info")

        val auth = userInfo.optInt("auth", 0)
        if (auth == 0) {
            throw IllegalStateException("Authentication failed: invalid credentials")
        }

        val expRaw = userInfo.optString("exp_date", "")
        val expEpoch = expRaw.toLongOrNull()
        val formatsArr = userInfo.optJSONArray("allowed_output_formats")
        val formats = buildList {
            if (formatsArr != null) {
                for (i in 0 until formatsArr.length()) {
                    add(formatsArr.optString(i))
                }
            }
        }

        val serverHostFallback = runCatching {
            android.net.Uri.parse(normalizeBaseUrl(baseUrl)).host
        }.getOrNull().orEmpty()
        val parsedServerName = serverInfo?.optString("server_name", "")
            ?.ifBlank { serverInfo.optString("name", "") }
            ?.ifBlank { serverInfo.optString("url", "") }
            ?.ifBlank { serverHostFallback }
            ?: serverHostFallback

        return XtreamAccountInfo(
            status = userInfo.optString("status", "Active"),
            expiryDateEpochSec = expEpoch,
            activeConnections = userInfo.optString("active_cons", "0").toIntOrNull() ?: 0,
            maxConnections = userInfo.optString("max_connections", "1").toIntOrNull() ?: 1,
            timezone = serverInfo?.optString("timezone", "") ?: "",
            allowedFormats = formats,
            serverName = parsedServerName.ifBlank { "AetherTV" }
        )
    }

    suspend fun fetchCategories(
        baseUrl: String,
        username: String,
        password: String,
        action: String
    ): List<XtreamCategory> {
        val body = executeGet(buildApiUrl(baseUrl, username, password, action))
        val arr = JSONArray(body)
        val list = ArrayList<XtreamCategory>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("category_id")
            val name = obj.optString("category_name", "General")
            if (id.isNotBlank()) list.add(XtreamCategory(id, name))
        }
        return list
    }

    suspend fun fetchStreams(
        baseUrl: String,
        username: String,
        password: String,
        action: String,
        idField: String,
        iconField: String,
        defaultExt: String
    ): List<XtreamStreamItem> {
        val body = executeGet(buildApiUrl(baseUrl, username, password, action))
        val arr = JSONArray(body)
        val list = ArrayList<XtreamStreamItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString(idField)
            val name = obj.optString("name", obj.optString("title", "Untitled"))
            if (id.isBlank()) continue
            val rating = obj.optString("rating", obj.optString("rating_5based", "0"))
                .toFloatOrNull() ?: 0f
            val year = obj.optString("year", obj.optString("releaseDate", ""))
                .take(4).toIntOrNull() ?: 2026
            val added = obj.optString("added", obj.optString("last_modified", "0"))
                .toLongOrNull() ?: 0L
            list.add(
                XtreamStreamItem(
                    id = id,
                    name = name,
                    iconUrl = obj.optString(iconField, obj.optString("cover", "")),
                    categoryId = obj.optString("category_id", ""),
                    rating = if (rating > 10f) rating / 10f else rating,
                    year = year,
                    extension = obj.optString("container_extension", defaultExt).ifBlank { defaultExt },
                    addedAtEpochSec = added,
                    plot = obj.optString("plot", "")
                )
            )
        }
        return list
    }

    suspend fun fetchSeriesEpisodes(
        baseUrl: String,
        username: String,
        password: String,
        seriesId: String
    ): List<XtreamEpisodeItem> {
        val body = executeGet(
            buildApiUrl(baseUrl, username, password, "get_series_info", mapOf("series_id" to seriesId))
        )
        val root = JSONObject(body)
        val episodesObj = root.optJSONObject("episodes") ?: return emptyList()
        val result = mutableListOf<XtreamEpisodeItem>()
        val keys = episodesObj.keys()
        while (keys.hasNext()) {
            val seasonKey = keys.next()
            val seasonNum = seasonKey.toIntOrNull() ?: 1
            val epArray = episodesObj.optJSONArray(seasonKey) ?: continue
            for (i in 0 until epArray.length()) {
                val ep = epArray.optJSONObject(i) ?: continue
                val info = ep.optJSONObject("info")
                result.add(
                    XtreamEpisodeItem(
                        id = ep.optString("id"),
                        season = seasonNum,
                        episodeNum = ep.optInt("episode_num", i + 1),
                        title = ep.optString("title", "Episode ${i + 1}"),
                        overview = info?.optString("plot", "") ?: "",
                        extension = ep.optString("container_extension", "mp4").ifBlank { "mp4" },
                        durationMinutes = info?.optInt("duration_secs", 2700)?.div(60) ?: 45,
                        posterUrl = info?.optString("movie_image", "") ?: ""
                    )
                )
            }
        }
        return result.sortedWith(compareBy({ it.season }, { it.episodeNum }))
    }

    fun buildLiveUrl(baseUrl: String, user: String, pass: String, streamId: String, ext: String = "m3u8"): String =
        "${normalizeBaseUrl(baseUrl)}/live/$user/$pass/$streamId.$ext"

    fun buildMovieUrl(baseUrl: String, user: String, pass: String, streamId: String, ext: String = "mp4"): String =
        "${normalizeBaseUrl(baseUrl)}/movie/$user/$pass/$streamId.$ext"

    fun buildSeriesEpisodeUrl(baseUrl: String, user: String, pass: String, episodeId: String, ext: String = "mp4"): String =
        "${normalizeBaseUrl(baseUrl)}/series/$user/$pass/$episodeId.$ext"
}
