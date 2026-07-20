package com.linkvault.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Query(
        """
        SELECT c.*, (SELECT COUNT(*) FROM bookmark_collection bc WHERE bc.collectionId = c.id) AS bookmarkCount
        FROM collections c ORDER BY c.name COLLATE NOCASE
        """
    )
    fun observeCollections(): Flow<List<CollectionWithCount>>

    @Query("SELECT * FROM collections WHERE id = :id")
    fun observeCollection(id: Long): Flow<CollectionEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(collection: CollectionEntity): Long

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM bookmark_collection WHERE collectionId = :collectionId")
    suspend fun clearCrossRefs(collectionId: Long)

    @Query(
        """
        SELECT b.* FROM bookmarks b
        INNER JOIN bookmark_collection bc ON b.id = bc.bookmarkId
        WHERE bc.collectionId = :collectionId
        ORDER BY b.createdAt DESC
        """
    )
    fun bookmarksInCollection(collectionId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT collectionId FROM bookmark_collection WHERE bookmarkId = :bookmarkId")
    fun collectionIdsFor(bookmarkId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToCollection(crossRef: BookmarkCollectionCrossRef)

    @Query("DELETE FROM bookmark_collection WHERE bookmarkId = :bookmarkId AND collectionId = :collectionId")
    suspend fun removeFromCollection(bookmarkId: Long, collectionId: Long)
}
