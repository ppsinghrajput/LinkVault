package com.linkvault.ai.data.repository

import com.linkvault.ai.core.UrlUtils
import com.linkvault.ai.data.local.BookmarkCollectionCrossRef
import com.linkvault.ai.data.local.BookmarkDao
import com.linkvault.ai.data.local.BookmarkEntity
import com.linkvault.ai.data.local.CollectionDao
import com.linkvault.ai.data.local.CollectionEntity
import com.linkvault.ai.data.local.FetchStatus
import com.linkvault.ai.data.metadata.MetadataFetcher
import com.linkvault.ai.domain.Categories
import com.linkvault.ai.domain.TaggingEngine
import javax.inject.Inject
import javax.inject.Singleton

data class SaveResult(val id: Long, val wasDuplicate: Boolean)

@Singleton
class BookmarkRepository @Inject constructor(
    private val bookmarkDao: BookmarkDao,
    private val collectionDao: CollectionDao,
    private val fetcher: MetadataFetcher
) {

    // ---- Reads ----

    fun observeBookmarks(
        query: String,
        category: String,
        favoritesOnly: Boolean,
        contentType: String,
        domain: String
    ) = bookmarkDao.observe(query, category, favoritesOnly, contentType, domain)

    fun observeBookmark(id: Long) = bookmarkDao.observeById(id)
    fun observeCategories() = bookmarkDao.observeCategories()

    suspend fun findByUrl(raw: String): BookmarkEntity? =
        bookmarkDao.findByUrl(UrlUtils.normalize(raw))

    // ---- Writes ----

    /** Saves a shared URL instantly with domain-based classification; metadata arrives later. */
    suspend fun quickSave(raw: String): SaveResult {
        val url = UrlUtils.normalize(raw)
        bookmarkDao.findByUrl(url)?.let { return SaveResult(it.id, wasDuplicate = true) }
        val domain = UrlUtils.domainOf(url)
        val cls = TaggingEngine.classify(url, domain, null, null)
        val id = bookmarkDao.insert(
            BookmarkEntity(
                url = url,
                title = domain.ifBlank { url },
                domain = domain,
                siteName = domain,
                faviconUrl = UrlUtils.fallbackFavicon(domain),
                category = cls.category,
                tags = cls.tags,
                contentType = cls.contentType
            )
        )
        return if (id == -1L) {
            SaveResult(bookmarkDao.findByUrl(url)?.id ?: 0L, wasDuplicate = true)
        } else {
            SaveResult(id, wasDuplicate = false)
        }
    }

    /** Manual add/edit from the UI. */
    suspend fun saveManual(
        existingId: Long?,
        rawUrl: String,
        title: String,
        description: String,
        category: String,
        tags: List<String>,
        notes: String
    ): SaveResult {
        if (existingId != null) {
            val current = bookmarkDao.getById(existingId) ?: return SaveResult(0, false)
            bookmarkDao.update(
                current.copy(
                    title = title.ifBlank { current.title },
                    description = description.ifBlank { current.description },
                    category = category.ifBlank { current.category },
                    tags = tags.ifEmpty { current.tags },
                    notes = notes
                )
            )
            return SaveResult(existingId, wasDuplicate = false)
        }
        val url = UrlUtils.normalize(rawUrl)
        bookmarkDao.findByUrl(url)?.let { return SaveResult(it.id, wasDuplicate = true) }
        val domain = UrlUtils.domainOf(url)
        val cls = TaggingEngine.classify(url, domain, title, description)
        val id = bookmarkDao.insert(
            BookmarkEntity(
                url = url,
                title = title.ifBlank { domain },
                description = description.ifBlank { null },
                domain = domain,
                siteName = domain,
                faviconUrl = UrlUtils.fallbackFavicon(domain),
                category = category.ifBlank { cls.category },
                tags = tags.ifEmpty { cls.tags },
                notes = notes,
                contentType = cls.contentType
            )
        )
        return SaveResult(id, wasDuplicate = false)
    }

    /** Fetches metadata for a saved bookmark and re-classifies it. Returns false to retry. */
    suspend fun refreshMetadata(id: Long): Boolean {
        val bookmark = bookmarkDao.getById(id) ?: return true
        return try {
            val meta = fetcher.fetch(bookmark.url)
            val cls = TaggingEngine.classify(
                bookmark.url,
                bookmark.domain,
                meta.title ?: meta.metaTitle,
                meta.description,
                meta.contentTypeHint
            )
            bookmarkDao.update(
                bookmark.copy(
                    title = meta.title ?: meta.metaTitle ?: bookmark.title,
                    metaTitle = meta.metaTitle ?: meta.title,
                    description = meta.description ?: bookmark.description,
                    thumbnailUrl = meta.imageUrl ?: bookmark.thumbnailUrl,
                    faviconUrl = meta.faviconUrl ?: bookmark.faviconUrl,
                    siteName = meta.siteName ?: bookmark.siteName,
                    canonicalUrl = meta.canonicalUrl ?: bookmark.canonicalUrl,
                    publishDate = meta.publishDate ?: bookmark.publishDate,
                    author = meta.author ?: bookmark.author,
                    language = meta.language ?: bookmark.language,
                    contentType = cls.contentType,
                    category = if (bookmark.category == Categories.PERSONAL) cls.category else bookmark.category,
                    tags = (bookmark.tags + cls.tags).distinct(),
                    fetchStatus = FetchStatus.DONE
                )
            )
            true
        } catch (e: Exception) {
            bookmarkDao.getById(id)?.let {
                bookmarkDao.update(it.copy(fetchStatus = FetchStatus.FAILED))
            }
            false
        }
    }

    suspend fun update(bookmark: BookmarkEntity) = bookmarkDao.update(bookmark)
    suspend fun delete(id: Long) = bookmarkDao.delete(id)
    suspend fun setFavorite(id: Long, favorite: Boolean) = bookmarkDao.setFavorite(id, favorite)
    suspend fun recordVisit(id: Long) = bookmarkDao.recordVisit(id, System.currentTimeMillis())
    suspend fun saveNotes(id: Long, notes: String) {
        bookmarkDao.getById(id)?.let { bookmarkDao.update(it.copy(notes = notes)) }
    }

    // ---- Collections ----

    fun observeCollections() = collectionDao.observeCollections()
    fun observeCollection(id: Long) = collectionDao.observeCollection(id)
    fun bookmarksInCollection(id: Long) = collectionDao.bookmarksInCollection(id)
    fun collectionIdsFor(bookmarkId: Long) = collectionDao.collectionIdsFor(bookmarkId)

    suspend fun createCollection(name: String): Long =
        collectionDao.insert(CollectionEntity(name = name.trim()))

    suspend fun deleteCollection(id: Long) {
        collectionDao.clearCrossRefs(id)
        collectionDao.delete(id)
    }

    suspend fun toggleInCollection(bookmarkId: Long, collectionId: Long, add: Boolean) {
        if (add) collectionDao.addToCollection(BookmarkCollectionCrossRef(bookmarkId, collectionId))
        else collectionDao.removeFromCollection(bookmarkId, collectionId)
    }

    suspend fun removeFromCollection(bookmarkId: Long, collectionId: Long) =
        collectionDao.removeFromCollection(bookmarkId, collectionId)
}
