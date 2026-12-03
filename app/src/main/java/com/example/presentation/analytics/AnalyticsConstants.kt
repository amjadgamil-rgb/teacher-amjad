package com.example.presentation.analytics

/**
 * Constants for Teacher Analytics & Performance scoring calculations.
 * Allows easy tuning of weighted metrics for composite ranking.
 */
object AnalyticsConstants {
    // Composite Performance Weights (Must sum to 1.0f)
    const val WEIGHT_ATTENDANCE = 0.25f
    const val WEIGHT_RECITATION = 0.35f
    const val WEIGHT_EXAMS = 0.25f
    const val WEIGHT_ASSIGNMENTS = 0.15f

    // Alert Thresholds for "الطلاب الذين يحتاجون متابعة"
    const val THRESHOLD_ABSENCE_COUNT = 2           // >= 2 absences triggers alert
    const val THRESHOLD_EXAM_PASS_PERCENTAGE = 60.0 // < 60% is low exam score
    const val THRESHOLD_RECITATION_SCORE = 70       // < 70% is low recitation score
    const val THRESHOLD_RECITATION_ERRORS = 5       // > 5 errors avg is high error rate
    const val THRESHOLD_LATE_ASSIGNMENTS = 1        // >= 1 late assignment triggers follow up
}
