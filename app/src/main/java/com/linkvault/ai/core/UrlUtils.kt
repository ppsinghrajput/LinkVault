package com.linkvault.ai.core

import android.net.Uri

object UrlUtils {

    private val urlRegex = Regex("""https?://\S+""")
    private val trackingParams = setOf("fbclid", "gclid", "igsh", "si", "ref_src")

    /** Pulls the first http(s) URL out of any shared text. */
    fun extractUrl(text: String?): String? =
        text?.let { urlRegex.find(it)?.value?.trimEnd('.', ',', ')', ']', '>', '"', '\'') }

    /** Normalizes a URL so duplicates are detected reliably. */
    fun normalize(raw: String): String = try {
        val uri = Uri.parse(raw.trim())
        val scheme = (uri.scheme ?: "https").lowercase()
        val host = uri.host?.lowercase() ?: return raw.trim()
        val port = if (uri.port == -1) "" else ":${uri.port}"
        val path = (uri.path ?: "").trimEnd('/')
        val query = try {
            uri.queryParameterNames
                .filterNot { it.startsWith("utm_") || it in trackingParams }
                .joinToString("&") { name -> "$name=${uri.getQueryParameter(name).orEmpty()}" }
        } catch (e: Exception) {
            ""
        }
        buildString {
            append(scheme).append("://").append(host).append(port).append(path)
            if (query.isNotBlank()) append("?").append(query)
        }
    } catch (e: Exception) {
        raw.trim()
    }

    fun domainOf(url: String): String = try {
        Uri.parse(url).host?.lowercase()?.removePrefix("www.").orEmpty()
    } catch (e: Exception) {
        ""
    }

    fun fallbackFavicon(domain: String): String =
        "https://www.google.com/s2/favicons?domain=$domain&sz=128"
}
