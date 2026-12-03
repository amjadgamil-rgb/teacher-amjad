package com.example.presentation.assignments

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.SubmissionStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmissionsScreen(
    assignmentId: String,
    onNavigateBack: () -> Unit,
    viewModel: SubmissionsViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current
    LaunchedEffect(assignmentId) {
        viewModel.loadSubmissions(assignmentId)
    }

    val assignment by viewModel.assignment.collectAsState()
    val items by viewModel.submissionItems.collectAsState()
    val stats by viewModel.submissionStats.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var selectedItemForGrading by remember { mutableStateOf<StudentSubmissionItem?>(null) }
    
    val tabs = listOf(
        "الكل (${stats.totalCount})",
        "تم التسليم (${stats.submittedCount})",
        "متأخر (${stats.lateCount})",
        "لم يسلم (${stats.notSubmittedCount})",
        "تم التصحيح (${stats.gradedCount})"
    )

    // Quick evaluation options
    val quickRatings = listOf("ممتاز 🌟", "جيد جداً 👍", "جيد ✨", "مقبول ⚠️", "يحتاج متابعة 📌")

    // Grading Dialog
    if (selectedItemForGrading != null) {
        val item = selectedItemForGrading!!
        val maxScore = assignment?.maxScore ?: 100
        var scoreInput by remember { mutableStateOf(item.score?.toString() ?: "") }
        var selectedRating by remember { mutableStateOf(item.shortRating) }
        var feedbackInput by remember { mutableStateOf(item.feedback) }
        var scoreError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { selectedItemForGrading = null },
            title = {
                Text(
                    text = "تقييم إجابة الطالب: ${item.student.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Submission Time & Status
                    if (item.submittedAt > 0L) {
                        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "وقت التسليم:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = sdf.format(Date(item.submittedAt)),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.displayStatus == SubmissionStatus.LATE) WarningAmber else SuccessGreen
                            )
                        }
                    }

                    // Student Answer Box
                    Text(
                        text = "إجابة الطالب:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = item.answer.ifBlank { "لم يقم الطالب بكتابة نص للإجابة." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.answer.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Student Attachment if present
                    if (item.attachmentUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                                .clickable {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.attachmentUrl))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        // Ignore
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.attachmentName.ifBlank { "مرفق الطالب (اضغط للفتح)" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.attachmentUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                    // Quick Rating Chips
                    Text(
                        text = "التقدير والتقييم السريع:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickRatings.take(3).forEach { rating ->
                            FilterChip(
                                selected = selectedRating == rating,
                                onClick = { 
                                    selectedRating = rating
                                    if (scoreInput.isBlank()) {
                                        when {
                                            rating.contains("ممتاز") -> scoreInput = "$maxScore"
                                            rating.contains("جيد جداً") -> scoreInput = "${(maxScore * 0.85).toInt()}"
                                            rating.contains("جيد") -> scoreInput = "${(maxScore * 0.75).toInt()}"
                                        }
                                    }
                                },
                                label = { Text(rating, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickRatings.drop(3).forEach { rating ->
                            FilterChip(
                                selected = selectedRating == rating,
                                onClick = { 
                                    selectedRating = rating
                                    if (scoreInput.isBlank()) {
                                        when {
                                            rating.contains("مقبول") -> scoreInput = "${(maxScore * 0.6).toInt()}"
                                            rating.contains("يحتاج") -> scoreInput = "${(maxScore * 0.4).toInt()}"
                                        }
                                    }
                                },
                                label = { Text(rating, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    // Score Input
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { 
                            scoreInput = it
                            scoreError = null
                        },
                        label = { Text("الدرجة المستحقة (من $maxScore) *") },
                        placeholder = { Text("مثال: 95") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        isError = scoreError != null,
                        supportingText = scoreError?.let { { Text(it) } }
                    )

                    // Notes / Feedback Input
                    OutlinedTextField(
                        value = feedbackInput,
                        onValueChange = { feedbackInput = it },
                        label = { Text("ملاحظات وتوجيهات للمعلم للطالب") },
                        placeholder = { Text("أحسنت، إجابة ممتازة ومرتبة...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedScore = scoreInput.toIntOrNull()
                        if (parsedScore == null || parsedScore < 0 || parsedScore > maxScore) {
                            scoreError = "يرجى إدخال درجة صحيحة بين 0 و $maxScore"
                            return@Button
                        }
                        viewModel.gradeSubmission(
                            student = item.student,
                            score = parsedScore,
                            feedback = feedbackInput.trim(),
                            shortRating = selectedRating.trim()
                        )
                        selectedItemForGrading = null
                    }
                ) {
                    Text("حفظ التقييم وإرسال إشعار للطالب")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedItemForGrading = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("تسليمات الطلاب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        assignment?.let {
                            Text(
                                text = "${it.title} • ${it.classRoom.ifBlank { it.grade }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Input (Zero space when closed)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                UnifiedExpandableSearchBar(
                    visible = isSearchOpen,
                    query = searchQuery,
                    onQueryChange = { viewModel.searchQuery.value = it },
                    onClose = {
                        isSearchOpen = false
                        viewModel.searchQuery.value = ""
                    },
                    placeholder = "ابحث عن اسم طالب..."
                )
            }

            // Stats Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBadge(
                    modifier = Modifier.weight(1f),
                    label = "تم التسليم",
                    value = "${stats.submittedCount}/${stats.totalCount}",
                    color = SuccessGreen
                )
                StatBadge(
                    modifier = Modifier.weight(1f),
                    label = "متوسط الدرجات",
                    value = if (stats.gradedCount > 0) String.format("%.1f", stats.avgScore) else "—",
                    color = MaterialTheme.colorScheme.primary
                )
                StatBadge(
                    modifier = Modifier.weight(1f),
                    label = "أعلى درجة",
                    value = if (stats.gradedCount > 0) "${stats.highestScore}" else "—",
                    color = Color(0xFFFFB300)
                )
            }

            // Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 16.dp,
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { viewModel.selectedTab.value = index },
                        text = { 
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            ) 
                        }
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.AssignmentLate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا توجد تسليمات في هذا التبويب",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.student.id }) { item ->
                        StudentSubmissionCard(
                            item = item,
                            maxScore = assignment?.maxScore ?: 100,
                            onClick = { selectedItemForGrading = item }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatBadge(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StudentSubmissionCard(
    item: StudentSubmissionItem,
    maxScore: Int,
    onClick: () -> Unit
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Student Avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.student.name.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Student Info and Status
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.student.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                
                val (statusBg, statusFg, statusText) = when (item.displayStatus) {
                    SubmissionStatus.GRADED -> Triple(SuccessGreen.copy(alpha = 0.15f), SuccessGreen, "تم التصحيح")
                    SubmissionStatus.SUBMITTED -> Triple(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), MaterialTheme.colorScheme.primary, "تم التسليم")
                    SubmissionStatus.LATE -> Triple(WarningAmber.copy(alpha = 0.15f), WarningAmber, "تسليم متأخر")
                    SubmissionStatus.IN_PROGRESS -> Triple(WarningAmber.copy(alpha = 0.15f), WarningAmber, "قيد الإجابة")
                    SubmissionStatus.NOT_SUBMITTED, SubmissionStatus.NOT_STARTED -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "لم يسلم بعد")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (item.shortRating.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.shortRating,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (item.submittedAt > 0L) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                        Text(
                            text = sdf.format(Date(item.submittedAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Score or Grade Action
            if (item.displayStatus == SubmissionStatus.GRADED) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${item.score ?: 0} / $maxScore",
                        style = MaterialTheme.typography.titleMedium,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تعديل الدرجة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Button(
                    onClick = onClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (item.displayStatus == SubmissionStatus.SUBMITTED || item.displayStatus == SubmissionStatus.LATE) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (item.displayStatus == SubmissionStatus.SUBMITTED || item.displayStatus == SubmissionStatus.LATE)
                            MaterialTheme.colorScheme.onPrimary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("تقييم", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
