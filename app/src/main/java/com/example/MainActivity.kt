package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.data.BrandAlertNotifier
import com.example.ui.MainViewModel
import com.example.ui.screens.AgentScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.screens.SummariesScreen
import com.example.ui.theme.RasedTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val initialRoute = intent?.getStringExtra(BrandAlertNotifier.EXTRA_OPEN_TAB)
        setContent {
            val viewModel: MainViewModel = viewModel()
            LaunchedEffect(initialRoute) {
                if (!initialRoute.isNullOrBlank()) {
                    viewModel.openTabFromRoute(initialRoute)
                }
            }
            RasedApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

private fun AppTab.selectedIcon(): ImageVector = when (this) {
    AppTab.HOME -> Icons.Filled.Dashboard
    AppTab.SOURCES -> Icons.Filled.Hub
    AppTab.ALERTS -> Icons.Filled.Notifications
    AppTab.SUMMARIES -> Icons.Filled.Summarize
    AppTab.AGENT -> Icons.Filled.SmartToy
}

private fun AppTab.unselectedIcon(): ImageVector = when (this) {
    AppTab.HOME -> Icons.Outlined.Dashboard
    AppTab.SOURCES -> Icons.Outlined.Hub
    AppTab.ALERTS -> Icons.Outlined.Notifications
    AppTab.SUMMARIES -> Icons.Outlined.Summarize
    AppTab.AGENT -> Icons.Outlined.SmartToy
}

@Composable
private fun RasedApp(viewModel: MainViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val rules by viewModel.alertRules.collectAsStateWithLifecycle()
    val alerts by viewModel.alertEvents.collectAsStateWithLifecycle()
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val isGeneratingSummary by viewModel.isGeneratingSummary.collectAsStateWithLifecycle()
    val isAgentTyping by viewModel.isAgentTyping.collectAsStateWithLifecycle()
    val streamingAgentReply by viewModel.streamingAgentReply.collectAsStateWithLifecycle()
    val summaryError by viewModel.summaryError.collectAsStateWithLifecycle()
    val agentError by viewModel.agentError.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshNotificationPermission()
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshNotificationPermission()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != AppTab.HOME) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

    val unreadAlertsCount = alerts.count { !it.isRead }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RasedTheme(darkTheme = profile.isDarkTheme) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                unreadAlerts = unreadAlertsCount,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.labelAr,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        modifier = Modifier.testTag("rail_${tab.route}"),
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                unreadAlerts = unreadAlertsCount,
                                            )
                                        },
                                        label = { Text(tab.labelAr, maxLines = 1) },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp),
                            ) {
                                when (currentTab) {
                                    AppTab.HOME -> HomeScreen(
                                        profile = profile,
                                        sources = sources,
                                        rules = rules,
                                        alerts = alerts,
                                        summaries = summaries,
                                        isScanning = isScanning,
                                        hasNotificationPermission = hasNotificationPermission,
                                        onScanAll = viewModel::scanAllSources,
                                        onNavigate = viewModel::selectTab,
                                        onToggleTheme = viewModel::toggleDarkTheme,
                                        onRequestNotifications = requestNotifications,
                                        onTestAlert = viewModel::sendTestInstantAlert,
                                        onLoadStarters = viewModel::loadStarterTemplates,
                                    )

                                    AppTab.SOURCES -> SourcesScreen(
                                        sources = sources,
                                        isScanning = isScanning,
                                        onAddSource = viewModel::addSource,
                                        onToggleEnabled = viewModel::toggleSourceEnabled,
                                        onDeleteSource = viewModel::deleteSource,
                                        onScanSingle = viewModel::scanSingleSource,
                                        onScanAll = viewModel::scanAllSources,
                                        onScanPastedText = viewModel::scanPastedPostText,
                                        onLoadStarters = viewModel::loadStarterTemplates,
                                    )

                                    AppTab.ALERTS -> AlertsScreen(
                                        profile = profile,
                                        alerts = alerts,
                                        rules = rules,
                                        hasNotificationPermission = hasNotificationPermission,
                                        isScanning = isScanning,
                                        onRequestNotifications = requestNotifications,
                                        onToggleGlobalAlerts = viewModel::setInstantNotificationsEnabled,
                                        onScanNow = viewModel::scanAllSources,
                                        onTestAlert = viewModel::sendTestInstantAlert,
                                        onMarkAlertRead = viewModel::markAlertRead,
                                        onMarkAllRead = viewModel::markAllAlertsRead,
                                        onDeleteAlert = viewModel::deleteAlert,
                                        onAddRule = viewModel::addRule,
                                        onToggleRuleEnabled = viewModel::toggleRuleEnabled,
                                        onToggleRuleNotify = viewModel::toggleRuleNotify,
                                        onDeleteRule = viewModel::deleteRule,
                                        onSaveBrandProfile = viewModel::saveBrandProfile,
                                    )

                                    AppTab.SUMMARIES -> SummariesScreen(
                                        summaries = summaries,
                                        sourcesCount = sources.size,
                                        alertsCount = alerts.size,
                                        isGenerating = isGeneratingSummary,
                                        errorMessage = summaryError,
                                        onDismissError = viewModel::dismissSummaryError,
                                        onGenerateSummary = viewModel::generateSummary,
                                        onDeleteSummary = viewModel::deleteSummary,
                                    )

                                    AppTab.AGENT -> AgentScreen(
                                        messages = chatMessages,
                                        isTyping = isAgentTyping,
                                        streamingReply = streamingAgentReply,
                                        errorMessage = agentError,
                                        onDismissError = viewModel::dismissAgentError,
                                        onSendMessage = viewModel::sendAgentMessage,
                                        onClearChat = viewModel::clearChat,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    unreadAlerts: Int,
) {
    val iconVector = if (selected) tab.selectedIcon() else tab.unselectedIcon()
    if (tab == AppTab.ALERTS && unreadAlerts > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ) {
                    Text(if (unreadAlerts > 99) "99+" else unreadAlerts.toString())
                }
            },
        ) {
            Icon(imageVector = iconVector, contentDescription = tab.labelAr)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = tab.labelAr)
    }
}
