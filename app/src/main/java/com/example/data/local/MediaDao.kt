package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.EpisodeEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.ServerProfile
import com.example.data.model.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY addedAt DESC LIMIT :limit")
    fun observeLatestAdditions(limit: Int = 20): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = :type ORDER BY addedAt DESC LIMIT :limit")
    fun observeByType(type: MediaType, limit: Int = 120): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = :type AND (:category = 'ALL' OR category = :category) ORDER BY addedAt DESC LIMIT :limit")
    fun observeByTypeAndCategory(type: MediaType, category: String, limit: Int = 200): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE (:typeFilter IS NULL OR mediaType = :typeFilter)
          AND (:category = 'ALL' OR category = :category)
          AND (title LIKE '%' || :query || '%' OR originalTitle LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%')
        ORDER BY
            CASE WHEN :sortBy = 'RATING' THEN rating ELSE 0 END DESC,
            CASE WHEN :sortBy = 'YEAR' THEN year ELSE 0 END DESC,
            CASE WHEN :sortBy = 'LATEST' THEN addedAt ELSE 0 END DESC,
            title ASC
        LIMIT 250
        """
    )
    fun searchCatalog(
        query: String,
        typeFilter: MediaType?,
        category: String,
        sortBy: String
    ): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT category FROM media_items WHERE (:typeFilter IS NULL OR mediaType = :typeFilter) ORDER BY category ASC")
    fun observeCategories(typeFilter: MediaType?): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE isFavorite = 1 ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    fun observeMediaById(id: String): Flow<MediaItemEntity?>

    @Query("UPDATE media_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaBatch(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE serverId = :serverId")
    suspend fun deleteByServer(serverId: String)

    @Query("SELECT COUNT(*) FROM media_items")
    suspend fun countAllMedia(): Int

    @Query("SELECT COUNT(*) FROM media_items WHERE serverId = :serverId AND mediaType = :type")
    suspend fun countByServerAndType(serverId: String, type: MediaType): Int

    // Watch History
    @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC LIMIT 30")
    fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchHistory(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE mediaId = :mediaId")
    suspend fun deleteWatchHistory(mediaId: String)

    // Episodes
    @Query("SELECT * FROM episodes WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeEpisodes(seriesId: String): Flow<List<EpisodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisodes(episodes: List<EpisodeEntity>)

    // Servers
    @Query("SELECT * FROM servers ORDER BY isActive DESC, lastSyncedAt DESC")
    fun observeServers(): Flow<List<ServerProfile>>

    @Query("SELECT * FROM servers WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveServer(): ServerProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServer(server: ServerProfile)

    @Query("UPDATE servers SET isActive = 0")
    suspend fun deactivateAllServers()

    @Query("UPDATE servers SET isActive = 1 WHERE id = :serverId")
    suspend fun activateServer(serverId: String)

    @Query("DELETE FROM servers WHERE id = :serverId")
    suspend fun deleteServer(serverId: String)
}
