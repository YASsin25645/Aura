package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppTab(val route: String, val labelAr: String) {
    HOME("home", "الرئيسية"),
    SOURCES("sources", "المصادر"),
    ALERTS("alerts", "التنبيهات"),
    SUMMARIES("summaries", "الخلاصة"),
    AGENT("agent", "الوكيل"),
}

enum class PlatformType(
    val displayNameAr: String,
    val isSocial: Boolean,
    val placeholderHint: String,
    val accentHex: Long,
) {
    INSTAGRAM("إنستغرام", true, "@brandname أو رابط الصفحة", 0xFFE1306C),
    X_TWITTER("إكس (تويتر)", true, "@handle أو رابط الحساب", 0xFF38BDF8),
    TIKTOK("تيك توك", true, "@brand أو رابط القناة", 0xFF2DD4BF),
    LINKEDIN("لينكدإن", true, "رابط صفحة الشركة", 0xFF0A66C2),
    YOUTUBE("يوتيوب", true, "رابط القناة أو الخلاصة", 0xFFEF4444),
    FACEBOOK("فيسبوك", true, "رابط صفحة الأعمال", 0xFF3B82F6),
    WHATSAPP_BUSINESS("واتساب أعمال", true, "قناة واتساب أو وصف", 0xFF22C55E),
    TELEGRAM("تيليجرام", true, "رابط القناة العامة", 0xFF0EA5E9),
    WEB_PAGE("صفحة ويب", false, "https://example.com", 0xFF14B8A6),
    RSS_FEED("خلاصة RSS", false, "https://site.com/feed.xml", 0xFFF5B74F),
}

enum class SourceCategory(val displayNameAr: String) {
    OWN_BRAND("علامتي التجارية"),
    COMPETITOR("منافس"),
    INDUSTRY_NEWS("أخبار القطاع"),
    CUSTOMER_FEEDBACK("آراء العملاء"),
}

enum class RulePriority(val displayNameAr: String) {
    HIGH("عالية"),
    MEDIUM("متوسطة"),
    LOW("منخفضة"),
}

enum class AlertSeverity(val displayNameAr: String) {
    URGENT("عاجل"),
    OPPORTUNITY("فرصة تجارية"),
    INFO("معلومة هامة"),
}

enum class ChatRole {
    USER,
    AGENT,
}

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val handleOrUrl: String,
    val platform: String,
    val category: String,
    val isEnabled: Boolean = true,
    val lastScannedAt: Long? = null,
    val lastFetchedTitle: String = "",
    val lastFetchedSnippet: String = "",
    val lastFetchStatus: String = "بانتظار الفحص",
    val unreadMentions: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val label: String,
    val priority: String = RulePriority.HIGH.name,
    val isEnabled: Boolean = true,
    val notifyImmediately: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "alert_events")
data class AlertEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long? = null,
    val sourceName: String,
    val platform: String,
    val matchedKeyword: String,
    val title: String,
    val snippet: String,
    val url: String = "",
    val severity: String = AlertSeverity.INFO.name,
    val isRead: Boolean = false,
    val notified: Boolean = false,
    val isSample: Boolean = false,
    val detectedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "business_summaries")
data class BusinessSummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val executiveSummary: String,
    val opportunitiesJoined: String,
    val competitorSignalsJoined: String,
    val recommendationsJoined: String,
    val sentimentLabel: String,
    val sentimentScore: Int,
    val sourcesCount: Int,
    val alertsCount: Int,
    val customFocus: String = "",
    val isSamplePlaceholder: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val text: String,
    val isSamplePlaceholder: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

fun SourceEntity.platformEnum(): PlatformType =
    PlatformType.entries.firstOrNull { it.name == platform } ?: PlatformType.WEB_PAGE

fun SourceEntity.categoryEnum(): SourceCategory =
    SourceCategory.entries.firstOrNull { it.name == category } ?: SourceCategory.INDUSTRY_NEWS

fun AlertRuleEntity.priorityEnum(): RulePriority =
    RulePriority.entries.firstOrNull { it.name == priority } ?: RulePriority.MEDIUM

fun AlertEventEntity.severityEnum(): AlertSeverity =
    AlertSeverity.entries.firstOrNull { it.name == severity } ?: AlertSeverity.INFO

fun AlertEventEntity.platformEnum(): PlatformType =
    PlatformType.entries.firstOrNull { it.name == platform } ?: PlatformType.WEB_PAGE

fun ChatMessageEntity.roleEnum(): ChatRole =
    ChatRole.entries.firstOrNull { it.name == role } ?: ChatRole.AGENT

fun String.splitLinesList(): List<String> =
    split("||").map { it.trim() }.filter { it.isNotEmpty() }

fun List<String>.joinLinesList(): String = joinToString("||")
