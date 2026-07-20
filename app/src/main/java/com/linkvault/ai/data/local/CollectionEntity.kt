package com.linkvault.ai.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmark_collection", primaryKeys = ["bookmarkId", "collectionId"])
data class BookmarkCollectionCrossRef(
    val bookmarkId: Long,
    val collectionId: Long
)

data class CollectionWithCount(
    @Embedded val collection: CollectionEntity,
    val bookmarkCount: Int
)
