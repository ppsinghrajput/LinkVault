package com.linkvault.ai.domain

import com.linkvault.ai.data.local.ContentTypes

object Categories {
    const val PERSONAL = "Personal"
    val defaults = listOf(
        "AI Tools", "SEO", "Marketing", "Coding", "WordPress", "News", "Finance",
        "Business", "Government", "Education", "Health", "Shopping", "Productivity",
        "Videos", "Social Media", "PDFs", "Documentation", PERSONAL
    )
}

/**
 * On-device smart classification: maps a URL + fetched text to a category,
 * a set of tags, and a content type. Works fully offline.
 */
object TaggingEngine {

    data class Classification(
        val category: String,
        val tags: List<String>,
        val contentType: String
    )

    private data class DomainRule(
        val domains: List<String>,
        val category: String,
        val tags: List<String>,
        val contentType: String
    )

    private val domainRules = listOf(
        DomainRule(listOf("youtube.com", "youtu.be"), "Videos", listOf("YouTube", "Video", "Tutorial", "Learning", "Education"), ContentTypes.VIDEO),
        DomainRule(listOf("vimeo.com"), "Videos", listOf("Video"), ContentTypes.VIDEO),
        DomainRule(listOf("instagram.com"), "Social Media", listOf("Instagram", "Reel", "Marketing", "Social Media", "Creator"), ContentTypes.SOCIAL),
        DomainRule(listOf("github.com", "gitlab.com", "bitbucket.org"), "Coding", listOf("Coding", "Repository", "Developer", "Open Source"), ContentTypes.REPOSITORY),
        DomainRule(listOf("chatgpt.com", "chat.openai.com", "openai.com"), "AI Tools", listOf("ChatGPT", "AI", "Productivity", "Chatbot", "OpenAI"), ContentTypes.WEBSITE),
        DomainRule(listOf("claude.ai", "anthropic.com"), "AI Tools", listOf("Claude", "AI", "Assistant"), ContentTypes.WEBSITE),
        DomainRule(listOf("gemini.google.com", "huggingface.co", "perplexity.ai", "midjourney.com"), "AI Tools", listOf("AI", "Machine Learning"), ContentTypes.WEBSITE),
        DomainRule(listOf("reddit.com"), "Social Media", listOf("Reddit", "Community", "Discussion"), ContentTypes.SOCIAL),
        DomainRule(listOf("facebook.com", "fb.watch", "fb.com"), "Social Media", listOf("Facebook", "Social Media"), ContentTypes.SOCIAL),
        DomainRule(listOf("linkedin.com"), "Social Media", listOf("LinkedIn", "Professional", "Networking"), ContentTypes.SOCIAL),
        DomainRule(listOf("twitter.com", "x.com"), "Social Media", listOf("Twitter", "X", "Social Media"), ContentTypes.SOCIAL),
        DomainRule(listOf("whatsapp.com", "telegram.org", "t.me"), "Social Media", listOf("Messaging", "Social Media"), ContentTypes.SOCIAL),
        DomainRule(listOf("wordpress.org", "wordpress.com"), "WordPress", listOf("WordPress", "Website", "CMS", "Plugin"), ContentTypes.WEBSITE),
        DomainRule(listOf("stackoverflow.com", "stackexchange.com"), "Coding", listOf("Coding", "Q&A", "Developer"), ContentTypes.WEBSITE),
        DomainRule(listOf("medium.com", "dev.to", "hashnode.com", "substack.com"), "Education", listOf("Blog", "Article", "Reading"), ContentTypes.ARTICLE),
        DomainRule(listOf("amazon.", "flipkart.com", "ebay.com", "myntra.com", "aliexpress.com"), "Shopping", listOf("Shopping", "Product"), ContentTypes.WEBSITE),
        DomainRule(listOf("nytimes.com", "bbc.com", "bbc.co.uk", "cnn.com", "reuters.com", "theguardian.com", "ndtv.com", "timesofindia.com", "indianexpress.com", "thehindu.com"), "News", listOf("News", "Current Affairs"), ContentTypes.ARTICLE),
        DomainRule(listOf("bloomberg.com", "investopedia.com", "moneycontrol.com", "coindesk.com", "tradingview.com"), "Finance", listOf("Finance", "Money"), ContentTypes.ARTICLE),
        DomainRule(listOf("webmd.com", "healthline.com", "mayoclinic.org"), "Health", listOf("Health", "Wellness"), ContentTypes.ARTICLE),
        DomainRule(listOf("developer.android.com", "developer.mozilla.org", "docs.google.com", "readthedocs.io", "kotlinlang.org", "docs.microsoft.com", "learn.microsoft.com"), "Documentation", listOf("Documentation", "Reference", "Developer"), ContentTypes.DOCUMENTATION),
        DomainRule(listOf("notion.so", "trello.com", "asana.com", "todoist.com"), "Productivity", listOf("Productivity", "Organization"), ContentTypes.WEBSITE),
        DomainRule(listOf("udemy.com", "coursera.org", "khanacademy.org", "edx.org"), "Education", listOf("Course", "Learning", "Education"), ContentTypes.WEBSITE)
    )

    private val keywordRules = listOf(
        Regex("\\bseo\\b|search engine optimi[sz]ation|backlink|serp", RegexOption.IGNORE_CASE) to ("SEO" to listOf("SEO", "Search")),
        Regex("\\bai\\b|artificial intelligence|machine learning|\\bllm\\b|\\bgpt\\b|neural|prompt", RegexOption.IGNORE_CASE) to ("AI Tools" to listOf("AI")),
        Regex("marketing|advertis|campaign|branding", RegexOption.IGNORE_CASE) to ("Marketing" to listOf("Marketing")),
        Regex("wordpress|woocommerce|\\bcms\\b", RegexOption.IGNORE_CASE) to ("WordPress" to listOf("WordPress")),
        Regex("stock|crypto|invest|finance|trading|mutual fund", RegexOption.IGNORE_CASE) to ("Finance" to listOf("Finance")),
        Regex("startup|business|entrepreneur|revenue", RegexOption.IGNORE_CASE) to ("Business" to listOf("Business")),
        Regex("health|fitness|diet|nutrition|yoga", RegexOption.IGNORE_CASE) to ("Health" to listOf("Health")),
        Regex("tutorial|course|learn|how to|guide", RegexOption.IGNORE_CASE) to ("Education" to listOf("Tutorial", "Learning")),
        Regex("productivity|workflow|time management", RegexOption.IGNORE_CASE) to ("Productivity" to listOf("Productivity")),
        Regex("code|coding|programming|kotlin|android|javascript|python|\\bapi\\b", RegexOption.IGNORE_CASE) to ("Coding" to listOf("Coding", "Developer")),
        Regex("\\bnews\\b|breaking|headline", RegexOption.IGNORE_CASE) to ("News" to listOf("News"))
    )

    fun classify(
        url: String,
        domain: String,
        title: String?,
        description: String?,
        contentTypeHint: String? = null
    ): Classification {
        // 1. PDFs
        if (contentTypeHint == ContentTypes.PDF ||
            url.substringBefore('?').endsWith(".pdf", ignoreCase = true)
        ) {
            return Classification("PDFs", listOf("PDF", "Document"), ContentTypes.PDF)
        }

        // 2. Government sites
        if (domain.endsWith(".gov") || domain.contains(".gov.") || domain.endsWith(".nic.in")) {
            return Classification("Government", listOf("Government", "Official"), ContentTypes.WEBSITE)
        }

        // 3. Known domains
        val domainRule = domainRules.firstOrNull { rule ->
            rule.domains.any { d -> domain == d || domain.endsWith(".$d") || domain.contains(d) }
        }

        // 4. Keyword scan over title + description
        val text = listOfNotNull(title, description).joinToString(" ")
        val keywordHits = if (text.isBlank()) emptyList()
        else keywordRules.filter { (regex, _) -> regex.containsMatchIn(text) }

        val tags = LinkedHashSet<String>()
        domainRule?.tags?.let(tags::addAll)
        keywordHits.forEach { (_, hit) -> tags.addAll(hit.second) }
        if (tags.isEmpty()) tags.add("Bookmark")

        val category = domainRule?.category
            ?: keywordHits.firstOrNull()?.second?.first
            ?: Categories.PERSONAL

        val contentType = contentTypeHint
            ?: domainRule?.contentType
            ?: ContentTypes.WEBSITE

        return Classification(category, tags.toList(), contentType)
    }
}
