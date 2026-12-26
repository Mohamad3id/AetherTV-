package com.example.data.remote

import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Streaming line-by-line M3U / M3U Plus parser designed for huge playlists (50k-200k+ entries).
 * Emits items in batches so memory stays flat while syncing into Room.
 */
class M3uParser(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()
) {
    private val tvgLogoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupTitleRegex = Regex("""group-title="([^"]*)"""")
    private val tvgNameRegex = Regex("""tvg-name="([^"]*)"""")

    suspend fun parseFromUrlBatched(
        url: String,
        serverId: String,
        batchSize: Int = 400,
        onBatch: suspend (List<MediaItemEntity>) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url.trim())
            .header("User-Agent", "AetherTV/1.0 (Android; GoogleTV)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("M3U fetch failed: HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty M3U response")
            body.byteStream().use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024).use { reader ->
                    parseReader(reader, serverId, batchSize, onBatch)
                }
            }
        }
    }

    suspend fun parseRawTextBatched(
        rawM3u: String,
        serverId: String,
        batchSize: Int = 400,
        onBatch: suspend (List<MediaItemEntity>) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        rawM3u.reader().buffered().use { reader ->
            parseReader(reader, serverId, batchSize, onBatch)
        }
    }

    private suspend fun parseReader(
        reader: BufferedReader,
        serverId: String,
        batchSize: Int,
        onBatch: suspend (List<MediaItemEntity>) -> Unit
    ): Int {
        val batch = ArrayList<MediaItemEntity>(batchSize)
        var pendingTitle = ""
        var pendingLogo = ""
        var pendingGroup = "General"
        var total = 0
        val now = System.currentTimeMillis()

        var line = reader.readLine()
        while (line != null) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingLogo = tvgLogoRegex.find(trimmed)?.groupValues?.getOrNull(1).orEmpty()
                pendingGroup = groupTitleRegex.find(trimmed)?.groupValues?.getOrNull(1)
                    ?.ifBlank { "General" } ?: "General"
                val commaIndex = trimmed.lastIndexOf(',')
                val afterComma = if (commaIndex != -1 && commaIndex < trimmed.lastIndex) {
                    trimmed.substring(commaIndex + 1).trim()
                } else ""
                pendingTitle = afterComma.ifBlank {
                    tvgNameRegex.find(trimmed)?.groupValues?.getOrNull(1).orEmpty()
                }.ifBlank { "Stream ${total + 1}" }
            } else if (trimmed.isNotEmpty() && !trimmed.startsWith("#") &&
                (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("rtmp://"))
            ) {
                val type = detectMediaType(trimmed, pendingGroup, pendingTitle)
                val ext = trimmed.substringBefore('?').substringAfterLast('.', "m3u8").lowercase()
                    .takeIf { it.length <= 5 } ?: "m3u8"
                val itemId = "${serverId}_${UUID.nameUUIDFromBytes(trimmed.toByteArray())}"

                batch.add(
                    MediaItemEntity(
                        id = itemId,
                        serverId = serverId,
                        streamId = total.toString(),
                        mediaType = type,
                        title = pendingTitle.ifBlank { "Stream ${total + 1}" },
                        synopsis = pendingGroup,
                        posterUrl = pendingLogo,
                        backdropUrl = pendingLogo,
                        streamUrl = trimmed,
                        category = pendingGroup,
                        rating = 0f,
                        year = 2026,
                        qualityBadge = detectQualityBadge(pendingTitle),
                        containerExt = ext,
                        isNew = total < 24,
                        serverOrderIndex = total,
                        addedAt = now - total
                    )
                )
                total++
                pendingTitle = ""
                pendingLogo = ""
                if (batch.size >= batchSize) {
                    onBatch(batch.toList())
                    batch.clear()
                }
            }
            line = reader.readLine()
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
        }
        return total
    }

    private fun detectMediaType(url: String, group: String, title: String): MediaType {
        val lower = "$url $group $title".lowercase()
        return when {
            lower.contains("/series/") || Regex("""s\d{2}\s*e\d{2}""").containsMatchIn(lower) ||
                lower.contains("مسلسل") || lower.contains("series") -> MediaType.SERIES
            lower.contains("/movie/") || lower.endsWith(".mp4") || lower.endsWith(".mkv") ||
                lower.contains("أفلام") || lower.contains("فيلم") || lower.contains("vod") ||
                lower.contains("movies") -> MediaType.MOVIE
            else -> MediaType.LIVE
        }
    }

    private fun detectQualityBadge(title: String): String {
        val upper = title.uppercase()
        return when {
            upper.contains("4K") || upper.contains("UHD") -> "4K HDR"
            upper.contains("FHD") || upper.contains("1080") -> "FHD"
            upper.contains("HD") || upper.contains("720") -> "HD"
            else -> "AUTO"
        }
    }
}
