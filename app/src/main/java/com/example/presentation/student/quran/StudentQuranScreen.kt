package com.example.presentation.student.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.RecitationType
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentQuranScreen(
    onNavigateBack: () -> Unit,
    viewModel: StudentQuranViewModel = viewModel(factory = AppViewModelProvider)
) {
    val uiState by viewModel.uiState.collectAsState()
    val student by viewModel.currentStudent.collectAsState()
    val allRecitations by viewModel.allRecitations.collectAsState()
    val filteredRecitations by viewModel.filteredRecitations.collectAsState()
    val plans by viewModel.plans.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val recitedSurahs by viewModel.recitedSurahs.collectAsState()

    val selectedTypeFilter by viewModel.selectedTypeFilter.collectAsState()
    val selectedTimeFilter by viewModel.selectedTimeFilter.collectAsState()
    val selectedSurahNumber by viewModel.selectedSurahNumber.collectAsState()
    val selectedRecitationForDetail by viewModel.selectedRecitationForDetail.collectAsState()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = "رحلتي مع القرآن",
                subtitle = "تابع تقدمك في الحفظ والتسميع",
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                // Loading State
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            modifier = Modifier.size(48.dp),
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "جاري تحميل سجل التسميع القرآني...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Error State
                uiState.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "تعذر تحميل سجل التسميع",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.errorMessage ?: "حدث خطأ أثناء الاتصال بقاعدة البيانات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.retry() },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إعادة المحاولة", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Empty State (No Recitations and No Plans Yet)
                allRecitations.isEmpty() && plans.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            NeonCyan.copy(alpha = 0.15f),
                                            NeonPurple.copy(alpha = 0.15f)
                                        )
                                    )
                                )
                                .border(1.dp, NeonCyan.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "لم يبدأ سجل التسميع بعد",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ستظهر هنا رحلتك مع القرآن وخطط الحفظ بعد إضافتها من قبل الأستاذ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // Normal State with Data
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Progress Summary Card
                        item {
                            StudentProgressSummaryCard(stats = stats)
                        }

                        // 1b. Assigned Memorization & Revision Plans Section
                        if (plans.isNotEmpty()) {
                            item {
                                StudentQuranPlansSection(
                                    plans = plans,
                                    onUpdateStatus = { planId, newStatus ->
                                        viewModel.updatePlanStatus(planId, newStatus)
                                    }
                                )
                            }
                        }

                        // 2. Last Recitation Highlight Card
                        if (stats.lastRecitation != null) {
                            item {
                                LastRecitationHighlightCard(
                                    record = stats.lastRecitation!!,
                                    onClick = {
                                        viewModel.selectRecitationForDetail(stats.lastRecitation)
                                    }
                                )
                            }
                        }

                        // 3. Progress by Recitation Type
                        item {
                            RecitationTypeBreakdownSection(stats = stats)
                        }

                        // 4. Recited Surahs Section
                        if (recitedSurahs.isNotEmpty()) {
                            item {
                                RecitedSurahsSection(
                                    surahs = recitedSurahs,
                                    selectedSurahNumber = selectedSurahNumber,
                                    onSurahClick = { viewModel.toggleSurahFilter(it) },
                                    onClearFilter = { viewModel.clearSurahFilter() }
                                )
                            }
                        }

                        // 5. Recitation Log Header & Filter Chips
                        item {
                            RecitationLogFiltersHeader(
                                totalCount = filteredRecitations.size,
                                selectedType = selectedTypeFilter,
                                onTypeSelected = { viewModel.setTypeFilter(it) },
                                selectedTime = selectedTimeFilter,
                                onTimeSelected = { viewModel.setTimeFilter(it) },
                                selectedSurahNumber = selectedSurahNumber,
                                onClearSurahFilter = { viewModel.clearSurahFilter() }
                            )
                        }

                        // 6. Recitation Log List
                        if (filteredRecitations.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(DarkSurfaceVariant)
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Default.FilterList,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "لا توجد جلسات تسميع مطابقة للفلتر المحدد",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = filteredRecitations,
                                key = { it.id.ifBlank { "${it.createdAt}_${it.fromAyah}" } }
                            ) { record ->
                                RecitationLogCard(
                                    record = record,
                                    onClick = {
                                        viewModel.selectRecitationForDetail(record)
                                    }
                                )
                            }
                        }

                        // Bottom Spacer for clean scrolling
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }

            // Session Details Modal Bottom Sheet
            if (selectedRecitationForDetail != null) {
                ModalBottomSheet(
                    onDismissRequest = { viewModel.selectRecitationForDetail(null) },
                    sheetState = sheetState,
                    containerColor = DarkSurface,
                    dragHandle = null,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    RecitationDetailSheetContent(
                        record = selectedRecitationForDetail!!,
                        studentName = student?.name ?: selectedRecitationForDetail!!.studentName,
                        onClose = {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                viewModel.selectRecitationForDetail(null)
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * 1. Progress Summary Card
 * Clean 2x2 grid layout avoiding congestion on mobile phones.
 */
@Composable
fun StudentProgressSummaryCard(stats: StudentQuranProgressStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ملخص التقدم القرآني",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonCyan.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${stats.totalSessionsCount} جلسات مسجلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2x2 Grid of Stats Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card 1: Total Sessions
                StatMiniBox(
                    modifier = Modifier.weight(1f),
                    title = "جلسات التسميع",
                    value = "${stats.totalSessionsCount}",
                    icon = Icons.Default.History,
                    accentColor = NeonPurple
                )

                // Card 2: Average Score
                val avgScoreText = if (stats.totalSessionsCount > 0) {
                    String.format(Locale.US, "%.1f%%", stats.averageScore)
                } else {
                    "—"
                }
                StatMiniBox(
                    modifier = Modifier.weight(1f),
                    title = "متوسط الدرجة",
                    value = avgScoreText,
                    icon = Icons.Default.Star,
                    accentColor = if (stats.averageScore >= 85) SuccessGreen else if (stats.averageScore >= 70) NeonCyan else WarningAmber
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card 3: Best Score
                val bestScoreText = if (stats.totalSessionsCount > 0) {
                    "${stats.bestScore} / 100"
                } else {
                    "—"
                }
                StatMiniBox(
                    modifier = Modifier.weight(1f),
                    title = "أفضل درجة",
                    value = bestScoreText,
                    icon = Icons.Default.EmojiEvents,
                    accentColor = SuccessGreen
                )

                // Card 4: Total Errors
                val errorsText = if (stats.totalSessionsCount > 0) {
                    "${stats.totalErrorsCount}"
                } else {
                    "—"
                }
                StatMiniBox(
                    modifier = Modifier.weight(1f),
                    title = "إجمالي الأخطاء",
                    value = errorsText,
                    icon = Icons.Default.Warning,
                    accentColor = if (stats.totalErrorsCount == 0) SuccessGreen else WarningAmber
                )
            }
        }
    }
}

@Composable
fun StatMiniBox(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 2. Last Recitation Highlight Card
 */
@Composable
fun LastRecitationHighlightCard(
    record: QuranRecitationRecord,
    onClick: () -> Unit
) {
    val perfColor = getPerformanceColor(record.performanceLevel)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.5f), NeonPurple.copy(alpha = 0.5f))))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: "آخر تسميع" + Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "آخر تسميع",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = record.date.ifBlank { "مؤخراً" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Info: Surah Name & Ayahs Range
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سورة ${record.effectiveSurahName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "الآيات ${record.fromAyah} إلى ${record.toAyah} (الجزء ${record.juz})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Type Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(getTypeColor(record.type).copy(alpha = 0.15f))
                        .border(1.dp, getTypeColor(record.type).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = record.type.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = getTypeColor(record.type),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(14.dp))

            // Score and Errors Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score Display
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${record.score}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = perfColor
                    )
                    Text(
                        text = " / 100",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(perfColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = record.performanceLevel.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = perfColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Errors Count
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (record.totalErrors == 0) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (record.totalErrors == 0) SuccessGreen else WarningAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (record.totalErrors == 0) "بدون أخطاء ✨" else "${record.totalErrors} أخطاء",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (record.totalErrors == 0) SuccessGreen else WarningAmber
                    )
                }
            }
        }
    }
}

/**
 * 3. Progress by Recitation Type Breakdown Section
 */
@Composable
fun RecitationTypeBreakdownSection(stats: StudentQuranProgressStats) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "تقدمك حسب نوع التسميع",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // New Memorization Box
            TypeProgressCard(
                modifier = Modifier.weight(1f),
                title = "الحفظ الجديد",
                count = stats.newMemorizationProgress.count,
                averageScore = stats.newMemorizationProgress.averageScore,
                accentColor = NeonCyan
            )

            // Revision Box
            TypeProgressCard(
                modifier = Modifier.weight(1f),
                title = "المراجعة",
                count = stats.revisionProgress.count,
                averageScore = stats.revisionProgress.averageScore,
                accentColor = NeonPurple
            )

            // Consolidation Box
            TypeProgressCard(
                modifier = Modifier.weight(1f),
                title = "التثبيت",
                count = stats.consolidationProgress.count,
                averageScore = stats.consolidationProgress.averageScore,
                accentColor = NeonBlue
            )
        }
    }
}

@Composable
fun TypeProgressCard(
    modifier: Modifier = Modifier,
    title: String,
    count: Int,
    averageScore: Double,
    accentColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (count > 0) String.format(Locale.US, "%.0f%%", averageScore) else "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count جلسات",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (averageScore / 100f).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accentColor,
                trackColor = DarkSurface
            )
        }
    }
}

/**
 * 4. Recited Surahs Section
 */
@Composable
fun RecitedSurahsSection(
    surahs: List<RecitedSurahSummary>,
    selectedSurahNumber: Int?,
    onSurahClick: (Int) -> Unit,
    onClearFilter: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "السور التي تم تسميعها (${surahs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (selectedSurahNumber != null) {
                Text(
                    text = "إلغاء التصفية",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onClearFilter() }
                        .padding(4.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(surahs, key = { it.surahNumber }) { item ->
                val isSelected = selectedSurahNumber == item.surahNumber
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else DarkSurfaceVariant)
                        .border(
                            1.dp,
                            if (isSelected) NeonCyan else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSurahClick(item.surahNumber) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سورة ${item.surahName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${item.recitationsCount} تسميع • أعلى ${item.bestScore}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5. Recitation Log Filters Header
 */
@Composable
fun RecitationLogFiltersHeader(
    totalCount: Int,
    selectedType: RecitationTypeFilter,
    onTypeSelected: (RecitationTypeFilter) -> Unit,
    selectedTime: TimeRangeFilter,
    onTimeSelected: (TimeRangeFilter) -> Unit,
    selectedSurahNumber: Int?,
    onClearSurahFilter: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "سجل التسميع",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$totalCount جلسات",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Active Surah Filter Indicator
        if (selectedSurahNumber != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeonCyan.copy(alpha = 0.12f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تصفية خاصة بسورة رقم $selectedSurahNumber",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    Icons.Default.Close,
                    contentDescription = "إلغاء",
                    tint = NeonCyan,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onClearSurahFilter() }
                )
            }
        }

        // Recitation Type Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RecitationTypeFilter.entries.forEach { filter ->
                val selected = selectedType == filter
                FilterChip(
                    selected = selected,
                    onClick = { onTypeSelected(filter) },
                    label = { Text(filter.displayName, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan,
                        containerColor = DarkSurfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = if (selected) NeonCyan else Color.White.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        }

        // Time Range Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeRangeFilter.entries.forEach { timeFilter ->
                val selected = selectedTime == timeFilter
                FilterChip(
                    selected = selected,
                    onClick = { onTimeSelected(timeFilter) },
                    label = { Text(timeFilter.displayName, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonPurple.copy(alpha = 0.2f),
                        selectedLabelColor = NeonPurple,
                        containerColor = DarkSurfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = if (selected) NeonPurple else Color.White.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        }
    }
}

/**
 * 6. Recitation Log Card
 */
@Composable
fun RecitationLogCard(
    record: QuranRecitationRecord,
    onClick: () -> Unit
) {
    val perfColor = getPerformanceColor(record.performanceLevel)
    val typeColor = getTypeColor(record.type)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("recitation_item_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top Row: Surah Name + Type Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(typeColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = typeColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "سورة ${record.effectiveSurahName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الآيات ${record.fromAyah} إلى ${record.toAyah} (الجزء ${record.juz})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(typeColor.copy(alpha = 0.15f))
                        .border(1.dp, typeColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = record.type.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = typeColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(12.dp))

            // Middle Row: Score, Errors, and Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score & Level
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${record.score}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = perfColor
                    )
                    Text(
                        text = " / 100",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(perfColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = record.performanceLevel.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = perfColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Errors & Date Info
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (record.totalErrors == 0) "بدون أخطاء" else "${record.totalErrors} أخطاء",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (record.totalErrors == 0) SuccessGreen else WarningAmber
                    )
                    Text(
                        text = record.date.ifBlank { "—" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Teacher Notes Preview (if available)
            val teacherNotes = record.teacherNotes.ifBlank { record.notes }
            if (teacherNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkSurface)
                        .border(1.dp, NeonCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "ملاحظات الأستاذ:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            Text(
                                text = teacherNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 7. Recitation Detail Bottom Sheet Content
 * Read-only detailed view for the student.
 */
@Composable
fun RecitationDetailSheetContent(
    record: QuranRecitationRecord,
    studentName: String,
    onClose: () -> Unit
) {
    val perfColor = getPerformanceColor(record.performanceLevel)
    val typeColor = getTypeColor(record.type)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Sheet Drag Indicator & Header
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 36.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.2f))
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "تفاصيل التسميع",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "الطالب: $studentName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Main Session Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
            border = androidx.compose.foundation.BorderStroke(1.dp, typeColor.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "سورة ${record.effectiveSurahName}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الآيات من ${record.fromAyah} إلى ${record.toAyah} (الجزء ${record.juz})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(typeColor.copy(alpha = 0.15f))
                            .border(1.dp, typeColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = record.type.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = typeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "الدرجة المستحقة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${record.score}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = perfColor
                            )
                            Text(
                                text = " / 100",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "تصنيف الأداء",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(perfColor.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = record.performanceLevel.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = perfColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Errors Breakdown Section
        Text(
            text = "تفصيل الأخطاء المسجلة",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        val memErrors = record.memorizationErrors + record.errorBreakdown.memorizationErrors
        val tajErrors = record.tajweedErrors + record.errorBreakdown.tajweedErrors
        val recErrors = record.recitationErrors + record.errorBreakdown.tashkeelErrors + record.errorBreakdown.recitationErrors
        val waqfErrors = record.waqfErrors + record.errorBreakdown.waqfErrors
        val totalErrors = record.totalErrors

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ErrorRow(label = "أخطاء الحفظ والتلقين", count = memErrors)
                ErrorRow(label = "أخطاء التجويد والأحكام", count = tajErrors)
                ErrorRow(label = "أخطاء التلاوة والتشكيل", count = recErrors)
                ErrorRow(label = "أخطاء الوقف والابتداء", count = waqfErrors)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f))
                ErrorRow(label = "إجمالي الأخطاء", count = totalErrors, isTotal = true)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Teacher Notes Section
        val teacherNotes = record.teacherNotes.ifBlank { record.notes }
        if (teacherNotes.isNotBlank()) {
            Text(
                text = "ملاحظات وتوجيهات الأستاذ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = teacherNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Date and Student info footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "تاريخ التسميع: ${record.date.ifBlank { "—" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "للمشاهدة فقط",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun ErrorRow(
    label: String,
    count: Int,
    isTotal: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isTotal) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Normal,
            color = if (isTotal) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (count == 0) "0" else "$count",
            style = if (isTotal) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (count == 0) SuccessGreen else WarningAmber
        )
    }
}

// Utility Helpers for Colors
fun getPerformanceColor(level: PerformanceLevel): Color {
    return when (level) {
        PerformanceLevel.EXCELLENT -> SuccessGreen
        PerformanceLevel.VERY_GOOD -> NeonCyan
        PerformanceLevel.GOOD -> NeonBlue
        PerformanceLevel.ACCEPTABLE -> WarningAmber
        PerformanceLevel.NEEDS_FOLLOW_UP -> Color(0xFFFF5252)
    }
}

fun getTypeColor(type: RecitationType): Color {
    return when (type) {
        RecitationType.NEW_MEMORIZATION -> NeonCyan
        RecitationType.REVISION -> NeonPurple
        RecitationType.CONSOLIDATION -> NeonBlue
    }
}

@Composable
fun StudentQuranPlansSection(
    plans: List<com.example.domain.model.QuranMemorizationPlan>,
    onUpdateStatus: (String, com.example.domain.model.MemorizationPlanStatus) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EventNote,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "خطة الحفظ والمراجعة المقررة (${plans.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                plans.forEach { plan ->
                    val statusColor = when (plan.status) {
                        com.example.domain.model.MemorizationPlanStatus.COMPLETED -> SuccessGreen
                        com.example.domain.model.MemorizationPlanStatus.IN_PROGRESS -> NeonCyan
                        com.example.domain.model.MemorizationPlanStatus.DELAYED,
                        com.example.domain.model.MemorizationPlanStatus.PAUSED -> WarningAmber
                        com.example.domain.model.MemorizationPlanStatus.NOT_STARTED -> NeonPurple
                    }
                    val surahDisplay = plan.surahName.ifBlank { "سورة رقم ${plan.surahNumber}" }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DarkSurfaceVariant)
                            .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "سورة $surahDisplay • الآيات (${plan.fromAyah} - ${plan.toAyah})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${plan.type.displayName} • الموعد المستهدف: ${plan.expectedDate.ifBlank { "غير محدد" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = plan.status.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }

                        if (plan.effectiveNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "ملاحظة الأستاذ: ${plan.effectiveNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (plan.status != com.example.domain.model.MemorizationPlanStatus.COMPLETED) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (plan.status == com.example.domain.model.MemorizationPlanStatus.NOT_STARTED) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onUpdateStatus(
                                                plan.id,
                                                com.example.domain.model.MemorizationPlanStatus.IN_PROGRESS
                                            )
                                        },
                                        label = { Text("بدأت الحفظ", style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = NeonCyan.copy(alpha = 0.12f),
                                            labelColor = NeonCyan
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onUpdateStatus(
                                            plan.id,
                                            com.example.domain.model.MemorizationPlanStatus.COMPLETED
                                        )
                                    },
                                    label = { Text("أتممت التحضير للتسميع ✓", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = SuccessGreen.copy(alpha = 0.15f),
                                        labelColor = SuccessGreen
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

