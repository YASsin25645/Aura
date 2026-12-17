package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertEventEntity
import com.example.data.AlertRuleEntity
import com.example.data.AppPreferences
import com.example.data.AppTab
import com.example.data.BrandAlertNotifier
import com.example.data.BusinessProfile
import com.example.data.BusinessSummaryEntity
import com.example.data.ChatMessageEntity
import com.example.data.FirebaseAiRepository
import com.example.data.PlatformType
import com.example.data.RasedDatabase
import com.example.data.RasedRepository
import com.example.data.RulePriority
import com.example.data.SourceCategory
import com.example.data.SourceEntity
import com.example.data.WebScannerService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

class MainViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {
    private val repository: RasedRepository = RasedRepository(
        dao = RasedDatabase.getInstance(application).rasedDao(),
        scanner = WebScannerService(),
        notifier = BrandAlertNotifier(application),
        aiRepository = FirebaseAiRepository(),
        prefs = AppPreferences(application),
    )

    val sources: StateFlow<List<SourceEntity>> = repository.sources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertRules: StateFlow<List<AlertRuleEntity>> = repository.alertRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertEvents: StateFlow<List<AlertEventEntity>> = repository.alertEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summaries: StateFlow<List<BusinessSummaryEntity>> = repository.summaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _profile = MutableStateFlow(repository.prefs.loadProfile())
    val profile: StateFlow<BusinessProfile> = _profile.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isGeneratingSummary = MutableStateFlow(false)
    val isGeneratingSummary: StateFlow<Boolean> = _isGeneratingSummary.asStateFlow()

    private val _isAgentTyping = MutableStateFlow(false)
    val isAgentTyping: StateFlow<Boolean> = _isAgentTyping.asStateFlow()

    private val _streamingAgentReply = MutableStateFlow<String?>(null)
    val streamingAgentReply: StateFlow<String?> = _streamingAgentReply.asStateFlow()

    private val _summaryError = MutableStateFlow<String?>(null)
    val summaryError: StateFlow<String?> = _summaryError.asStateFlow()

    private val _agentError = MutableStateFlow<String?>(null)
    val agentError: StateFlow<String?> = _agentError.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(repository.hasNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openTabFromRoute(route: String?) {
        if (route.isNullOrBlank()) return
        AppTab.entries.firstOrNull { it.route == route }?.let { _currentTab.value = it }
    }

    fun refreshNotificationPermission() {
        _hasNotificationPermission.value = repository.hasNotificationPermission()
    }

    fun toggleDarkTheme() {
        val next = !_profile.value.isDarkTheme
        repository.prefs.setDarkTheme(next)
        _profile.value = _profile.value.copy(isDarkTheme = next)
    }

    fun setInstantNotificationsEnabled(enabled: Boolean) {
        repository.prefs.setInstantNotificationsEnabled(enabled)
        _profile.value = _profile.value.copy(instantNotificationsEnabled = enabled)
    }

    fun saveBrandProfile(brandName: String, industry: String) {
        repository.prefs.saveBrandProfile(brandName, industry)
        _profile.value = repository.prefs.loadProfile()
        emitMessage("تم حفظ بيانات علامتك التجارية بنجاح.")
    }

    fun addSource(
        name: String,
        handleOrUrl: String,
        platform: PlatformType,
        category: SourceCategory,
        initialSnippet: String = "",
    ) {
        if (name.isBlank() || handleOrUrl.isBlank()) {
            emitMessage("يرجى إدخال اسم المصدر والرابط أو اسم الحساب.")
            return
        }
        viewModelScope.launch {
            try {
                repository.addSource(name, handleOrUrl, platform, category, initialSnippet)
                emitMessage("تم ربط «${name.trim()}» بنجاح.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("تعذّر حفظ المصدر: ${e.localizedMessage ?: "خطأ غير متوقع"}")
            }
        }
    }

    fun toggleSourceEnabled(source: SourceEntity) {
        viewModelScope.launch {
            repository.toggleSourceEnabled(source)
        }
    }

    fun deleteSource(id: Long) {
        viewModelScope.launch {
            repository.deleteSource(id)
            emitMessage("تم حذف المصدر.")
        }
    }

    fun scanAllSources() {
        if (_isScanning.value) return
        if (sources.value.isEmpty()) {
            emitMessage("أضف مصدراً واحداً على الأقل لبدء الفحص.")
            return
        }
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val outcome = repository.scanAllEnabledSources()
                _profile.value = repository.prefs.loadProfile()
                val msg = when {
                    outcome.newAlertsCreated > 0 && outcome.notificationsSent > 0 ->
                        "تم فحص ${outcome.scannedSources} مصدر • رُصد ${outcome.newAlertsCreated} تنبيه وأُرسل ${outcome.notificationsSent} إشعار."
                    outcome.newAlertsCreated > 0 ->
                        "تم فحص ${outcome.scannedSources} مصدر • رُصد ${outcome.newAlertsCreated} تنبيه جديد في السجل."
                    else ->
                        "تم فحص ${outcome.scannedSources} مصدر • لا توجد إشارات جديدة حالياً."
                }
                emitMessage(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("حدث خطأ أثناء الفحص: ${e.localizedMessage ?: "تحقق من الشبكة"}")
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun scanSingleSource(source: SourceEntity) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val outcome = repository.scanSingleSource(source)
                val msg = if (outcome.newAlertsCreated > 0) {
                    "رُصد ${outcome.newAlertsCreated} تنبيه في «${source.name}»."
                } else {
                    "تم فحص «${source.name}» — لا توجد إشارات مطابقة جديدة."
                }
                emitMessage(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("تعذّر فحص المصدر حالياً.")
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun scanPastedPostText(source: SourceEntity, pastedText: String) {
        if (pastedText.isBlank()) {
            emitMessage("ألصق نص المنشور أو الخبر أولاً.")
            return
        }
        viewModelScope.launch {
            val matches = repository.scanCustomText(source, pastedText)
            val msg = if (matches > 0) {
                "تم رصد $matches إشارة مطابقة وأُضيفت للتنبيهات الفورية."
            } else {
                "تم تحليل النص وحفظه • لم تُرصد كلمات رصد مطابقة."
            }
            emitMessage(msg)
        }
    }

    fun addRule(
        keyword: String,
        label: String,
        priority: RulePriority,
        notifyImmediately: Boolean,
    ) {
        if (keyword.isBlank()) {
            emitMessage("يرجى إدخال الكلمة المفتاحية أو اسم العلامة.")
            return
        }
        viewModelScope.launch {
            repository.addRule(keyword, label, priority, notifyImmediately)
            emitMessage("تمت إضافة قاعدة الرصد «${keyword.trim()}».")
        }
    }

    fun toggleRuleEnabled(rule: AlertRuleEntity) {
        viewModelScope.launch { repository.toggleRuleEnabled(rule) }
    }

    fun toggleRuleNotify(rule: AlertRuleEntity) {
        viewModelScope.launch { repository.toggleRuleNotify(rule) }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch {
            repository.deleteRule(id)
            emitMessage("تم حذف قاعدة الرصد.")
        }
    }

    fun markAlertRead(id: Long) {
        viewModelScope.launch { repository.markAlertRead(id) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            repository.markAllAlertsRead()
            emitMessage("تم تحديد جميع التنبيهات كمقروءة.")
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch { repository.deleteAlert(id) }
    }

    fun sendTestInstantAlert() {
        viewModelScope.launch {
            refreshNotificationPermission()
            val sent = repository.sendTestInstantAlert(_profile.value.brandName)
            val msg = if (sent) {
                "تم إرسال إشعار فوري تجريبي وإضافته إلى سجل التنبيهات."
            } else {
                "تمت إضافة التنبيه للسجل • فعّل إذن الإشعارات لعرضه أعلى الشاشة."
            }
            emitMessage(msg)
        }
    }

    fun loadStarterTemplates() {
        viewModelScope.launch {
            repository.loadStarterTemplates(_profile.value.brandName)
            emitMessage("تمت إضافة قوالب قنوات التواصل وقواعد الرصد الجاهزة.")
        }
    }

    fun dismissSummaryError() {
        _summaryError.value = null
    }

    fun dismissAgentError() {
        _agentError.value = null
    }

    fun generateSummary(customFocus: String) {
        if (_isGeneratingSummary.value) return
        viewModelScope.launch {
            _isGeneratingSummary.value = true
            _summaryError.value = null
            try {
                repository.generateSummary(
                    sources = sources.value,
                    alerts = alertEvents.value,
                    customFocus = customFocus.trim(),
                )
                emitMessage("تم توليد خلاصة تجارية ذكية عبر Gemini بنجاح.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Summary generation timed out", e)
                val msg = "انتهت مهلة الاتصال بـ Gemini. يرجى المحاولة مرة أخرى."
                _summaryError.value = msg
                emitMessage(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Summary generation failed", e)
                val msg = e.localizedMessage ?: "تعذّر توليد الخلاصة عبر Gemini."
                _summaryError.value = msg
                emitMessage(msg)
            } finally {
                _isGeneratingSummary.value = false
            }
        }
    }

    fun deleteSummary(id: Long) {
        viewModelScope.launch { repository.deleteSummary(id) }
    }

    fun sendAgentMessage(question: String) {
        if (question.isBlank() || _isAgentTyping.value) return
        val historySnapshot = chatMessages.value.takeLast(8)
        viewModelScope.launch {
            _isAgentTyping.value = true
            _agentError.value = null
            _streamingAgentReply.value = null
            try {
                repository.sendAgentMessage(
                    question = question,
                    sources = sources.value,
                    alerts = alertEvents.value,
                    recentHistory = historySnapshot,
                    onStreamChunk = { partial ->
                        _streamingAgentReply.value = partial
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Agent chat timed out", e)
                val msg = "انتهت مهلة رد الوكيل. يرجى المحاولة مجدداً."
                _agentError.value = msg
                emitMessage(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent chat failed", e)
                val msg = e.localizedMessage ?: "تعذّر الاتصال بوكيل Gemini حالياً."
                _agentError.value = msg
                emitMessage(msg)
            } finally {
                _streamingAgentReply.value = null
                _isAgentTyping.value = false
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChat()
            emitMessage("تم مسح سجل المحادثة.")
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }
}
