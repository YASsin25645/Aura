package com.example.data

import kotlinx.coroutines.flow.Flow

data class ScanOutcome(
    val scannedSources: Int,
    val newAlertsCreated: Int,
    val notificationsSent: Int,
    val failedSources: Int,
)

class RasedRepository(
    private val dao: RasedDao,
    private val scanner: WebScannerService,
    private val notifier: BrandAlertNotifier,
    private val aiRepository: AiRepository,
    val prefs: AppPreferences,
) {
    val sources: Flow<List<SourceEntity>> = dao.observeSources()
    val alertRules: Flow<List<AlertRuleEntity>> = dao.observeAlertRules()
    val alertEvents: Flow<List<AlertEventEntity>> = dao.observeAlertEvents()
    val summaries: Flow<List<BusinessSummaryEntity>> = dao.observeSummaries()
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()

    fun hasNotificationPermission(): Boolean = notifier.hasNotificationPermission()

    suspend fun addSource(
        name: String,
        handleOrUrl: String,
        platform: PlatformType,
        category: SourceCategory,
        initialSnippet: String = "",
    ): Long {
        val entity = SourceEntity(
            name = name.trim(),
            handleOrUrl = handleOrUrl.trim(),
            platform = platform.name,
            category = category.name,
            lastFetchedSnippet = initialSnippet.trim(),
            lastFetchStatus = if (initialSnippet.isNotBlank()) "تمت إضافة نص للتحليل" else "جاهز للفحص",
        )
        val id = dao.insertSource(entity)
        if (initialSnippet.isNotBlank()) {
            scanCustomText(entity.copy(id = id), initialSnippet)
        }
        return id
    }

    suspend fun toggleSourceEnabled(source: SourceEntity) {
        dao.updateSource(source.copy(isEnabled = !source.isEnabled))
    }

    suspend fun deleteSource(id: Long) {
        dao.deleteSourceById(id)
    }

    suspend fun addRule(
        keyword: String,
        label: String,
        priority: RulePriority,
        notifyImmediately: Boolean,
    ): Long {
        return dao.insertRule(
            AlertRuleEntity(
                keyword = keyword.trim(),
                label = label.trim().ifBlank { keyword.trim() },
                priority = priority.name,
                notifyImmediately = notifyImmediately,
            ),
        )
    }

    suspend fun toggleRuleEnabled(rule: AlertRuleEntity) {
        dao.updateRule(rule.copy(isEnabled = !rule.isEnabled))
    }

    suspend fun toggleRuleNotify(rule: AlertRuleEntity) {
        dao.updateRule(rule.copy(notifyImmediately = !rule.notifyImmediately))
    }

    suspend fun deleteRule(id: Long) {
        dao.deleteRuleById(id)
    }

    suspend fun markAlertRead(id: Long) = dao.markAlertRead(id)

    suspend fun markAllAlertsRead() {
        dao.markAllAlertsRead()
        dao.clearAllSourceUnread()
    }

    suspend fun deleteAlert(id: Long) = dao.deleteAlertById(id)

    suspend fun deleteSummary(id: Long) = dao.deleteSummaryById(id)

    suspend fun clearChat() = dao.clearChatMessages()

    suspend fun scanAllEnabledSources(): ScanOutcome {
        val enabledSources = dao.getEnabledSources()
        val enabledRules = dao.getEnabledAlertRules()
        val profile = prefs.loadProfile()

        var scanned = 0
        var newAlerts = 0
        var sentNotifs = 0
        var failed = 0

        for (source in enabledSources) {
            val result = scanner.fetchSourceContent(source)
            scanned++
            if (!result.success) failed++

            var sourceNewAlerts = 0
            if (result.fullText.isNotBlank() && enabledRules.isNotEmpty()) {
                val matches = scanner.matchKeywords(
                    text = result.fullText,
                    rules = enabledRules,
                    category = source.categoryEnum(),
                )
                for (match in matches) {
                    val duplicate = dao.findRecentDuplicateAlert(
                        url = result.url,
                        keyword = match.rule.keyword,
                    )
                    if (duplicate == null || System.currentTimeMillis() - duplicate.detectedAt > DUPLICATE_WINDOW_MS) {
                        val alert = AlertEventEntity(
                            sourceId = source.id,
                            sourceName = source.name,
                            platform = source.platform,
                            matchedKeyword = match.rule.keyword,
                            title = result.title,
                            snippet = match.excerpt,
                            url = result.url,
                            severity = match.severity.name,
                            isRead = false,
                            notified = false,
                        )
                        val alertId = dao.insertAlert(alert)
                        val shouldNotify = profile.instantNotificationsEnabled && match.rule.notifyImmediately
                        if (shouldNotify && notifier.sendBrandAlert(alert.copy(id = alertId))) {
                            sentNotifs++
                        }
                        sourceNewAlerts++
                        newAlerts++
                    }
                }
            }

            dao.updateSource(
                source.copy(
                    lastScannedAt = System.currentTimeMillis(),
                    lastFetchedTitle = result.title,
                    lastFetchedSnippet = result.snippet,
                    lastFetchStatus = result.statusLabel,
                    unreadMentions = source.unreadMentions + sourceNewAlerts,
                ),
            )
        }

        prefs.setLastGlobalScanAt(System.currentTimeMillis())
        return ScanOutcome(scanned, newAlerts, sentNotifs, failed)
    }

    suspend fun scanSingleSource(source: SourceEntity): ScanOutcome {
        val enabledRules = dao.getEnabledAlertRules()
        val profile = prefs.loadProfile()
        val result = scanner.fetchSourceContent(source)
        var newAlerts = 0
        var sentNotifs = 0

        if (result.fullText.isNotBlank() && enabledRules.isNotEmpty()) {
            val matches = scanner.matchKeywords(
                text = result.fullText,
                rules = enabledRules,
                category = source.categoryEnum(),
            )
            for (match in matches) {
                val alert = AlertEventEntity(
                    sourceId = source.id,
                    sourceName = source.name,
                    platform = source.platform,
                    matchedKeyword = match.rule.keyword,
                    title = result.title,
                    snippet = match.excerpt,
                    url = result.url,
                    severity = match.severity.name,
                )
                val alertId = dao.insertAlert(alert)
                val shouldNotify = profile.instantNotificationsEnabled && match.rule.notifyImmediately
                val notified = shouldNotify && notifier.sendBrandAlert(alert.copy(id = alertId))
                if (notified) sentNotifs++
                newAlerts++
            }
        }

        dao.updateSource(
            source.copy(
                lastScannedAt = System.currentTimeMillis(),
                lastFetchedTitle = result.title,
                lastFetchedSnippet = result.snippet,
                lastFetchStatus = result.statusLabel,
                unreadMentions = source.unreadMentions + newAlerts,
            ),
        )
        return ScanOutcome(1, newAlerts, sentNotifs, if (result.success) 0 else 1)
    }

    suspend fun scanCustomText(source: SourceEntity, pastedText: String): Int {
        val rules = dao.getEnabledAlertRules()
        val profile = prefs.loadProfile()
        val matches = scanner.matchKeywords(
            text = pastedText,
            rules = rules,
            category = source.categoryEnum(),
        )
        var created = 0
        for (match in matches) {
            val alert = AlertEventEntity(
                sourceId = source.id,
                sourceName = source.name,
                platform = source.platform,
                matchedKeyword = match.rule.keyword,
                title = "رصد نص جديد في ${source.name}",
                snippet = match.excerpt,
                url = source.handleOrUrl,
                severity = match.severity.name,
            )
            val id = dao.insertAlert(alert)
            if (profile.instantNotificationsEnabled && match.rule.notifyImmediately) {
                notifier.sendBrandAlert(alert.copy(id = id))
            }
            created++
        }
        dao.updateSource(
            source.copy(
                lastScannedAt = System.currentTimeMillis(),
                lastFetchedSnippet = pastedText.take(220),
                lastFetchStatus = if (created > 0) "تم رصد $created إشارة" else "تم تحليل النص",
                unreadMentions = source.unreadMentions + created,
            ),
        )
        return created
    }

    suspend fun sendTestInstantAlert(brandName: String): Boolean {
        val alert = AlertEventEntity(
            sourceName = "اختبار التنبيهات الفورية",
            platform = PlatformType.WEB_PAGE.name,
            matchedKeyword = brandName,
            title = "رصد فوري لعلامتك التجارية",
            snippet = "هذا إشعار تجريبي للتأكد من أن نظام تنبيهات راصد الأعمال يعمل فوراً على جهازك.",
            severity = AlertSeverity.OPPORTUNITY.name,
            isRead = false,
            notified = true,
            isSample = true,
        )
        val id = dao.insertAlert(alert)
        return notifier.sendBrandAlert(alert.copy(id = id))
    }

    suspend fun loadStarterTemplates(brandName: String) {
        val starterSources = listOf(
            SourceEntity(
                name = "الحساب الرسمي • إنستغرام",
                handleOrUrl = "@rased_brand",
                platform = PlatformType.INSTAGRAM.name,
                category = SourceCategory.OWN_BRAND.name,
                lastFetchedSnippet = "جاهز لتحليل منشورات وتفاعلات العملاء عبر لصق النص.",
                lastFetchStatus = "قالب جاهز",
            ),
            SourceEntity(
                name = "حساب إكس • أخبار العلامة",
                handleOrUrl = "@rased_news",
                platform = PlatformType.X_TWITTER.name,
                category = SourceCategory.CUSTOMER_FEEDBACK.name,
                lastFetchedSnippet = "متابعة تعليقات العملاء والوسوم المرتبطة بعلامتك.",
                lastFetchStatus = "قالب جاهز",
            ),
            SourceEntity(
                name = "بوابة أخبار التقنية والأعمال",
                handleOrUrl = "https://www.aljazeera.net/xml/rss/all.xml",
                platform = PlatformType.RSS_FEED.name,
                category = SourceCategory.INDUSTRY_NEWS.name,
                lastFetchedSnippet = "خلاصة RSS عامة قابلة للفحص المباشر عبر الإنترنت.",
                lastFetchStatus = "جاهز للفحص",
            ),
            SourceEntity(
                name = "صفحة منافس • لينكدإن",
                handleOrUrl = "https://www.linkedin.com",
                platform = PlatformType.LINKEDIN.name,
                category = SourceCategory.COMPETITOR.name,
                lastFetchedSnippet = "رصد إعلانات التوظيف والشراكات والتحركات التجارية.",
                lastFetchStatus = "قالب جاهز",
            ),
        )
        dao.insertSources(starterSources)
        val starterRules = listOf(
            AlertRuleEntity(
                keyword = brandName,
                label = "اسم علامتي التجارية",
                priority = RulePriority.HIGH.name,
                notifyImmediately = true,
            ),
            AlertRuleEntity(
                keyword = "عرض",
                label = "العروض والخصومات",
                priority = RulePriority.MEDIUM.name,
                notifyImmediately = true,
            ),
            AlertRuleEntity(
                keyword = "الذكاء الاصطناعي",
                label = "أخبار القطاع",
                priority = RulePriority.MEDIUM.name,
                notifyImmediately = false,
            ),
        )
        dao.insertRules(starterRules)
    }

    suspend fun generateSummary(
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
        customFocus: String,
    ): BusinessSummaryEntity {
        val profile = prefs.loadProfile()
        val output = aiRepository.generateBusinessSummary(
            brandName = profile.brandName,
            industry = profile.industry,
            sources = sources,
            alerts = alerts,
            customFocus = customFocus,
        )
        val entity = BusinessSummaryEntity(
            title = output.title,
            executiveSummary = output.executiveSummary,
            opportunitiesJoined = output.opportunities.joinLinesList(),
            competitorSignalsJoined = output.competitorSignals.joinLinesList(),
            recommendationsJoined = output.recommendations.joinLinesList(),
            sentimentLabel = output.sentimentLabel,
            sentimentScore = output.sentimentScore,
            sourcesCount = sources.size,
            alertsCount = alerts.size,
            customFocus = customFocus,
            isSamplePlaceholder = output.isSamplePlaceholder,
        )
        val id = dao.insertSummary(entity)
        return entity.copy(id = id)
    }

    suspend fun sendAgentMessage(
        question: String,
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
        recentHistory: List<ChatMessageEntity>,
        onStreamChunk: (String) -> Unit,
    ) {
        val profile = prefs.loadProfile()
        dao.insertChatMessage(
            ChatMessageEntity(
                role = ChatRole.USER.name,
                text = question.trim(),
                isSamplePlaceholder = false,
            ),
        )
        val reply = aiRepository.chatWithAgent(
            question = question.trim(),
            brandName = profile.brandName,
            industry = profile.industry,
            sources = sources,
            alerts = alerts,
            recentHistory = recentHistory,
            onStreamChunk = onStreamChunk,
        )
        dao.insertChatMessage(
            ChatMessageEntity(
                role = ChatRole.AGENT.name,
                text = reply.text,
                isSamplePlaceholder = reply.isSamplePlaceholder,
            ),
        )
    }

    private companion object {
        const val DUPLICATE_WINDOW_MS = 6L * 60 * 60 * 1000 // 6 hours
    }
}
