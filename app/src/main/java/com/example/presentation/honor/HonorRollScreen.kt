package com.example.presentation.honor

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HonorRollScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCertificates: (studentId: String?) -> Unit,
    onNavigateToStudentDetail: (studentId: String) -> Unit,
    viewModel: HonorRollViewModel = viewModel(factory = AppViewModelProvider)
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "لوحة الشرف والمتفوقين",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "🏆",
                            fontSize = 20.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("btn_honor_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    // Button to open Certificates Archive & Generator
                    FilledTonalButton(
                        onClick = { onNavigateToCertificates(null) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = SecondaryContainerAmber,
                            contentColor = SecondaryAmber
                        ),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("btn_open_certificates_hub")
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "شهادات التقدير",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "الشهادات",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNavigateToCertificates(null) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.AddModerator,
                        contentDescription = "منح شهادة تقدير",
                        tint = Color.White
                    )
                },
                text = {
                    Text(
                        text = "منح شهادة شرف",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                containerColor = PrimaryTeal,
                modifier = Modifier.testTag("fab_issue_certificate")
            )
        },
        containerColor = BackgroundLight
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("honor_roll_list"),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Quranic Motivation Banner
            item {
                MotivationalBanner()
            }

            // 2. Summary KPI Metric Row
            item {
                StatsRow(
                    totalStudents = uiState.totalStudentsCount,
                    highestScore = uiState.highestAverageScore,
                    totalCertificates = uiState.totalCertificatesCount
                )
            }

            // 3. Section Filter Chips (الكل / حلقة ربيعة / المدرسة الحكومية)
            item {
                SectionFilterChips(
                    selectedFilter = uiState.selectedFilter,
                    onSelectFilter = { viewModel.setFilter(it) },
                    quranCount = uiState.activeQuranStudentsCount,
                    schoolCount = uiState.activeSchoolStudentsCount,
                    totalCount = uiState.totalStudentsCount
                )
            }

            // 4. Sort Criteria Selector
            item {
                SortCriteriaRow(
                    selectedSort = uiState.selectedSort,
                    onSelectSort = { viewModel.setSort(it) }
                )
            }

            // 5. Search Bar
            item {
                SearchStudentBar(
                    query = uiState.searchQuery,
                    onQueryChange = { viewModel.setSearchQuery(it) }
                )
            }

            // 6. Royal Podium for Top 3 (منصة التتويج الملكية)
            if (uiState.topThreeStudents.isNotEmpty() && uiState.searchQuery.isBlank()) {
                item {
                    Text(
                        text = "👑 منصة التتويج الملكية (المراكز الثلاثة الأولى)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SecondaryAmber,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    RoyalPodiumView(
                        topThree = uiState.topThreeStudents,
                        onStudentClick = { onNavigateToStudentDetail(it.student.id) },
                        onAwardClick = { onNavigateToCertificates(it.student.id) }
                    )
                }
            }

            // 7. Full Ranked Honor List Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📋 قائمة الشرف والترتيب العام (${uiState.allRankedStudents.size} طالب)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }

            // 8. Student Honor Cards
            if (uiState.allRankedStudents.isEmpty()) {
                item {
                    EmptyHonorState()
                }
            } else {
                items(
                    items = uiState.allRankedStudents,
                    key = { it.student.id.ifBlank { it.student.name } }
                ) { item ->
                    HonorStudentCard(
                        item = item,
                        onStudentClick = { onNavigateToStudentDetail(item.student.id) },
                        onAwardClick = { onNavigateToCertificates(item.student.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MotivationalBanner() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            SecondaryContainerAmber.copy(alpha = 0.55f),
                            SurfaceWhite,
                            PrimaryContainerTeal.copy(alpha = 0.55f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "﴿ وَفِي ذَٰلِكَ فَلْيَتَنَافَسِ الْمُتَنَافِسُونَ ﴾",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PrimaryTeal,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "لوحة تكريم واحتفاء بالطلاب المتفوقين والمتميزين في حلقة ربيعة بن كعب الأسلمي والمدرسة الحكومية",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun StatsRow(
    totalStudents: Int,
    highestScore: Double,
    totalCertificates: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatKpiCard(
            title = "الطلاب المكرمون",
            value = "$totalStudents طالب",
            icon = Icons.Default.Groups,
            color = Color(0xFF38BDF8),
            modifier = Modifier.weight(1f)
        )
        StatKpiCard(
            title = "أعلى معدل تفوق",
            value = "$highestScore%",
            icon = Icons.Default.Star,
            color = Color(0xFFD4AF37),
            modifier = Modifier.weight(1f)
        )
        StatKpiCard(
            title = "شهادات صادرة",
            value = "$totalCertificates شهادة",
            icon = Icons.Default.WorkspacePremium,
            color = Color(0xFF10B981),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatKpiCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = title,
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SectionFilterChips(
    selectedFilter: HonorRollFilter,
    onSelectFilter: (HonorRollFilter) -> Unit,
    quranCount: Int,
    schoolCount: Int,
    totalCount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Triple(HonorRollFilter.ALL, "الكل ($totalCount)", "🌟"),
            Triple(HonorRollFilter.QURAN, "حلقة ربيعة ($quranCount)", "🕌"),
            Triple(HonorRollFilter.SCHOOL, "المدرسة الحكومية ($schoolCount)", "🏫")
        ).forEach { (filter, label, emoji) ->
            val isSelected = selectedFilter == filter
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectFilter(filter) }
                    .testTag("filter_chip_${filter.name}"),
                shape = RoundedCornerShape(50.dp),
                color = if (isSelected) PrimaryTeal else SurfaceWhite,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) PrimaryTeal else OutlineBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = emoji, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isSelected) Color.White else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SortCriteriaRow(
    selectedSort: HonorRollSortCriteria,
    onSelectSort: (HonorRollSortCriteria) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(HonorRollSortCriteria.values()) { criteria ->
            val isSelected = selectedSort == criteria
            FilterChip(
                selected = isSelected,
                onClick = { onSelectSort(criteria) },
                shape = RoundedCornerShape(50.dp),
                label = {
                    Text(
                        text = criteria.title,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryContainerTeal,
                    selectedLabelColor = PrimaryTeal,
                    containerColor = SurfaceWhite,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = if (isSelected) PrimaryTeal else OutlineBorder
                ),
                modifier = Modifier.testTag("sort_chip_${criteria.name}")
            )
        }
    }
}

@Composable
private fun SearchStudentBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = "ابحث عن طالب بالاسم أو الرقم الأكاديمي...",
                fontSize = 13.sp,
                color = TextSecondary
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = TextSecondary
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "مسح البحث",
                        tint = TextSecondary
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = PrimaryTeal,
            unfocusedBorderColor = OutlineBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("search_honor_students")
    )
}

/**
 * منصة التتويج الملكية للمراكز الثلاثة الأولى
 */
@Composable
private fun RoyalPodiumView(
    topThree: List<HonorRollStudent>,
    onStudentClick: (HonorRollStudent) -> Unit,
    onAwardClick: (HonorRollStudent) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                // Second Place (Right/Left)
                if (topThree.size >= 2) {
                    PodiumPillar(
                        item = topThree[1],
                        rank = 2,
                        height = 135.dp,
                        pillarColor = Color(0xFFC0C0C0),
                        medalEmoji = "🥈",
                        onStudentClick = { onStudentClick(topThree[1]) },
                        onAwardClick = { onAwardClick(topThree[1]) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // First Place (Center, Tallest)
                if (topThree.isNotEmpty()) {
                    PodiumPillar(
                        item = topThree[0],
                        rank = 1,
                        height = 175.dp,
                        pillarColor = Color(0xFFFFD700),
                        medalEmoji = "🥇",
                        onStudentClick = { onStudentClick(topThree[0]) },
                        onAwardClick = { onAwardClick(topThree[0]) },
                        modifier = Modifier.weight(1.15f)
                    )
                }

                // Third Place (Right/Left)
                if (topThree.size >= 3) {
                    PodiumPillar(
                        item = topThree[2],
                        rank = 3,
                        height = 115.dp,
                        pillarColor = Color(0xFFCD7F32),
                        medalEmoji = "🥉",
                        onStudentClick = { onStudentClick(topThree[2]) },
                        onAwardClick = { onAwardClick(topThree[2]) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumPillar(
    item: HonorRollStudent,
    rank: Int,
    height: androidx.compose.ui.unit.Dp,
    pillarColor: Color,
    medalEmoji: String,
    onStudentClick: () -> Unit,
    onAwardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Medal & Crown
        if (rank == 1) {
            Text(text = "👑", fontSize = 20.sp)
        }
        Text(text = medalEmoji, fontSize = if (rank == 1) 28.sp else 22.sp)

        // Student Avatar / Initial
        Box(
            modifier = Modifier
                .size(if (rank == 1) 52.dp else 44.dp)
                .clip(CircleShape)
                .background(pillarColor.copy(alpha = 0.2f))
                .border(2.dp, pillarColor, CircleShape)
                .clickable { onStudentClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.student.name.take(1),
                fontSize = if (rank == 1) 20.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = pillarColor
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Student Name
        Text(
            text = item.student.name,
            fontSize = if (rank == 1) 13.sp else 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Score
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = pillarColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.5f)),
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Text(
                text = "${item.overallScore}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        // Podium Block
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            color = pillarColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "#$rank",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = TextPrimary
                )

                // Quick Award Button
                FilledTonalButton(
                    onClick = onAwardClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PrimaryTeal,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "منح شهادة",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * بطاقة طالب في قائمة الشرف
 */
@Composable
private fun HonorStudentCard(
    item: HonorRollStudent,
    onStudentClick: () -> Unit,
    onAwardClick: () -> Unit
) {
    val tierColor = Color(item.honorTier.glowColorHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onStudentClick() }
            .testTag("honor_card_${item.student.id}"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(
            1.dp,
            if (item.rank <= 3) tierColor.copy(alpha = 0.6f) else OutlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Rank badge + Details
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Rank Box
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tierColor.copy(alpha = 0.14f))
                        .border(1.dp, tierColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.rank <= 3) {
                        Text(text = item.badgeEmoji, fontSize = 20.sp)
                    } else {
                        Text(
                            text = "#${item.rank}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                    }
                }

                // Student Details
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.student.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        // Section Icon
                        Text(
                            text = if (item.student.isQuranStudent) "🕌" else "🏫",
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = item.badgeTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = tierColor
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المعدل: ${item.overallScore}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        Text(
                            text = "• الحضور: ${item.attendanceRate}%",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                        if (item.certificatesCount > 0) {
                            Text(
                                text = "• 📜 ${item.certificatesCount}",
                                fontSize = 10.sp,
                                color = Color(0xFFD4AF37)
                            )
                        }
                    }
                }
            }

            // Award Button
            IconButton(
                onClick = onAwardClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFD4AF37).copy(alpha = 0.15f))
                    .testTag("btn_award_student_${item.student.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "منح شهادة شرف",
                    tint = Color(0xFFD4AF37),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyHonorState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = Color(0xFF475569),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "لا توجد نتائج مطابقة لمعايير البحث",
            fontSize = 14.sp,
            color = Color(0xFF94A3B8)
        )
    }
}
