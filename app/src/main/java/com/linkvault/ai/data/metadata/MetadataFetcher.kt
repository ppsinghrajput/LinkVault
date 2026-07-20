package com.linkvault.ai.data.metadata

import com.linkvault.ai.core.UrlUtils
import com.linkvault.ai.data.local.ContentTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import javax.inject.Inject
import javax.inject.Singleton

/** Downloads a page and extracts title, Open Graph data, favicon, author, etc. */
@Singleton
class MetadataFetcher @Inject constructor() {

    suspend fun fetch(url: String): LinkMetadata = withContext(Dispatchers.IO) {
        val domain = UrlUtils.domainOf(url)

        if (url.substringBefore('?').endsWith(".pdf", ignoreCase = true)) {
            return@withContext LinkMetadata(
                title = url.substringAfterLast('/').substringBefore('?'),
                siteName = domain,
                faviconUrl = UrlUtils.fallbackFavicon(domain),
                contentTypeHint = ContentTypes.PDF
            )
        }

        val doc = Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(15_000)
            .followRedirects(true)
            .get()

        fun meta(selector: String): String? =
            doc.select(selector).firstOrNull()?.attr("content")?.takeIf { it.isNotBlank() }

        val ogTitle = meta("meta[property=og:title]")
        val metaTitle = meta("meta[name=title]") ?: doc.title().takeIf { it.isNotBlank() }
        val description = meta("meta[property=og:description]") ?: meta("meta[name=description]")
        val image = meta("meta[property=og:image]") ?: meta("meta[name=twitter:image]")
        val siteName = meta("meta[property=og:site_name]") ?: domain
        val canonical = doc.select("link[rel=canonical]").firstOrNull()
            ?.absUrl("href")?.takeIf { it.isNotBlank() }
        val publishDate = meta("meta[property=article:published_time]")
            ?: doc.select("time[datetime]").firstOrNull()?.attr("datetime")?.takeIf { it.isNotBlank() }
        val author = meta("meta[name=author]") ?: meta("meta[property=article:author]")
        val language = doc.selectFirst("html")?.attr("lang")?.takeIf { it.isNotBlank() }
            ?: meta("meta[property=og:locale]")
        val ogType = meta("meta[property=og:type]")

        LinkMetadata(
            title = ogTitle ?: metaTitle,
            metaTitle = metaTitle,
            description = description,
            imageUrl = image,
            faviconUrl = findFavicon(doc, domain),
            siteName = siteName,
            canonicalUrl = canonical,
            publishDate = publishDate,
            author = author,
            language = language,
            contentTypeHint = when {
                ogType == null -> null
                ogType.contains("video") -> ContentTypes.VIDEO
                ogType.contains("article") -> ContentTypes.ARTICLE
                else -> null
            }
        )
    }

    private fun findFavicon(doc: Document, domain: String): String {
        val icon = doc.select("link[rel~=(?i)^(shortcut )?icon|apple-touch-icon]").firstOrNull()
            ?.absUrl("href")?.takeIf { it.isNotBlank() }
        return icon ?: UrlUtils.fallbackFavicon(domain)
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    }
}
