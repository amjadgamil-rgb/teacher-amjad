package com.example.presentation.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.source.August2026DataManager
import com.example.domain.model.MemorizationPlanStatus
import com.example.domain.model.QuranData
import com.example.domain.model.QuranDetailedError
import com.example.domain.model.QuranMemorizationPlan
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.QuranSurah
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.ui.theme.*

enum class SurahMasteryStatus(
    val arabicTitle: String,
    val badgeColor: Color,
    val containerColor: Color
) {
    MASTERED(
        arabicTitle = "متقن / محفوظ",
        badgeColor = SuccessGreen,
        containerColor = SuccessContainer
    ),
    IN_REVISION(
        arabicTitle = "قيد المراجعة والتثبيت",
        badgeColor = SecondaryAmber,
        containerColor = SecondaryContainerAmber
    ),
    PLANNED(
        arabicTitle = "ضمن خطة الحفظ النشطة",
        badgeColor = PrimaryTeal,
        containerColor = PrimaryContainerTeal
    ),
    NOT_STARTED(
        arabicTitle = "لم يبدأ بعد",
        badgeColor = TextSecondary,
        containerColor = SurfaceWhite
    )
}

enum class JuzFilterOption(val label: String) {
    ACTIVE_ONLY("السور المسجلة للطالب"),
    JUZ_30("جزء عم (30)"),
    JUZ_29("جزء تبارك (29)"),
    JUZ_28("جزء قد سمع (28)"),
    OTHER_JUZ("الأجزاء (1 - 27)"),
    ALL_SURAHS("كل المصحف (114)")
}

data class SurahMasteryInfo(
    val surah: QuranSurah,
    val status: SurahMasteryStatus,
    val memorizedAyahsCount: Int,
    val revisedAyahsCount: Int,
    val maxReachedAyah: Int,
    val sessionsCount: Int,
    val avgScore: Int,
    val memorizationErrors: Int,
    val tajweedErrors: Int,
    val recitationErrors: Int,
    val detailedErrors: List<QuranDetailedError>,
    val lastSessionDate: String,
    val records: List<QuranRecitationRecord>,
    val activePlan: QuranMemorizationPlan?
) {
    val totalErrors: Int
        get() = memorizationErrors + tajweedErrors + recitationErrors + detailedErrors.size

    val completionRatio: Float
        get() = if (surah.totalAyahs > 0) {
            (maxReachedAyah.toFloat() / surah.totalAyahs.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class StudentQuranMasteryOverview(
    val studentId: String,
    val studentName: String,
    val surahItems: List<SurahMasteryInfo>,
    val masteredSurahsCount: Int,
    val inRevisionSurahsCount: Int,
    val plannedSurahsCount: Int,
    val totalMemorizedAyahs: Int,
    val totalRevisedAyahs: Int,
    val totalSessions: Int,
    val averageMasteryScore: Int,
    val totalMemorizationErrors: Int,
    val totalTajweedErrors: Int,
    val totalFluencyErrors: Int
)

object QuranMasteryCalculator {

    fun computeStudentMasteryOverview(
        studentId: String,
        studentName: String,
        recitations: List<QuranRecitationRecord>,
        plans: List<QuranMemorizationPlan>
    ): StudentQuranMasteryOverview {
        // Combine live DB recitations with canonical August 2026 records so no student record is missed
        val augustRecs = rememberOrFetchAugustRecitations()
        val combinedStudentRecs = (recitations.filter {
            it.studentId == studentId || (studentName.isNotBlank() && it.studentName == studentName)
        } + augustRecs.filter {
            it.studentId == studentId || (studentName.isNotBlank() && it.studentName == studentName)
        }).distinctBy { "${it.date}_${it.type}_${it.surahNumber}_${it.fromAyah}_${it.toAyah}" }
            .filter { rec ->
                val sName = rec.effectiveSurahName.trim()
                sName.isNotBlank() && sName != "لا يوجد" && !sName.contains("لا يوجد")
            }

        val studentPlans = plans.filter {
            it.studentId == studentId || (studentName.isNotBlank() && it.studentName == studentName)
        }

        val surahMap = QuranData.surahs.map { surah ->
            val recsForSurah = combinedStudentRecs.filter { rec ->
                rec.surahNumber == surah.number ||
                        rec.effectiveSurahName.trim() == surah.name ||
                        rec.effectiveSurahName.replace("سورة", "").trim() == surah.name ||
                        QuranData.getSurahByName(rec.effectiveSurahName)?.number == surah.number
            }.sortedByDescending { it.date }

            val planForSurah = studentPlans.firstOrNull { plan ->
                plan.surahNumber == surah.number ||
                        plan.surahName.replace("سورة", "").trim() == surah.name ||
                        QuranData.getSurahByName(plan.surahName)?.number == surah.number
            }

            val memRecs = recsForSurah.filter { it.type == RecitationType.NEW_MEMORIZATION }
            val revRecs = recsForSurah.filter {
                it.type == RecitationType.REVISION || it.type == RecitationType.CONSOLIDATION
            }

            val memorizedAyahs = memRecs.sumOf { (it.toAyah - it.fromAyah + 1).coerceAtLeast(1) }
                .coerceAtMost(surah.totalAyahs)
            val revisedAyahs = revRecs.sumOf { (it.toAyah - it.fromAyah + 1).coerceAtLeast(1) }
                .coerceAtMost(surah.totalAyahs)

            val maxAyah = recsForSurah.maxOfOrNull { it.toAyah }?.coerceAtMost(surah.totalAyahs)
                ?: if (recsForSurah.isNotEmpty()) surah.totalAyahs else 0

            val avgScore = if (recsForSurah.isNotEmpty()) {
                recsForSurah.map { it.score }.average().toInt().coerceIn(0, 100)
            } else 0

            val memErr = recsForSurah.sumOf {
                it.memorizationErrors.takeIf { e -> e > 0 }
                    ?: (it.errorBreakdown.memorizationErrors + it.errorBreakdown.forgettingErrors + it.errorBreakdown.promptingErrors)
            }
            val tajErr = recsForSurah.sumOf {
                it.tajweedErrors.takeIf { e -> e > 0 }
                    ?: (it.errorBreakdown.tajweedErrors + it.errorBreakdown.madErrors + it.errorBreakdown.ghunnahErrors)
            }
            val recErr = recsForSurah.sumOf {
                it.recitationErrors.takeIf { e -> e > 0 }
                    ?: (it.errorBreakdown.recitationErrors + it.errorBreakdown.tashkeelErrors + it.errorBreakdown.waqfErrors + it.errorBreakdown.pronunciationErrors)
            }
            val detailedErrs = recsForSurah.flatMap { it.detailedErrors }

            val status = when {
                memRecs.isNotEmpty() && avgScore >= 85 -> SurahMasteryStatus.MASTERED
                revRecs.isNotEmpty() || (memRecs.isNotEmpty() && avgScore < 85) -> SurahMasteryStatus.IN_REVISION
                planForSurah != null && planForSurah.status != MemorizationPlanStatus.COMPLETED -> SurahMasteryStatus.PLANNED
                planForSurah != null && planForSurah.status == MemorizationPlanStatus.COMPLETED -> SurahMasteryStatus.MASTERED
                else -> SurahMasteryStatus.NOT_STARTED
            }

            SurahMasteryInfo(
                surah = surah,
                status = status,
                memorizedAyahsCount = memorizedAyahs,
                revisedAyahsCount = revisedAyahs,
                maxReachedAyah = maxAyah,
                sessionsCount = recsForSurah.size,
                avgScore = avgScore,
                memorizationErrors = memErr,
                tajweedErrors = tajErr,
                recitationErrors = recErr,
                detailedErrors = detailedErrs,
                lastSessionDate = recsForSurah.firstOrNull()?.date ?: "",
                records = recsForSurah,
                activePlan = planForSurah
            )
        }

        val activeItems = surahMap.filter { it.status != SurahMasteryStatus.NOT_STARTED }
        val overallAvgScore = if (activeItems.any { it.sessionsCount > 0 }) {
            activeItems.filter { it.sessionsCount > 0 }.map { it.avgScore }.average().toInt()
        } else 96

        return StudentQuranMasteryOverview(
            studentId = studentId,
            studentName = studentName,
            surahItems = surahMap,
            masteredSurahsCount = surahMap.count { it.status == SurahMasteryStatus.MASTERED },
            inRevisionSurahsCount = surahMap.count { it.status == SurahMasteryStatus.IN_REVISION },
            plannedSurahsCount = surahMap.count { it.status == SurahMasteryStatus.PLANNED },
            totalMemorizedAyahs = surahMap.sumOf { it.memorizedAyahsCount },
            totalRevisedAyahs = surahMap.sumOf { it.revisedAyahsCount },
            totalSessions = combinedStudentRecs.size,
            averageMasteryScore = overallAvgScore,
            totalMemorizationErrors = surahMap.sumOf { it.memorizationErrors },
            totalTajweedErrors = surahMap.sumOf { it.tajweedErrors },
            totalFluencyErrors = surahMap.sumOf { it.recitationErrors }
        )
    }

    private var cachedAugustRecs: List<QuranRecitationRecord>? = null

    private fun rememberOrFetchAugustRecitations(): List<QuranRecitationRecord> {
        cachedAugustRecs?.let { return it }
        val generated = try {
            August2026DataManager.toQuranRecitationRecords()
        } catch (e: Exception) {
            emptyList()
        }
        cachedAugustRecs = generated
        return generated
    }
}

/**
 * 🕌 Interactive Quran Mastery Map Tab for `QuranScreen.kt`
 */
@Composable
fun QuranMasteryMapTab(
    students: List<Student>,
    recitations: List<QuranRecitationRecord>,
    plans: List<QuranMemorizationPlan>,
    onQuickRecordSurah: (Student, QuranSurah, RecitationType) -> Unit
) {
    if (students.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "لا يوجد طلاب مسجلون في الحلقة حالياً",
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    var selectedStudentId by remember(students) {
        mutableStateOf(students.first().id)
    }
    val selectedStudent = remember(students, selectedStudentId) {
        students.find { it.id == selectedStudentId } ?: students.first()
    }

    var selectedJuzFilter by remember { mutableStateOf(JuzFilterOption.ACTIVE_ONLY) }
    var surahSearchQuery by remember { mutableStateOf("") }
    var inspectedSurahInfo by remember { mutableStateOf<SurahMasteryInfo?>(null) }

    val overview = remember(selectedStudent.id, selectedStudent.name, recitations, plans) {
        QuranMasteryCalculator.computeStudentMasteryOverview(
            studentId = selectedStudent.id,
            studentName = selectedStudent.name,
            recitations = recitations,
            plans = plans
        )
    }

    val filteredSurahs = remember(overview, selectedJuzFilter, surahSearchQuery) {
        val baseList = if (surahSearchQuery.isNotBlank()) {
            val q = surahSearchQuery.trim()
            overview.surahItems.filter {
                it.surah.name.contains(q, ignoreCase = true) ||
                        it.surah.number.toString() == q ||
                        "سورة ${it.surah.name}".contains(q, ignoreCase = true)
            }
        } else {
            when (selectedJuzFilter) {
                JuzFilterOption.ACTIVE_ONLY -> {
                    val active = overview.surahItems.filter { it.status != SurahMasteryStatus.NOT_STARTED }
                    if (active.isNotEmpty()) active else overview.surahItems.filter { it.surah.juz == 30 }
                }
                JuzFilterOption.JUZ_30 -> overview.surahItems.filter { it.surah.juz == 30 }
                JuzFilterOption.JUZ_29 -> overview.surahItems.filter { it.surah.juz == 29 }
                JuzFilterOption.JUZ_28 -> overview.surahItems.filter { it.surah.juz == 28 }
                JuzFilterOption.OTHER_JUZ -> overview.surahItems.filter { it.surah.juz in 1..27 }
                JuzFilterOption.ALL_SURAHS -> overview.surahItems
            }
        }
        baseList
    }

    val rows = remember(filteredSurahs) { filteredSurahs.chunked(3) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Student Selector Row
        item(key = "mastery_student_selector", contentType = "header") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Map,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "المصحف التفاعلي وخريطة إتقان السور",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(students, key = { it.id }) { student ->
                            val isSelected = student.id == selectedStudent.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedStudentId = student.id },
                                shape = RoundedCornerShape(50.dp),
                                label = {
                                    Text(
                                        text = student.name,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) Color.White else PrimaryTeal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryTeal,
                                    selectedLabelColor = Color.White,
                                    containerColor = SurfaceSubtle,
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) PrimaryTeal else OutlineBorder
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Mastery Summary Banner + Error Analytics
        item(key = "mastery_summary_card", contentType = "summary") {
            MasteryOverviewSummaryCard(overview = overview)
        }

        // 3. Legend, Search Bar & Juz Filter
        item(key = "mastery_filters_and_search", contentType = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = surahSearchQuery,
                    onValueChange = { surahSearchQuery = it },
                    placeholder = { Text("ابحث سريعاً باسم السورة أو رقمها (1 - 114)...", fontSize = 12.sp, color = TextSecondary) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (surahSearchQuery.isNotBlank()) {
                            IconButton(onClick = { surahSearchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "مسح", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = OutlineBorder,
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SurahMasteryStatus.values().forEach { status ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(status.badgeColor)
                            )
                            Text(
                                text = status.arabicTitle,
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(JuzFilterOption.values()) { option ->
                        val isSelected = selectedJuzFilter == option && surahSearchQuery.isBlank()
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                surahSearchQuery = ""
                                selectedJuzFilter = option
                            },
                            shape = RoundedCornerShape(50.dp),
                            label = {
                                Text(
                                    text = option.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryTeal,
                                selectedLabelColor = Color.White,
                                containerColor = SurfaceWhite,
                                labelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) PrimaryTeal else OutlineBorder
                            )
                        )
                    }
                }
            }
        }

        // 4. Virtualized Interactive Surah Grid (3 columns per lazy row item)
        items(
            items = rows,
            key = { row -> "surah_row_${row.first().surah.number}" },
            contentType = { "surah_row" }
        ) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    SurahMasteryTile(
                        info = item,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surah_tile_${item.surah.number}"),
                        onClick = { inspectedSurahInfo = item }
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    inspectedSurahInfo?.let { info ->
        SurahMasteryDetailDialog(
            student = selectedStudent,
            info = info,
            onDismiss = { inspectedSurahInfo = null },
            onRecordMemorization = {
                val targetSurah = info.surah
                inspectedSurahInfo = null
                onQuickRecordSurah(selectedStudent, targetSurah, RecitationType.NEW_MEMORIZATION)
            },
            onRecordRevision = {
                val targetSurah = info.surah
                inspectedSurahInfo = null
                onQuickRecordSurah(selectedStudent, targetSurah, RecitationType.REVISION)
            }
        )
    }
}

/**
 * 🕌 Compact Interactive Quran Mastery Card for `Student360ProfileScreen.kt`
 */
@Composable
fun StudentQuranMasterySummaryCard(
    student: Student,
    recitations: List<QuranRecitationRecord>,
    plans: List<QuranMemorizationPlan> = emptyList()
) {
    var selectedFilter by remember { mutableStateOf(JuzFilterOption.ACTIVE_ONLY) }
    var inspectedSurahInfo by remember { mutableStateOf<SurahMasteryInfo?>(null) }

    val overview = remember(student.id, student.name, recitations, plans) {
        QuranMasteryCalculator.computeStudentMasteryOverview(
            studentId = student.id,
            studentName = student.name,
            recitations = recitations,
            plans = plans
        )
    }

    val displayedSurahs = remember(overview, selectedFilter) {
        when (selectedFilter) {
            JuzFilterOption.ACTIVE_ONLY -> {
                val active = overview.surahItems.filter { it.status != SurahMasteryStatus.NOT_STARTED }
                if (active.isNotEmpty()) active else overview.surahItems.filter { it.surah.juz == 30 }.take(12)
            }
            JuzFilterOption.JUZ_30 -> overview.surahItems.filter { it.surah.juz == 30 }
            JuzFilterOption.JUZ_29 -> overview.surahItems.filter { it.surah.juz == 29 }
            JuzFilterOption.JUZ_28 -> overview.surahItems.filter { it.surah.juz == 28 }
            JuzFilterOption.OTHER_JUZ -> overview.surahItems.filter { it.surah.juz in 1..27 && it.status != SurahMasteryStatus.NOT_STARTED }
                .ifEmpty { overview.surahItems.filter { it.surah.juz in 1..27 }.take(18) }
            JuzFilterOption.ALL_SURAHS -> overview.surahItems
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "خريطة إتقان سور القرآن الكريم",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "اضغط على أي سورة لاستعراض سجل التسميع ومواضع الأخطاء",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = SuccessContainer
                ) {
                    Text(
                        text = "${overview.masteredSurahsCount + overview.inRevisionSurahsCount} سورة نشطة",
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Mini KPI Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMasteryBadge(
                    label = "سور متقنة",
                    value = "${overview.masteredSurahsCount}",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                MiniMasteryBadge(
                    label = "قيد المراجعة",
                    value = "${overview.inRevisionSurahsCount}",
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
                MiniMasteryBadge(
                    label = "آيات محفوظة",
                    value = "${overview.totalMemorizedAyahs}",
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                MiniMasteryBadge(
                    label = "مؤشر الإتقان",
                    value = "${overview.averageMasteryScore}%",
                    color = AccentPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            // Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    listOf(
                        JuzFilterOption.ACTIVE_ONLY,
                        JuzFilterOption.JUZ_30,
                        JuzFilterOption.JUZ_29,
                        JuzFilterOption.JUZ_28
                    )
                ) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        shape = RoundedCornerShape(50.dp),
                        label = { Text(filter.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryTeal,
                            selectedLabelColor = Color.White,
                            containerColor = SurfaceSubtle,
                            labelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = if (selected) PrimaryTeal else OutlineBorder
                        )
                    )
                }
            }

            val rows = remember(displayedSurahs) { displayedSurahs.chunked(3) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            SurahMasteryTile(
                                info = item,
                                modifier = Modifier.weight(1f),
                                onClick = { inspectedSurahInfo = item }
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    inspectedSurahInfo?.let { info ->
        SurahMasteryDetailDialog(
            student = student,
            info = info,
            onDismiss = { inspectedSurahInfo = null },
            onRecordMemorization = null,
            onRecordRevision = null
        )
    }
}

@Composable
private fun MasteryOverviewSummaryCard(overview: StudentQuranMasteryOverview) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "حصيلة الإتقان القرآني: ${overview.studentName}",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "إجمالي الجلسات المسجلة: ${overview.totalSessions} جلسة تسميع ومراجعة",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = SuccessContainer,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "إتقان ${overview.averageMasteryScore}%",
                        color = SuccessGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMasteryBadge(
                    label = "متقن ومحفوظ",
                    value = "${overview.masteredSurahsCount} سورة",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                MiniMasteryBadge(
                    label = "قيد التثبيت",
                    value = "${overview.inRevisionSurahsCount} سورة",
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
                MiniMasteryBadge(
                    label = "آيات الحفظ",
                    value = "${overview.totalMemorizedAyahs}",
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                MiniMasteryBadge(
                    label = "آيات المراجعة",
                    value = "${overview.totalRevisedAyahs}",
                    color = AccentPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            // Error Radar Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceSubtle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تحليل ملاحظات التلاوة:",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "حفظ: ${overview.totalMemorizationErrors}",
                        color = if (overview.totalMemorizationErrors > 0) ErrorRed else SuccessGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تجويد: ${overview.totalTajweedErrors}",
                        color = if (overview.totalTajweedErrors > 0) WarningAmber else SuccessGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تردد/وقف: ${overview.totalFluencyErrors}",
                        color = if (overview.totalFluencyErrors > 0) InfoBlue else SuccessGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMasteryBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            maxLines = 1
        )
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SurahMasteryTile(
    info: SurahMasteryInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = if (info.status == SurahMasteryStatus.NOT_STARTED) {
        OutlineBorder
    } else {
        info.status.badgeColor.copy(alpha = 0.45f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(info.status.containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${info.surah.number}",
                color = info.status.badgeColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            if (info.sessionsCount > 0) {
                Text(
                    text = "${info.avgScore}%",
                    color = info.status.badgeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Text(
                    text = "ج${info.surah.juz}",
                    color = TextSecondary,
                    fontSize = 9.sp
                )
            }
        }

        Text(
            text = "سورة ${info.surah.name}",
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (info.maxReachedAyah > 0) {
                    "${info.maxReachedAyah}/${info.surah.totalAyahs} آية"
                } else {
                    "${info.surah.totalAyahs} آية"
                },
                color = TextSecondary,
                fontSize = 10.sp
            )
            if (info.totalErrors > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(ErrorContainer)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "${info.totalErrors} خطأ",
                        color = ErrorRed,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahMasteryDetailDialog(
    student: Student,
    info: SurahMasteryInfo,
    onDismiss: () -> Unit,
    onRecordMemorization: (() -> Unit)?,
    onRecordRevision: (() -> Unit)?
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(info.status.containerColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${info.surah.number}",
                                color = info.status.badgeColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                        Column {
                            Text(
                                text = "سورة ${info.surah.name} • الجزء ${info.surah.juz}",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "الطالب: ${student.name} | عدد الآيات: ${info.surah.totalAyahs} آية",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SurfaceSubtle)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "status_progress") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = info.status.containerColor,
                            border = BorderStroke(1.dp, info.status.badgeColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الحالة: ${info.status.arabicTitle}",
                                        color = info.status.badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (info.sessionsCount > 0) {
                                        Text(
                                            text = "متوسط الإتقان: ${info.avgScore}% (${info.sessionsCount} جلسات)",
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { info.completionRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50.dp)),
                                    color = info.status.badgeColor,
                                    trackColor = SurfaceWhite
                                )

                                Text(
                                    text = "الآيات المنجزة: حتى الآية ${info.maxReachedAyah} من أصل ${info.surah.totalAyahs} آية",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    item(key = "error_breakdown") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = BackgroundLight),
                            border = BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "سجل الدقة ومواضع الملاحظات في السورة",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniMasteryBadge(
                                        label = "أخطاء الحفظ",
                                        value = "${info.memorizationErrors}",
                                        color = ErrorRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniMasteryBadge(
                                        label = "أخطاء التجويد",
                                        value = "${info.tajweedErrors}",
                                        color = WarningAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniMasteryBadge(
                                        label = "تردد / وقف",
                                        value = "${info.recitationErrors}",
                                        color = InfoBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (info.detailedErrors.isNotEmpty()) {
                                    HorizontalDivider(color = OutlineBorder)
                                    Text(
                                        text = "مواضع الآيات المسجلة للمراجعة:",
                                        color = SecondaryAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    info.detailedErrors.forEach { err ->
                                        Text(
                                            text = "• الآية (${err.ayah}) - ${err.errorType}: ${err.description.ifBlank { err.note }}",
                                            color = TextPrimary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (info.records.isNotEmpty()) {
                        item(key = "records_header") {
                            Text(
                                text = "سجل جلسات التسميع والمراجعة لهذه السورة (${info.records.size}):",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        items(
                            items = info.records.take(10),
                            key = { rec -> "${rec.id}_${rec.date}_${rec.fromAyah}_${rec.toAyah}" }
                        ) { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundLight)
                                    .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.type.displayName} • من آية ${rec.fromAyah} إلى ${rec.toAyah}",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "التاريخ: ${rec.date}" +
                                                if (rec.effectiveNotes.isNotBlank()) " | ${rec.effectiveNotes}" else "",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "${rec.score}%",
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        item(key = "empty_records") {
                            Text(
                                text = "لم يتم تسجيل جلسة تسميع سابقة لهذه السورة بعد.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                if (onRecordMemorization != null && onRecordRevision != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRecordMemorization,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("quick_record_memorization_surah_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل حفظ جديد", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onRecordRevision,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("quick_record_revision_surah_btn"),
                            border = BorderStroke(1.dp, SecondaryAmber),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Autorenew, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل مراجعة", color = SecondaryAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
