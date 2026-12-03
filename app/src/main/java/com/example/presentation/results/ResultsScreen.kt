package com.example.presentation.results

import androidx.compose.runtime.Composable
import com.example.presentation.reports.ReportsScreen

@Composable
fun ResultsScreen(
    onNavigateToStudentReport: (String) -> Unit = {}
) {
    ReportsScreen(
        onNavigateBack = {},
        onNavigateToStudentReport = onNavigateToStudentReport,
        isFromBottomNav = true
    )
}
