package com.example.presentation.search

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.search.GlobalSearchResult
import com.example.domain.search.SearchCategory
import com.example.domain.search.SearchResultType
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    onNavigateBack: () -> Unit,
    onNavigateToStudentDetail: (String) -> Unit,
    onNavigateToStudent360Profile: (String) -> Unit,
    onNavigateToExamDetail: (String) -> Unit,
    onNavigateToAssignmentDetail: (String) -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToCommunication: () -> Unit,
    viewModel: GlobalSearchViewModel = viewModel(factory = AppViewModelProvider)
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val currentSection by EducationalSectionManager.currentSection.collectAsState()

    val focusManager = LocalFocusManager.current

    val isQuran = currentSection == EducationalSection.QURAN
    val availableCategories = remember(isQuran) {
        SearchCategory.values().filter { cat ->
            if (isQuran) {
                cat.sectionApplicability != "SCHOOL_ONLY"
            } else {
                cat.sectionApplicability != "QURAN_ONLY"
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .testTag("global_search_screen"),
            topBar = {
                Surface(
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(SurfaceSubtle, CircleShape)
                                        .testTag("search_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "رجوع",
                                        tint = TextPrimary
                                    )
                                }

                                Column {
                                    Text(
                                        text = "مركز البحث الشامل",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Global Search • ${currentSection.shortName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = PrimaryTeal
                                    )
                                }
                            }

                            // Active section badge
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = PrimaryContainerTeal,
                                border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(currentSection.iconEmoji, fontSize = 12.sp)
                                    Text(
                                        text = currentSection.shortName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryTeal
                                    )
                                }
                            }
                        }

                        // Search Input Box
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_input_field"),
                            placeholder = {
                                Text(
                                    text = "ابحث بالاسم، رقم الطالب، السورة، الاختبار، أو الواجب...",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "بحث",
                                    tint = PrimaryTeal
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.clearQuery() }) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "مسح البحث",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryTeal,
                                unfocusedBorderColor = OutlineBorder,
                                focusedContainerColor = SurfaceWhite,
                                unfocusedContainerColor = SurfaceSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Categories Horizontal Filter Bar
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(
                                availableCategories,
                                key = { it.id },
                                contentType = { "search_category_chip" }
                            ) { cat ->
                                val isSelected = selectedCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isSelected) PrimaryTeal else SurfaceWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) PrimaryTeal else OutlineBorder
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .clickable { viewModel.onCategorySelect(cat) }
                                        .testTag("filter_cat_${cat.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(cat.iconEmoji, fontSize = 13.sp)
                                        Text(
                                            text = cat.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) OnPrimaryWhite else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            containerColor = BackgroundLight
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (searchQuery.isBlank()) {
                    // Empty state: Suggestions and search tips
                    SearchInitialState(
                        currentSection = currentSection,
                        onSampleClick = { viewModel.onSearchQueryChange(it) }
                    )
                } else if (searchResults.isEmpty()) {
                    // No results state
                    SearchNoResultsState(
                        query = searchQuery,
                        currentSection = currentSection,
                        onClearClick = { viewModel.clearQuery() }
                    )
                } else {
                    // Search Results List
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نتائج البحث (${searchResults.size})",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryTeal
                                )
                                Text(
                                    text = "قسم: ${currentSection.shortName}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        items(
                            searchResults,
                            key = { "${it.type}_${it.id}" },
                            contentType = { it.type.name }
                        ) { item ->
                            SearchResultItemCard(
                                result = item,
                                onClick = {
                                    when (item.type) {
                                        SearchResultType.STUDENT -> {
                                            item.studentId?.let { sId -> onNavigateToStudent360Profile(sId) }
                                        }
                                        SearchResultType.ATTENDANCE -> {
                                            onNavigateToAttendance()
                                        }
                                        SearchResultType.QURAN_RECITATION -> {
                                            onNavigateToQuran()
                                        }
                                        SearchResultType.EXAM -> {
                                            val examId = item.metadata["examId"] ?: item.id
                                            onNavigateToExamDetail(examId)
                                        }
                                        SearchResultType.ASSIGNMENT -> {
                                            val assignmentId = item.metadata["assignmentId"] ?: item.id
                                            onNavigateToAssignmentDetail(assignmentId)
                                        }
                                        SearchResultType.REPORT -> {
                                            onNavigateToReports()
                                        }
                                        SearchResultType.NOTIFICATION -> {
                                            onNavigateToNotifications()
                                        }
                                        SearchResultType.MESSAGE -> {
                                            onNavigateToCommunication()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultItemCard(
    result: GlobalSearchResult,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("search_result_item_${result.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Icon Avatar
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(result.badgeColorHex).copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, Color(result.badgeColorHex).copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val iconVector: ImageVector = when (result.type) {
                        SearchResultType.STUDENT -> Icons.Default.Person
                        SearchResultType.ATTENDANCE -> Icons.Default.FactCheck
                        SearchResultType.QURAN_RECITATION -> Icons.Default.MenuBook
                        SearchResultType.EXAM -> Icons.Default.Quiz
                        SearchResultType.ASSIGNMENT -> Icons.Default.Assignment
                        SearchResultType.REPORT -> Icons.Default.Assessment
                        SearchResultType.NOTIFICATION -> Icons.Default.Notifications
                        SearchResultType.MESSAGE -> Icons.Default.Forum
                    }
                    Icon(
                        imageVector = iconVector,
                        contentDescription = result.categoryLabel,
                        tint = Color(result.badgeColorHex),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Details Text
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = result.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = result.subtitle,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color(result.badgeColorHex).copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = result.categoryLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(result.badgeColorHex),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        if (result.dateOrExtra.isNotBlank()) {
                            Text(
                                text = result.dateOrExtra,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Arrow
            Icon(
                imageVector = Icons.Default.ArrowForwardIos,
                contentDescription = "عرض التفاصيل",
                tint = TextSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun SearchInitialState(
    currentSection: EducationalSection,
    onSampleClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(PrimaryContainerTeal, CircleShape)
                .border(1.dp, PrimaryTeal.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = PrimaryTeal,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "محرك البحث الشامل الموحد",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "ابحث مباشرة عبر سجلات ${currentSection.shortName}: الطلاب، الحضور، الحفظ، الواجبات، والاختبارات.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text = "اقتراحات بحث سريعة:",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary
        )

        Spacer(Modifier.height(10.dp))

        val samples = if (currentSection == EducationalSection.QURAN) {
            listOf("أنس حسين", "سورة البقرة", "حاضر", "اختبار", "تسميع")
        } else {
            listOf("حنان عبد السلام", "رياضيات", "حاضر", "اختبار", "واجب")
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            samples.take(4).forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { onSampleClick(sample) }
                ) {
                    Text(
                        text = sample,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryTeal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchNoResultsState(
    query: String,
    currentSection: EducationalSection,
    onClearClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .background(ErrorContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SearchOff,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "لا توجد نتائج لـ \"$query\"",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "لم نجد أي بيانات تطابق بحثك داخل ${currentSection.shortName}. تأكد من صحة الكلمات أو اختر قسماً آخر.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        OutlinedButton(
            onClick = onClearClick,
            border = BorderStroke(1.dp, PrimaryTeal),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "مسح البحث والبدء من جديد",
                color = PrimaryTeal,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
