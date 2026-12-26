package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CategoryEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.ServerProfile
import com.example.data.model.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    // Categories / Bouquets in exact server order
    @Query("SELECT * FROM categories WHERE (:typeFilter IS NULL OR mediaType = :typeFilter) ORDER BY orderIndex ASC, name ASC")
    fun observeOrderedCategories(typeFilter: MediaType?): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoriesBatch(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE serverId = :serverId")
    suspend fun deleteCategoriesByServer(serverId: String)

    // Latest additions across Movies & Series (newest first!)
    @Query("SELECT * FROM media_items ORDER BY addedAt DESC, serverOrderIndex ASC LIMIT :limit")
    fun observeLatestAdditions(limit: Int = 30): Flow<List<MediaItemEntity>>

    // Movies & Series default to latest added first; Live TV preserves server order!
    @Query(
        """
        SELECT * FROM media_items
        WHERE mediaType = :type
        ORDER BY
            CASE WHEN :type = 'LIVE' THEN serverOrderIndex ELSE 0 END ASC,
            CASE WHEN :type != 'LIVE' THEN addedAt ELSE 0 END DESC,
            serverOrderIndex ASC
        LIMIT :limit
        """
    )
    fun observeByType(type: MediaType, limit: Int = 300): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE (:typeFilter IS NULL OR mediaType = :typeFilter)
          AND (:category = 'ALL' OR category = :category)
          AND (title LIKE '%' || :query || '%' OR originalTitle LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%')
        ORDER BY
            CASE WHEN :sortBy = 'SERVER' THEN serverOrderIndex ELSE 0 END ASC,
            CASE WHEN :sortBy = 'RATING' THEN rating ELSE 0 END DESC,
            CASE WHEN :sortBy = 'YEAR' THEN year ELSE 0 END DESC,
            CASE WHEN :sortBy = 'LATEST' THEN addedAt ELSE 0 END DESC,
            serverOrderIndex ASC
        LIMIT 500
        """
    )
    fun searchCatalog(
        query: String,
        typeFilter: MediaType?,
        category: String,
        sortBy: String
    ): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = 'LIVE' AND (:category = 'ALL' OR category = :category) AND (:onlyFavorites = 0 OR isFavorite = 1) AND (title LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') ORDER BY serverOrderIndex ASC LIMIT 600")
    fun observeLiveChannelsFiltered(
        category: String,
        query: String,
        onlyFavorites: Boolean
    ): Flow<List<MediaItemEntity>>

    @Query("SELECT category FROM media_items WHERE (:typeFilter IS NULL OR mediaType = :typeFilter) GROUP BY category ORDER BY MIN(serverOrderIndex) ASC")
    fun observeCategoriesFallback(typeFilter: MediaType?): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE isFavorite = 1 ORDER BY mediaType ASC, addedAt DESC, serverOrderIndex ASC")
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
