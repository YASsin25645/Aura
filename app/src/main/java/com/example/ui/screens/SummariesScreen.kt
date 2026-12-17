package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessSummaryEntity
import com.example.data.splitLinesList
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRelativeTimeAr

@Composable
fun SummariesScreen(
    summaries: List<BusinessSummaryEntity>,
    sourcesCount: Int,
    alertsCount: Int,
    isGenerating: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onGenerateSummary: (String) -> Unit,
    onDeleteSummary: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var focusInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "الخلاصة التجارية",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "تقارير تنفيذية تلخّص قنوات التواصل والويب والفرص والتوصيات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            FirebaseNoticeBanner()
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        androidx.compose.material3.TextButton(onClick = onDismissError) {
                            Text("إخفاء")
                        }
                    }
                }
            }
        }

        // Generator Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("إنشاء خلاصة جديدة", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            text = "$sourcesCount مصدر • $alertsCount تنبيه",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    OutlinedTextField(
                        value = focusInput,
                        onValueChange = { focusInput = it },
                        label = { Text("تركيز خاص (اختياري: مثال «عروض المنافسين» أو «زيادة المبيعات»)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_focus_input"),
                    )
                    Button(
                        onClick = {
                            onGenerateSummary(focusInput)
                            focusInput = ""
                        },
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_summary_button"),
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جاري إعداد الخلاصة…")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_generate_summary))
                        }
                    }
                }
            }
        }

        if (summaries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Summarize,
                    title = "لا توجد خلاصات محفوظة بعد",
                    description = "اضغط «توليد خلاصة تجارية» لإعداد أول تقرير تنفيذي يجمع مصادرك وإشارات علامتك التجارية.",
                )
            }
        } else {
            items(summaries, key = { it.id }) { summary ->
                SummaryCard(
                    summary = summary,
                    onShare = {
                        val shareText = buildShareText(summary)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, summary.title)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "مشاركة الخلاصة التجارية"))
                        }
                    },
                    onDelete = { onDeleteSummary(summary.id) },
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    summary: BusinessSummaryEntity,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val opportunities = summary.opportunitiesJoined.splitLinesList()
    val signals = summary.competitorSignalsJoined.splitLinesList()
    val recommendations = summary.recommendationsJoined.splitLinesList()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = if (summary.isSamplePlaceholder) "نسخة سابقة" else stringResource(R.string.ai_placeholder_badge),
                        containerColor = if (summary.isSamplePlaceholder) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (summary.isSamplePlaceholder) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    )
                    StatusPill(
                        text = formatRelativeTimeAr(summary.createdAt),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("share_summary_${summary.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_summary),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_summary_${summary.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = summary.title,
                style = MaterialTheme.typography.titleLarge,
            )

            // Sentiment Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "مؤشر الانطباع التجاري: ${summary.sentimentLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${summary.sentimentScore}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { (summary.sentimentScore / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }

            Text(
                text = summary.executiveSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (opportunities.isNotEmpty()) {
                SummaryBulletsSection(
                    title = "فرص النمو والتسويق",
                    items = opportunities,
                    icon = Icons.Filled.TrendingUp,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
            if (signals.isNotEmpty()) {
                SummaryBulletsSection(
                    title = "إشارات المنافسين والسوق",
                    items = signals,
                    icon = Icons.Filled.Lightbulb,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            }
            if (recommendations.isNotEmpty()) {
                SummaryBulletsSection(
                    title = "توصيات عملية مقترحة",
                    items = recommendations,
                    icon = Icons.Filled.CheckCircle,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SummaryBulletsSection(
    title: String,
    items: List<String>,
    icon: ImageVector,
    tint: Color,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            items.forEach { bullet ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tint),
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun buildShareText(summary: BusinessSummaryEntity): String {
    val opps = summary.opportunitiesJoined.splitLinesList().joinToString("\n") { "• $it" }
    val sigs = summary.competitorSignalsJoined.splitLinesList().joinToString("\n") { "• $it" }
    val recs = summary.recommendationsJoined.splitLinesList().joinToString("\n") { "• $it" }
    return buildString {
        appendLine(summary.title)
        appendLine("مؤشر الانطباع: ${summary.sentimentLabel} (${summary.sentimentScore}%)")
        appendLine()
        appendLine(summary.executiveSummary)
        if (opps.isNotBlank()) {
            appendLine("\nفرص النمو:")
            appendLine(opps)
        }
        if (sigs.isNotBlank()) {
            appendLine("\nإشارات المنافسين:")
            appendLine(sigs)
        }
        if (recs.isNotBlank()) {
            appendLine("\nالتوصيات:")
            appendLine(recs)
        }
    }
}
