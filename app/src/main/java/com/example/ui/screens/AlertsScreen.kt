package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlertEventEntity
import com.example.data.AlertRuleEntity
import com.example.data.AlertSeverity
import com.example.data.BusinessProfile
import com.example.data.RulePriority
import com.example.data.platformEnum
import com.example.data.priorityEnum
import com.example.data.severityEnum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlatformAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.color
import com.example.ui.components.containerColor
import com.example.ui.components.formatRelativeTimeAr
import com.example.ui.components.icon

private enum class AlertLogFilter(val labelAr: String) {
    ALL("الكل"),
    UNREAD("غير مقروء"),
    URGENT("عاجل"),
    OPPORTUNITY("فرص"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    profile: BusinessProfile,
    alerts: List<AlertEventEntity>,
    rules: List<AlertRuleEntity>,
    hasNotificationPermission: Boolean,
    isScanning: Boolean,
    onRequestNotifications: () -> Unit,
    onToggleGlobalAlerts: (Boolean) -> Unit,
    onScanNow: () -> Unit,
    onTestAlert: () -> Unit,
    onMarkAlertRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onAddRule: (keyword: String, label: String, priority: RulePriority, notifyNow: Boolean) -> Unit,
    onToggleRuleEnabled: (AlertRuleEntity) -> Unit,
    onToggleRuleNotify: (AlertRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onSaveBrandProfile: (brandName: String, industry: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = log, 1 = rules
    var logFilter by remember { mutableStateOf(AlertLogFilter.ALL) }
    var showAddRuleSheet by remember { mutableStateOf(false) }
    var showBrandSheet by remember { mutableStateOf(false) }

    val filteredAlerts = remember(alerts, logFilter) {
        when (logFilter) {
            AlertLogFilter.ALL -> alerts
            AlertLogFilter.UNREAD -> alerts.filter { !it.isRead }
            AlertLogFilter.URGENT -> alerts.filter { it.severityEnum() == AlertSeverity.URGENT }
            AlertLogFilter.OPPORTUNITY -> alerts.filter { it.severityEnum() == AlertSeverity.OPPORTUNITY }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "التنبيهات الفورية",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "إشعارات فورية فور رصد علامتك التجارية أو ظهور محتوى هام في مجالك",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Notification Permission & Master Switch Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (hasNotificationPermission) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasNotificationPermission) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (hasNotificationPermission && profile.instantNotificationsEnabled) {
                                        Icons.Filled.NotificationsActive
                                    } else {
                                        Icons.Filled.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (hasNotificationPermission) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                )
                                Column {
                                    Text(
                                        text = if (hasNotificationPermission) "إشعارات النظام مفعّلة" else "إذن الإشعارات مطلوب",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "يتم تنبيهك فور مطابقة أي كلمة رصد أثناء الفحص",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (hasNotificationPermission) {
                                Switch(
                                    checked = profile.instantNotificationsEnabled,
                                    onCheckedChange = onToggleGlobalAlerts,
                                    modifier = Modifier.testTag("global_alerts_switch"),
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (!hasNotificationPermission) {
                                Button(
                                    onClick = onRequestNotifications,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("request_notifications_button"),
                                ) {
                                    Text(stringResource(R.string.action_enable_notifications))
                                }
                            }
                            OutlinedButton(
                                onClick = onScanNow,
                                enabled = !isScanning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("alerts_scan_now_button"),
                            ) {
                                Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isScanning) "جاري…" else "فحص فوري")
                            }
                            OutlinedButton(
                                onClick = onTestAlert,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("alerts_test_notification_button"),
                            ) {
                                Text("إشعار تجريبي", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Segmented Toggle: Log vs Rules
            item {
                val options = listOf("سجل التنبيهات (${alerts.size})", "قواعد الرصد (${rules.size})")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                            onClick = { sectionIndex = index },
                            selected = sectionIndex == index,
                            modifier = Modifier.testTag("alerts_segment_$index"),
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (sectionIndex == 0) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(AlertLogFilter.entries) { filter ->
                                FilterChip(
                                    selected = logFilter == filter,
                                    onClick = { logFilter = filter },
                                    label = { Text(filter.labelAr) },
                                )
                            }
                        }
                        if (alerts.any { !it.isRead }) {
                            IconButton(
                                onClick = onMarkAllRead,
                                modifier = Modifier.testTag("mark_all_alerts_read"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = "تحديد الكل كمقروء",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                if (filteredAlerts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.NotificationsActive,
                            title = "لا توجد تنبيهات مطابقة",
                            description = "أضف كلمات مفتاحية في تبويب «قواعد الرصد» ثم افحص مصادرك أو اضغط «إشعار تجريبي» لاختبار التنبيهات.",
                            action = {
                                Button(onClick = onTestAlert) {
                                    Text(stringResource(R.string.action_test_alert))
                                }
                            },
                        )
                    }
                } else {
                    items(filteredAlerts, key = { it.id }) { alert ->
                        AlertEventCard(
                            alert = alert,
                            onMarkRead = { onMarkAlertRead(alert.id) },
                            onDelete = { onDeleteAlert(alert.id) },
                            onOpenUrl = {
                                val u = alert.url.trim()
                                if (u.startsWith("http://") || u.startsWith("https://")) {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(u))
                                    runCatching { context.startActivity(intent) }
                                }
                            },
                        )
                    }
                }
            } else {
                // Brand Profile Editor Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Business,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                                Column {
                                    Text(profile.brandName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = profile.industry,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showBrandSheet = true },
                                modifier = Modifier.testTag("edit_brand_profile_button"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تعديل")
                            }
                        }
                    }
                }

                if (rules.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.TrackChanges,
                            title = "أضف كلمات رصد لعلامتك",
                            description = "مثال: اسم شركتك، اسم المنتج، منافس رئيسي، أو كلمات مثل (عرض، شكوى، إطلاق جديد).",
                            action = {
                                Button(onClick = { showAddRuleSheet = true }) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_add_rule))
                                }
                            },
                        )
                    }
                } else {
                    items(rules, key = { it.id }) { rule ->
                        RuleCard(
                            rule = rule,
                            onToggleEnabled = { onToggleRuleEnabled(rule) },
                            onToggleNotify = { onToggleRuleNotify(rule) },
                            onDelete = { onDeleteRule(rule.id) },
                        )
                    }
                }
            }
        }

        if (sectionIndex == 1) {
            FloatingActionButton(
                onClick = { showAddRuleSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
                    .testTag("alerts_add_rule_fab"),
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_rule))
            }
        }
    }

    if (showAddRuleSheet) {
        AddRuleSheet(
            onDismiss = { showAddRuleSheet = false },
            onSave = { keyword, label, priority, notify ->
                onAddRule(keyword, label, priority, notify)
                showAddRuleSheet = false
            },
        )
    }

    if (showBrandSheet) {
        EditBrandSheet(
            initialBrand = profile.brandName,
            initialIndustry = profile.industry,
            onDismiss = { showBrandSheet = false },
            onSave = { b, i ->
                onSaveBrandProfile(b, i)
                showBrandSheet = false
            },
        )
    }
}

@Composable
private fun AlertEventCard(
    alert: AlertEventEntity,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
    onOpenUrl: () -> Unit,
) {
    val severity = alert.severityEnum()
    val hasValidUrl = alert.url.startsWith("http://") || alert.url.startsWith("https://")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (!alert.isRead) severity.color().copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(severity.color()),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlatformAvatar(platform = alert.platformEnum(), sizeDp = 38)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${alert.sourceName} • ${formatRelativeTimeAr(alert.detectedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        text = severity.displayNameAr,
                        containerColor = severity.containerColor(),
                        contentColor = severity.color(),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "الكلمة: ${alert.matchedKeyword}",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                    if (alert.isSample) {
                        StatusPill(
                            text = "تجريبي",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Text(
                    text = alert.snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasValidUrl) {
                        IconButton(onClick = onOpenUrl) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_link),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                    if (!alert.isRead) {
                        IconButton(
                            onClick = onMarkRead,
                            modifier = Modifier.testTag("mark_alert_read_${alert.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = stringResource(R.string.cd_mark_read),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_alert_${alert.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: AlertRuleEntity,
    onToggleEnabled: () -> Unit,
    onToggleNotify: () -> Unit,
    onDelete: () -> Unit,
) {
    val priority = rule.priorityEnum()
    val priorityColor = when (priority) {
        RulePriority.HIGH -> MaterialTheme.colorScheme.error
        RulePriority.MEDIUM -> MaterialTheme.colorScheme.secondary
        RulePriority.LOW -> MaterialTheme.colorScheme.tertiary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(priorityColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrackChanges,
                            contentDescription = null,
                            tint = priorityColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(rule.keyword, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${rule.label} • أولوية ${priority.displayNameAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = { onToggleEnabled() },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = rule.notifyImmediately,
                    onClick = onToggleNotify,
                    leadingIcon = {
                        Icon(
                            imageVector = if (rule.notifyImmediately) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (rule.notifyImmediately) "إشعار فوري" else "سجل صامت") },
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddRuleSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, RulePriority, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var keyword by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(RulePriority.HIGH) }
    var notifyNow by remember { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("إضافة قاعدة رصد فورية", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = keyword,
                onValueChange = { keyword = it },
                label = { Text("الكلمة المفتاحية أو اسم العلامة") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_rule_keyword_input"),
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("وصف مختصر (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("الأولوية", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RulePriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.displayNameAr) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("إرسال إشعار فوري عند الرصد", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = notifyNow, onCheckedChange = { notifyNow = it })
            }
            Button(
                onClick = { onSave(keyword, label, priority, notifyNow) },
                enabled = keyword.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_rule_button"),
            ) {
                Text("حفظ قاعدة الرصد")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBrandSheet(
    initialBrand: String,
    initialIndustry: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var brand by remember { mutableStateOf(initialBrand) }
    var industry by remember { mutableStateOf(initialIndustry) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("بيانات علامتك التجارية", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("اسم العلامة التجارية أو الشركة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = industry,
                onValueChange = { industry = it },
                label = { Text("مجال العمل (مثال: التجارة الإلكترونية، العقارات)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSave(brand, industry) },
                enabled = brand.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("حفظ التغييرات")
            }
        }
    }
}
