package com.example.presentation.performance

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.presentation.AppViewModelProvider

/**
 * Delegating entry-point for Student Performance Details to the unified Student 360 Profile Screen
 */
@Composable
fun StudentPerformanceDetailScreen(
    studentId: String,
    viewModel: StudentPerformanceTrackerViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToChat: ((conversationId: String, studentId: String) -> Unit)? = null,
    onNavigateToReport: ((studentId: String) -> Unit)? = null,
    onNavigateToExamReport: ((examId: String, submissionId: String) -> Unit)? = null,
    onNavigateToExamDetail: ((examId: String) -> Unit)? = null
) {
    Student360ProfileScreen(
        studentId = studentId,
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        onNavigateToChat = onNavigateToChat,
        onNavigateToReport = onNavigateToReport,
        onNavigateToExamReport = onNavigateToExamReport,
        onNavigateToExamDetail = onNavigateToExamDetail
    )
}
