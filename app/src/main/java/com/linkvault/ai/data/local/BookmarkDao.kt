package com.linkvault.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DomainCount(val domain: String, val count: Int)

@Dao
interface BookmarkDao {

    @Query(
        """
        SELECT * FROM bookmarks WHERE
            (:query = '' OR title LIKE '%' || :query || '%'
                OR description LIKE '%' || :query || '%'
                OR siteName LIKE '%' || :query || '%'
                OR url LIKE '%' || :query || '%'
                OR tags LIKE '%' || :query || '%'
                OR notes LIKE '%' || :query || '%'
                OR category LIKE '%' || :query || '%')
            AND (:category = '' OR category = :category)
            AND (:favoritesOnly = 0 OR isFavorite = 1)
            AND (:contentType = '' OR contentType = :contentType)
            AND (:domain = '' OR domain LIKE '%' || :domain || '%')
        ORDER BY createdAt DESC
        """
    )
    fun observe(
        query: String,
        category: String,
        favoritesOnly: Boolean,
        contentType: String,
        domain: String
    ): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    fun observeById(id: Long): Flow<BookmarkEntity?>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getById(id: Long): BookmarkEntity?

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Update
    suspend fun update(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE bookmarks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE bookmarks SET visitCount = visitCount + 1, lastOpenedAt = :now WHERE id = :id")
    suspend fun recordVisit(id: Long, now: Long)

    @Query("SELECT DISTINCT category FROM bookmarks ORDER BY category")
    fun observeCategories(): Flow<List<String>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    suspend fun getAll(): List<BookmarkEntity>

    // ---- Statistics ----

    @Query("SELECT COUNT(*) FROM bookmarks")
    fun totalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM bookmarks WHERE isFavorite = 1")
    fun favoriteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM bookmarks WHERE category = :category")
    fun countByCategory(category: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM bookmarks WHERE contentType = :type")
    fun countByType(type: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM bookmarks WHERE createdAt >= :since")
    fun countSince(since: Long): Flow<Int>

    @Query("SELECT domain, COUNT(*) as count FROM bookmarks WHERE domain != '' GROUP BY domain ORDER BY count DESC LIMIT 5")
    fun topDomains(): Flow<List<DomainCount>>

    @Query("SELECT * FROM bookmarks WHERE visitCount > 0 ORDER BY visitCount DESC LIMIT 1")
    fun mostVisited(): Flow<BookmarkEntity?>

    // ---- Reminders ----

    @Query("SELECT * FROM bookmarks WHERE createdAt BETWEEN :from AND :to AND lastOpenedAt IS NULL ORDER BY createdAt ASC LIMIT 1")
    suspend fun reminderCandidate(from: Long, to: Long): BookmarkEntity?
}
