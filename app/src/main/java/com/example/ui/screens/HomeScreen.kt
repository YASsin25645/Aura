package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlertEventEntity
import com.example.data.AlertRuleEntity
import com.example.data.AppTab
import com.example.data.BusinessProfile
import com.example.data.BusinessSummaryEntity
import com.example.data.SourceEntity
import com.example.data.platformEnum
import com.example.data.severityEnum
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.MetricTile
import com.example.ui.components.PlatformAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.color
import com.example.ui.components.containerColor
import com.example.ui.components.formatRelativeTimeAr
import com.example.ui.components.icon

@Composable
fun HomeScreen(
    profile: BusinessProfile,
    sources: List<SourceEntity>,
    rules: List<AlertRuleEntity>,
    alerts: List<AlertEventEntity>,
    summaries: List<BusinessSummaryEntity>,
    isScanning: Boolean,
    hasNotificationPermission: Boolean,
    onScanAll: () -> Unit,
    onNavigate: (AppTab) -> Unit,
    onToggleTheme: () -> Unit,
    onRequestNotifications: () -> Unit,
    onTestAlert: () -> Unit,
    onLoadStarters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unreadAlerts = alerts.filter { !it.isRead }
    val latestSummary = summaries.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Executive Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_agent_orb_1797272238414),
                        contentDescription = stringResource(R.string.cd_agent_avatar),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${profile.brandName} • ${profile.industry}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("toggle_theme_button"),
                ) {
                    Icon(
                        imageVector = if (profile.isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Sleek Hero Radar Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_intel_hero_1797272239561),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    modifier = Modifier
                        .matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xD90A1114),
                                    Color(0xB30A1114),
                                    Color(0x700A1114),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = if (hasNotificationPermission) "الرصد الفوري مفعّل" else "فعّل الإشعارات",
                            containerColor = if (hasNotificationPermission) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
                            },
                            contentColor = Color.White,
                            dotColor = if (hasNotificationPermission) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        )
                        Text(
                            text = "آخر فحص: ${formatRelativeTimeAr(profile.lastGlobalScanAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    Text(
                        text = "رادار ذكي يراقب قنواتك التجارية ويلخّص الفرص",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "اربط حسابات التواصل الاجتماعي وصفحات الويب ليصلك إشعار فوري عند ذكر علامتك التجارية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.84f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onScanAll,
                            enabled = !isScanning,
                            modifier = Modifier.testTag("home_scan_now_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_scanning))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Radar,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_scan_now))
                            }
                        }
                        if (!hasNotificationPermission) {
                            FilledTonalButton(
                                onClick = onRequestNotifications,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("home_enable_notif_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("السماح")
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid 2x2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        label = "مصادر متصلة",
                        value = sources.size.toString(),
                        icon = Icons.Filled.Hub,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(AppTab.SOURCES) },
                    )
                    MetricTile(
                        label = "تنبيهات غير مقروءة",
                        value = unreadAlerts.size.toString(),
                        icon = if (hasNotificationPermission) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        tint = if (unreadAlerts.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(AppTab.ALERTS) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        label = "كلمات رصد فعالة",
                        value = rules.count { it.isEnabled }.toString(),
                        icon = Icons.Filled.TrackChanges,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(AppTab.ALERTS) },
                    )
                    MetricTile(
                        label = "خلاصات تجارية",
                        value = summaries.size.toString(),
                        icon = Icons.Filled.Summarize,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(AppTab.SUMMARIES) },
                    )
                }
            }
        }

        // Quick Action Pills
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    QuickActionCard(
                        title = "إضافة قناة أو رابط",
                        icon = Icons.Filled.AddLink,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigate(AppTab.SOURCES) },
                        modifier = Modifier.testTag("quick_add_source"),
                    )
                }
                item {
                    QuickActionCard(
                        title = "اختبار إشعار فوري",
                        icon = Icons.Filled.NotificationsActive,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onTestAlert,
                        modifier = Modifier.testTag("quick_test_alert"),
                    )
                }
                item {
                    QuickActionCard(
                        title = "اسأل الوكيل",
                        icon = Icons.Filled.SmartToy,
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigate(AppTab.AGENT) },
                        modifier = Modifier.testTag("quick_ask_agent"),
                    )
                }
                if (sources.isEmpty()) {
                    item {
                        QuickActionCard(
                            title = "إضافة قوالب جاهزة",
                            icon = Icons.Filled.AutoAwesome,
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = onLoadStarters,
                            modifier = Modifier.testTag("quick_load_starters"),
                        )
                    }
                }
            }
        }

        // Recent Unread Instant Alerts
        item {
            SectionHeader(
                title = "أحدث إشارات العلامة التجارية",
                actionLabel = "عرض الكل",
                onAction = { onNavigate(AppTab.ALERTS) },
            )
        }
        if (alerts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لا توجد إشارات مرصودة حتى الآن",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "أضف كلمات رصد ومصادر أو اضغط «اختبار إشعار فوري» لتجربة التنبيهات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(alerts.take(3), key = { it.id }) { alert ->
                val severity = alert.severityEnum()
                Surface(
                    onClick = { onNavigate(AppTab.ALERTS) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (!alert.isRead) severity.color().copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PlatformAvatar(platform = alert.platformEnum(), sizeDp = 42)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusPill(
                                    text = severity.displayNameAr,
                                    containerColor = severity.containerColor(),
                                    contentColor = severity.color(),
                                )
                                Text(
                                    text = formatRelativeTimeAr(alert.detectedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${alert.matchedKeyword} • ${alert.sourceName}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = alert.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Latest Commercial Briefing Preview
        item {
            SectionHeader(
                title = "آخر خلاصة تجارية",
                actionLabel = "إدارة الخلاصات",
                onAction = { onNavigate(AppTab.SUMMARIES) },
            )
        }
        item {
            FirebaseNoticeBanner()
        }
        item {
            Surface(
                onClick = { onNavigate(AppTab.SUMMARIES) },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (latestSummary != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                text = "${latestSummary.sentimentLabel} (${latestSummary.sentimentScore}%)",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = formatRelativeTimeAr(latestSummary.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = latestSummary.title,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = latestSummary.executiveSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = "ابدأ بتوليد أول خلاصة تجارية لك",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "يجمع راصد الأعمال جميع مصادرك وتنبيهات علامتك التجارية في تقرير تنفيذي منظم بالفرص والتوصيات.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (latestSummary != null) "فتح الخلاصة الكاملة" else "الانتقال لصفحة الخلاصة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
