package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Radar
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlatformType
import com.example.data.SourceCategory
import com.example.data.SourceEntity
import com.example.data.categoryEnum
import com.example.data.platformEnum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlatformAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRelativeTimeAr

private enum class SourceFilter(val labelAr: String) {
    ALL("الكل"),
    SOCIAL("تواصل اجتماعي"),
    WEB("صفحات ويب وRSS"),
    COMPETITORS("منافسون"),
    NEWS("أخبار القطاع"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SourcesScreen(
    sources: List<SourceEntity>,
    isScanning: Boolean,
    onAddSource: (name: String, handleOrUrl: String, platform: PlatformType, category: SourceCategory, snippet: String) -> Unit,
    onToggleEnabled: (SourceEntity) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onScanSingle: (SourceEntity) -> Unit,
    onScanAll: () -> Unit,
    onScanPastedText: (SourceEntity, String) -> Unit,
    onLoadStarters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(SourceFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var sourceForPaste by remember { mutableStateOf<SourceEntity?>(null) }

    val filteredSources = remember(sources, selectedFilter) {
        when (selectedFilter) {
            SourceFilter.ALL -> sources
            SourceFilter.SOCIAL -> sources.filter { it.platformEnum().isSocial }
            SourceFilter.WEB -> sources.filter { !it.platformEnum().isSocial }
            SourceFilter.COMPETITORS -> sources.filter { it.categoryEnum() == SourceCategory.COMPETITOR }
            SourceFilter.NEWS -> sources.filter { it.categoryEnum() == SourceCategory.INDUSTRY_NEWS }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "المصادر المتصلة",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "اربط جميع حسابات التواصل الاجتماعي وصفحات الويب وخلاصات الأخبار",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SourceFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.labelAr) },
                            modifier = Modifier.testTag("source_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (sources.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = onScanAll,
                        enabled = !isScanning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sources_scan_all_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isScanning) stringResource(R.string.action_scanning) else "فحص جميع الروابط المفعّلة (${sources.count { it.isEnabled }})",
                        )
                    }
                }
            }

            if (filteredSources.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Hub,
                        title = if (sources.isEmpty()) "لم تربط أي مصادر بعد" else "لا توجد مصادر ضمن هذا التصنيف",
                        description = if (sources.isEmpty()) {
                            "أضف صفحات الويب العامة، خلاصات RSS، أو حسابات إنستغرام وإكس وتيك توك ولينكدإن لبدء الرصد."
                        } else {
                            "غيّر التصنيف بالأعلى أو أضف مصدراً جديداً."
                        },
                        action = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { showAddSheet = true },
                                    modifier = Modifier.testTag("empty_add_source_button"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_add_source))
                                }
                                if (sources.isEmpty()) {
                                    TextButton(
                                        onClick = onLoadStarters,
                                        modifier = Modifier.testTag("empty_load_starters_button"),
                                    ) {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("إضافة قوالب جاهزة للتجربة")
                                    }
                                }
                            }
                        },
                    )
                }
            } else {
                items(filteredSources, key = { it.id }) { source ->
                    SourceCard(
                        source = source,
                        isScanning = isScanning,
                        onToggleEnabled = { onToggleEnabled(source) },
                        onScanSingle = { onScanSingle(source) },
                        onPasteText = { sourceForPaste = source },
                        onDelete = { onDeleteSource(source.id) },
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .testTag("sources_fab_add"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.cd_add_source),
            )
        }
    }

    if (showAddSheet) {
        AddSourceSheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, handleOrUrl, platform, category, snippet ->
                onAddSource(name, handleOrUrl, platform, category, snippet)
                showAddSheet = false
            },
        )
    }

    sourceForPaste?.let { target ->
        PasteTextScanSheet(
            source = target,
            onDismiss = { sourceForPaste = null },
            onAnalyze = { text ->
                onScanPastedText(target, text)
                sourceForPaste = null
            },
        )
    }
}

@Composable
private fun SourceCard(
    source: SourceEntity,
    isScanning: Boolean,
    onToggleEnabled: () -> Unit,
    onScanSingle: () -> Unit,
    onPasteText: () -> Unit,
    onDelete: () -> Unit,
) {
    val platform = source.platformEnum()
    val category = source.categoryEnum()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlatformAvatar(platform = platform, sizeDp = 44)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = source.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = source.handleOrUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = source.isEnabled,
                    onCheckedChange = { onToggleEnabled() },
                    modifier = Modifier.testTag("source_toggle_${source.id}"),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = platform.displayNameAr,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(
                    text = category.displayNameAr,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (source.unreadMentions > 0) {
                    StatusPill(
                        text = "${source.unreadMentions} إشارة",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error,
                    )
                }
            }

            if (source.lastFetchedSnippet.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = source.lastFetchedSnippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${source.lastFetchStatus} • ${formatRelativeTimeAr(source.lastScannedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPasteText,
                        modifier = Modifier.testTag("source_paste_${source.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DocumentScanner,
                            contentDescription = "تحليل نص منشور",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    IconButton(
                        onClick = onScanSingle,
                        enabled = !isScanning,
                        modifier = Modifier.testTag("source_scan_${source.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Radar,
                            contentDescription = "فحص المصدر",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("source_delete_${source.id}"),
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddSourceSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, PlatformType, SourceCategory, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPlatform by remember { mutableStateOf(PlatformType.INSTAGRAM) }
    var selectedCategory by remember { mutableStateOf(SourceCategory.OWN_BRAND) }
    var name by remember { mutableStateOf("") }
    var handleOrUrl by remember { mutableStateOf("") }
    var initialSnippet by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "ربط قناة تواصل أو صفحة ويب",
                style = MaterialTheme.typography.titleLarge,
            )

            Text("اختر المنصة", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlatformType.entries.forEach { platform ->
                    FilterChip(
                        selected = selectedPlatform == platform,
                        onClick = { selectedPlatform = platform },
                        label = { Text(platform.displayNameAr) },
                    )
                }
            }

            Text("التصنيف التجاري", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SourceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayNameAr) },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم المصدر (مثال: حسابنا على إنستغرام)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_source_name_input"),
            )

            OutlinedTextField(
                value = handleOrUrl,
                onValueChange = { handleOrUrl = it },
                label = { Text(selectedPlatform.placeholderHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_source_url_input"),
            )

            OutlinedTextField(
                value = initialSnippet,
                onValueChange = { initialSnippet = it },
                label = { Text("نص منشور أو وصف اختياري للفحص الفوري") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onSave(name, handleOrUrl, selectedPlatform, selectedCategory, initialSnippet) },
                enabled = name.isNotBlank() && handleOrUrl.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_source_button"),
            ) {
                Text("حفظ وربط المصدر")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasteTextScanSheet(
    source: SourceEntity,
    onDismiss: () -> Unit,
    onAnalyze: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "تحليل نص منشور أو تعليق",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "المصدر: ${source.name} — ألصق نص المنشور أو التعليق لرصد إشارات علامتك التجارية وإرسال إشعار فوري عند المطابقة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("ألصق نص المنشور أو الخبر هنا…") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paste_text_input"),
            )
            Button(
                onClick = { onAnalyze(text) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("analyze_pasted_text_button"),
            ) {
                Icon(Icons.Filled.DocumentScanner, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("فحص النص ورصد العلامة")
            }
        }
    }
}
