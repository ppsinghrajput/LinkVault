package com.linkvault.ai.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.linkvault.ai.domain.Categories

object ContentTypes {
    const val WEBSITE = "website"
    const val ARTICLE = "article"
    const val VIDEO = "video"
    const val PDF = "pdf"
    const val SOCIAL = "social"
    const val REPOSITORY = "repository"
    const val DOCUMENTATION = "documentation"
}

object FetchStatus {
    const val PENDING = "pending"
    const val DONE = "done"
    const val FAILED = "failed"
}

@Entity(tableName = "bookmarks", indices = [Index(value = ["url"], unique = true)])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val canonicalUrl: String? = null,
    val title: String = "",
    val metaTitle: String? = null,
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val faviconUrl: String? = null,
    val siteName: String? = null,
    val domain: String = "",
    val author: String? = null,
    val publishDate: String? = null,
    val language: String? = null,
    val contentType: String = ContentTypes.WEBSITE,
    val tags: List<String> = emptyList(),
    val category: String = Categories.PERSONAL,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null,
    val visitCount: Int = 0,
    val fetchStatus: String = FetchStatus.PENDING
)
