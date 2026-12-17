package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiSummaryOutput(
    val title: String,
    val executiveSummary: String,
    val opportunities: List<String>,
    val competitorSignals: List<String>,
    val recommendations: List<String>,
    val sentimentLabel: String,
    val sentimentScore: Int,
    val isSamplePlaceholder: Boolean,
)

data class AiChatOutput(
    val text: String,
    val isSamplePlaceholder: Boolean,
)

/**
 * Single AI boundary interface backed by Firebase AI Logic (Gemini).
 */
interface AiRepository {
    suspend fun generateBusinessSummary(
        brandName: String,
        industry: String,
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
        customFocus: String,
    ): AiSummaryOutput

    suspend fun chatWithAgent(
        question: String,
        brandName: String,
        industry: String,
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
        recentHistory: List<ChatMessageEntity>,
        onStreamChunk: (String) -> Unit,
    ): AiChatOutput
}

class FirebaseAiRepository : AiRepository {
    private val summarySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "عنوان تنفيذي موجز للخلاصة التجارية باللغة العربية"),
            "executiveSummary" to Schema.string(description = "فقرة تحليلية تنفيذية واضحة باللغة العربية تلخص وضع العلامة التجارية والمصادر والتنبيهات"),
            "opportunities" to Schema.array(
                items = Schema.string(),
                description = "3 إلى 4 فرص تجارية وتسويقية محددة قابلة للتنفيذ",
            ),
            "competitorSignals" to Schema.array(
                items = Schema.string(),
                description = "2 إلى 3 إشارات أو ملاحظات حول السوق والمنافسين",
            ),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "3 إلى 4 توصيات عملية مرتبة حسب الأولوية",
            ),
            "sentimentLabel" to Schema.string(description = "وصف مختصر لمؤشر الانطباع التجاري مثل: إيجابي ونشط، متوازن، يحتاج انتباه"),
            "sentimentScore" to Schema.integer(description = "رقم صحيح بين 0 و 100 يمثل درجة الانطباع التجاري الإجمالي"),
        ),
    )

    private val summarySystemInstruction: Content = content {
        text(
            "أنت محلل استراتيجي ومستشار ذكاء أعمال محترف تعمل لصالح تطبيق «راصد الأعمال». " +
                "حلّل بيانات حسابات التواصل الاجتماعي وصفحات الويب وتنبيهات العلامة التجارية بدقة وموضوعية باللغة العربية الفصحى السلسة. " +
                "قدّم رؤى تجارية عملية ومباشرة تركّز على زيادة المبيعات، استغلال الفرص، رصد المنافسين، وحماية سمعة العلامة.",
        )
    }

    private val chatSystemInstruction: Content = content {
        text(
            "أنت وكيل الذكاء الاصطناعي التنفيذي في تطبيق «راصد الأعمال». " +
                "تساعد أصحاب الأعمال والمسوقين على تحليل إشارات العلامة التجارية وحسابات التواصل الاجتماعي وصفحات الويب المتصلة. " +
                "أجب دائماً باللغة العربية الواضحة وبأسلوب عملي مباشر ومختصر يركز على القرارات والخطوات التجارية القابلة للتنفيذ. " +
                "استند إلى سياق المصادر والتنبيهات المرفق في كل رسالة ووضّح إن كانت هناك بيانات ناقصة يُنصح بإضافتها.",
        )
    }

    private fun createSummaryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = summarySystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = summarySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primarySummaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400).
        createSummaryModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackSummaryModel by lazy {
        createSummaryModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun generateBusinessSummary(
        brandName: String,
        industry: String,
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
        customFocus: String,
    ): AiSummaryOutput {
        val contextPrompt = buildContextBlock(
            brandName = brandName,
            industry = industry,
            sources = sources,
            alerts = alerts,
        )
        val focusLine = if (customFocus.isNotBlank()) {
            "محور التركيز المطلوب من المستخدم: $customFocus"
        } else {
            "محور التركيز: خلاصة تجارية شاملة للأداء والفرص والمنافسين والتوصيات."
        }
        val prompt = "$contextPrompt\n\n$focusLine\n\nأعد النتيجة ككائن JSON مطابق للمخطط المطلوب فقط."

        val rawJson = runWithFallback(
            primary = primarySummaryModel,
            fallback = fallbackSummaryModel,
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("أعاد نموذج Gemini استجابة فارغة.")
        }

        val json = JSONObject(rawJson)
        val title = json.optString("title").ifBlank { "الخلاصة التجارية لـ $brandName" }
        val executiveSummary = json.getString("executiveSummary")
        val opportunities = json.optJSONArray("opportunities").toStringList()
        val competitorSignals = json.optJSONArray("competitorSignals").toStringList()
        val recommendations = json.optJSONArray("recommendations").toStringList()
        val sentimentLabel = json.optString("sentimentLabel").ifBlank { "متوازن" }
        val sentimentScore = json.optInt("sentimentScore", 65).coerceIn(0, 100)

        return AiSummaryOutput(
            title = title,
            executiveSummary = executiveSummary,
            opportunities = opportunities,
            competitorSignals = competitorSignals,
            recommendations = recommendations,
            sentimentLabel = sentimentLabel,
            sentimentScore = sentimentScore,
            isSamplePlaceholder = false,
        )
    }

    override suspend fun chatWithAgent(
        question: String,
        brandName: String,
        industry: String,
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
        recentHistory: List<ChatMessageEntity>,
        onStreamChunk: (String) -> Unit,
    ): AiChatOutput {
        val historyContents = recentHistory.takeLast(8).map { msg ->
            val role = if (msg.roleEnum() == ChatRole.USER) "user" else "model"
            content(role) { text(msg.text) }
        }
        val contextualUserMessage = buildString {
            appendLine(buildContextBlock(brandName, industry, sources, alerts))
            appendLine()
            appendLine("سؤال المستخدم:")
            append(question)
        }

        val replyText = runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
        ) { model ->
            val chat = model.startChat(history = historyContents)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualUserMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (replyText.isBlank()) {
            throw IllegalStateException("لم يرجع الوكيل أي نص. حاول إعادة صياغة سؤالك.")
        }

        return AiChatOutput(
            text = replyText.trim(),
            isSamplePlaceholder = false,
        )
    }

    private fun buildContextBlock(
        brandName: String,
        industry: String,
        sources: List<SourceEntity>,
        alerts: List<AlertEventEntity>,
    ): String = buildString {
        appendLine("بيانات العمل:")
        appendLine("- العلامة التجارية: $brandName")
        appendLine("- مجال العمل: $industry")
        appendLine("- عدد المصادر المرتبطة: ${sources.size}")
        if (sources.isNotEmpty()) {
            appendLine("- أبرز المصادر:")
            sources.take(10).forEach { src ->
                val snippet = src.lastFetchedSnippet.take(180).replace("\n", " ")
                appendLine("  * [${src.platformEnum().displayNameAr} | ${src.categoryEnum().displayNameAr}] ${src.name} (${src.handleOrUrl}) — آخر محتوى: ${snippet.ifBlank { "لا يوجد نص مسحوب بعد" }}")
            }
        }
        appendLine("- عدد التنبيهات والإشارات المرصودة: ${alerts.size}")
        if (alerts.isNotEmpty()) {
            appendLine("- أحدث التنبيهات:")
            alerts.take(10).forEach { alert ->
                appendLine("  * [${alert.severityEnum().displayNameAr}] كلمة «${alert.matchedKeyword}» في ${alert.sourceName}: ${alert.snippet.take(180)}")
            }
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
    }
}
