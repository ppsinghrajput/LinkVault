package com.linkvault.ai.data.backup

import com.linkvault.ai.data.local.BookmarkDao
import com.linkvault.ai.data.local.BookmarkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BookmarkBackup(
    val url: String,
    val title: String = "",
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val faviconUrl: String? = null,
    val siteName: String? = null,
    val domain: String = "",
    val tags: List<String> = emptyList(),
    val category: String = "Personal",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = 0L,
    val contentType: String = "website"
)

@Singleton
class BackupManager @Inject constructor(
    private val bookmarkDao: BookmarkDao
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    suspend fun exportJson(out: OutputStream) = withContext(Dispatchers.IO) {
        val backups = bookmarkDao.getAll().map { it.toBackup() }
        out.bufferedWriter().use { it.write(json.encodeToString(backups)) }
    }

    suspend fun exportCsv(out: OutputStream) = withContext(Dispatchers.IO) {
        out.bufferedWriter().use { writer ->
            writer.write(HEADER.joinToString(","))
            writer.newLine()
            bookmarkDao.getAll().forEach { b ->
                writer.write(
                    listOf(
                        b.url, b.title, b.description.orEmpty(), b.siteName.orEmpty(),
                        b.domain, b.category, b.tags.joinToString(";"), b.notes,
                        b.isFavorite.toString(), b.createdAt.toString(), b.contentType
                    ).joinToString(",") { escape(it) }
                )
                writer.newLine()
            }
        }
    }

    /** Detects JSON vs CSV automatically. Returns the number of imported bookmarks. */
    suspend fun import(input: InputStream): Int = withContext(Dispatchers.IO) {
        val text = input.bufferedReader().use { it.readText() }.trim()
        if (text.isEmpty()) return@withContext 0
        val backups = if (text.startsWith("[") || text.startsWith("{")) parseJson(text) else parseCsv(text)
        var imported = 0
        backups.forEach { b ->
            val id = bookmarkDao.insert(b.toEntity())
            if (id != -1L) imported++
        }
        imported
    }

    private fun parseJson(text: String): List<BookmarkBackup> =
        json.decodeFromString<List<BookmarkBackup>>(text)

    private fun parseCsv(text: String): List<BookmarkBackup> {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()
        return lines.drop(1).mapNotNull { line ->
            val cols = parseCsvLine(line)
            val url = cols.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            BookmarkBackup(
                url = url,
                title = cols.getOrElse(1) { "" },
                description = cols.getOrNull(2)?.takeIf { it.isNotBlank() },
                siteName = cols.getOrNull(3)?.takeIf { it.isNotBlank() },
                domain = cols.getOrElse(4) { "" },
                category = cols.getOrElse(5) { "Personal" },
                tags = cols.getOrNull(6)?.split(";")?.filter { it.isNotBlank() } ?: emptyList(),
                notes = cols.getOrElse(7) { "" },
                isFavorite = cols.getOrNull(8)?.toBoolean() ?: false,
                createdAt = cols.getOrNull(9)?.toLongOrNull() ?: System.currentTimeMillis(),
                contentType = cols.getOrElse(10) { "website" }
            )
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { result.add(sb.toString()); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }

    private fun escape(value: String): String =
        "\"" + value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ") + "\""

    private fun BookmarkEntity.toBackup() = BookmarkBackup(
        url = url, title = title, description = description, thumbnailUrl = thumbnailUrl,
        faviconUrl = faviconUrl, siteName = siteName, domain = domain, tags = tags,
        category = category, notes = notes, isFavorite = isFavorite,
        createdAt = createdAt, contentType = contentType
    )

    private fun BookmarkBackup.toEntity() = BookmarkEntity(
        url = url, title = title, description = description, thumbnailUrl = thumbnailUrl,
        faviconUrl = faviconUrl, siteName = siteName, domain = domain, tags = tags,
        category = category, notes = notes, isFavorite = isFavorite,
        createdAt = if (createdAt == 0L) System.currentTimeMillis() else createdAt,
        contentType = contentType, fetchStatus = "done"
    )

    private companion object {
        val HEADER = listOf(
            "url", "title", "description", "siteName", "domain", "category",
            "tags", "notes", "favorite", "createdAt", "contentType"
        )
    }
}
