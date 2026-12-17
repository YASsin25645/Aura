package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class FetchResult(
    val success: Boolean,
    val title: String,
    val snippet: String,
    val fullText: String,
    val statusLabel: String,
    val url: String,
)

data class KeywordMatch(
    val rule: AlertRuleEntity,
    val excerpt: String,
    val severity: AlertSeverity,
)

class WebScannerService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchSourceContent(source: SourceEntity): FetchResult = withContext(Dispatchers.IO) {
        val raw = source.handleOrUrl.trim()
        val normalizedUrl = normalizeUrl(raw)
            ?: return@withContext FetchResult(
                success = false,
                title = source.name,
                snippet = "أضف رابطاً عاماً (https://...) للفحص التلقائي أو استخدم «تحليل نص» للمنشورات الاجتماعية.",
                fullText = "",
                statusLabel = "حساب اجتماعي • فحص يدوي",
                url = raw,
            )

        try {
            val request = Request.Builder()
                .url(normalizedUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) RasedBusinessMonitor/1.0",
                )
                .header("Accept", "text/html,application/xhtml+xml,application/xml,text/plain;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext FetchResult(
                        success = false,
                        title = source.name,
                        snippet = "تعذّر الوصول للصفحة (رمز HTTP ${response.code}). يمكنك لصق نص المنشور لتحليله مباشرة.",
                        fullText = "",
                        statusLabel = "تعذّر الوصول (${response.code})",
                        url = normalizedUrl,
                    )
                }

                val body = response.body?.string().orEmpty().take(MAX_BODY_CHARS)
                val isXmlFeed = body.contains("<rss", ignoreCase = true) ||
                    body.contains("<feed", ignoreCase = true) ||
                    normalizedUrl.endsWith(".xml", ignoreCase = true) ||
                    normalizedUrl.contains("/rss", ignoreCase = true) ||
                    normalizedUrl.contains("/feed", ignoreCase = true)

                val (title, snippet, fullText) = if (isXmlFeed) {
                    parseRssOrAtom(body, source.name)
                } else {
                    parseHtml(body, source.name)
                }

                FetchResult(
                    success = true,
                    title = title.ifBlank { source.name },
                    snippet = snippet.ifBlank { "تم جلب المحتوى بنجاح بدون وصف نصي قصير." },
                    fullText = fullText,
                    statusLabel = "متصل • تم الفحص",
                    url = normalizedUrl,
                )
            }
        } catch (e: Exception) {
            FetchResult(
                success = false,
                title = source.name,
                snippet = "تعذّر الاتصال بالرابط حالياً (${e.javaClass.simpleName}). تأكد من الشبكة أو استخدم لصق النص.",
                fullText = "",
                statusLabel = "خطأ اتصال",
                url = normalizedUrl,
            )
        }
    }

    fun matchKeywords(
        text: String,
        rules: List<AlertRuleEntity>,
        category: SourceCategory,
    ): List<KeywordMatch> {
        if (text.isBlank() || rules.isEmpty()) return emptyList()
        val normalizedText = normalizeArabicForMatch(text)

        return rules.filter { it.isEnabled && it.keyword.isNotBlank() }.mapNotNull { rule ->
            val normKeyword = normalizeArabicForMatch(rule.keyword)
            val matchIndex = normalizedText.indexOf(normKeyword)
            if (matchIndex >= 0) {
                val excerpt = extractExcerpt(text, rule.keyword, matchIndex)
                val severity = classifySeverity(rule, normalizedText, category)
                KeywordMatch(rule = rule, excerpt = excerpt, severity = severity)
            } else {
                null
            }
        }
    }

    private fun classifySeverity(
        rule: AlertRuleEntity,
        normalizedText: String,
        category: SourceCategory,
    ): AlertSeverity {
        val urgentTerms = listOf("شكوى", "عطل", "غالي", "مشكله", "ازمه", "استرداد", "خساره", "سيء", "تحذير", "مقاطعه", "issue", "complaint", "scam", "urgent")
        val opportunityTerms = listOf("شراء", "سعر", "عرض", "طلب", "تعاون", "استثمار", "توصيه", "افضل", "شراكه", "فرصه", "نمو", "buy", "partner", "discount", "launch")
        return when {
            urgentTerms.any { it in normalizedText } || rule.priorityEnum() == RulePriority.HIGH && category == SourceCategory.CUSTOMER_FEEDBACK ->
                AlertSeverity.URGENT
            opportunityTerms.any { it in normalizedText } || category == SourceCategory.COMPETITOR ->
                AlertSeverity.OPPORTUNITY
            rule.priorityEnum() == RulePriority.HIGH ->
                AlertSeverity.URGENT
            else -> AlertSeverity.INFO
        }
    }

    private fun extractExcerpt(original: String, keyword: String, fallbackIndex: Int): String {
        val rawIndex = original.indexOf(keyword, ignoreCase = true).takeIf { it >= 0 }
            ?: fallbackIndex.coerceIn(0, (original.length - 1).coerceAtLeast(0))
        val start = (rawIndex - 65).coerceAtLeast(0)
        val end = (rawIndex + keyword.length + 110).coerceAtMost(original.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < original.length) "…" else ""
        return (prefix + original.substring(start, end).trim().replace(Regex("\\s+"), " ") + suffix)
    }

    private fun parseHtml(html: String, fallbackTitle: String): Triple<String, String, String> {
        val title = TITLE_REGEX.find(html)?.groupValues?.getOrNull(1)?.cleanHtmlEntities().orEmpty()
            .ifBlank { fallbackTitle }
        val metaDesc = META_DESC_REGEX.find(html)?.groupValues?.getOrNull(1)?.cleanHtmlEntities().orEmpty()
        val stripped = html
            .replace(SCRIPT_STYLE_REGEX, " ")
            .replace(TAG_REGEX, " ")
            .cleanHtmlEntities()
            .replace(Regex("\\s+"), " ")
            .trim()
        val snippet = metaDesc.ifBlank { stripped.take(220) }
        val full = listOf(title, metaDesc, stripped.take(MAX_EXTRACTED_CHARS)).joinToString(" ")
        return Triple(title, snippet, full)
    }

    private fun parseRssOrAtom(xml: String, fallbackTitle: String): Triple<String, String, String> {
        val itemMatches = ITEM_REGEX.findAll(xml).take(6).toList()
        if (itemMatches.isEmpty()) {
            return parseHtml(xml, fallbackTitle)
        }
        val itemsText = itemMatches.map { match ->
            val block = match.value
            val t = TITLE_REGEX.find(block)?.groupValues?.getOrNull(1)?.stripCdata()?.cleanHtmlEntities().orEmpty()
            val d = DESC_REGEX.find(block)?.groupValues?.getOrNull(1)?.stripCdata()?.replace(TAG_REGEX, " ")?.cleanHtmlEntities().orEmpty()
            "$t: ${d.take(180)}".trim()
        }.filter { it.isNotBlank() }

        val firstTitle = TITLE_REGEX.find(itemMatches.first().value)?.groupValues?.getOrNull(1)?.stripCdata()?.cleanHtmlEntities()
            .orEmpty().ifBlank { fallbackTitle }
        val snippet = itemsText.firstOrNull().orEmpty().take(240)
        return Triple(firstTitle, snippet, itemsText.joinToString(" • "))
    }

    private fun normalizeUrl(input: String): String? {
        if (input.isBlank() || input.startsWith("@")) return null
        val candidate = when {
            input.startsWith("http://", ignoreCase = true) || input.startsWith("https://", ignoreCase = true) -> input
            input.contains(".") && !input.contains(" ") -> "https://$input"
            else -> return null
        }
        return candidate
    }

    private fun String.stripCdata(): String =
        replace("<![CDATA[", "").replace("]]>", "").trim()

    private fun String.cleanHtmlEntities(): String =
        replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun normalizeArabicForMatch(input: String): String {
        return input.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "") // diacritics
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
    }

    private companion object {
        const val MAX_BODY_CHARS = 180_000
        const val MAX_EXTRACTED_CHARS = 15_000
        val SCRIPT_STYLE_REGEX = Regex("(?is)<(script|style|noscript|svg)[^>]*>.*?</\\1>")
        val TAG_REGEX = Regex("<[^>]+>")
        val TITLE_REGEX = Regex("(?is)<title[^>]*>(.*?)</title>")
        val META_DESC_REGEX = Regex("(?is)<meta[^>]+name=[\"']description[\"'][^>]+content=[\"'](.*?)[\"']")
        val ITEM_REGEX = Regex("(?is)<(item|entry)[^>]*>.*?</\\1>")
        val DESC_REGEX = Regex("(?is)<(description|summary|content)[^>]*>(.*?)</\\1>")
    }
}
