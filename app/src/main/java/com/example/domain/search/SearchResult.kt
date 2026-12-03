package com.example.domain.search

enum class SearchCategory(
    val id: String,
    val title: String,
    val iconEmoji: String,
    val sectionApplicability: String = "ALL" // "ALL", "QURAN_ONLY", "SCHOOL_ONLY"
) {
    ALL("all", "الكل", "🌐"),
    STUDENTS("students", "الطلاب", "👥"),
    ATTENDANCE("attendance", "الحضور والغياب", "📅"),
    QURAN("quran", "القرآن والتسميع", "📖", "QURAN_ONLY"),
    EXAMS("exams", "الاختبارات", "📝"),
    ASSIGNMENTS("assignments", "الواجبات", "📚"),
    REPORTS("reports", "التقارير", "📊"),
    MESSAGES("messages", "الرسائل", "💬"),
    NOTIFICATIONS("notifications", "التنبيهات", "🔔");

    companion object {
        fun fromId(id: String): SearchCategory {
            return values().firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ALL
        }
    }
}

enum class SearchResultType {
    STUDENT,
    ATTENDANCE,
    QURAN_RECITATION,
    EXAM,
    ASSIGNMENT,
    REPORT,
    MESSAGE,
    NOTIFICATION
}

data class GlobalSearchResult(
    val id: String,
    val type: SearchResultType,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val dateOrExtra: String = "",
    val badgeText: String = "",
    val badgeColorHex: Long = 0xFF00E5FF,
    val studentId: String? = null,
    val sectionId: String = "all", // "quran", "school", "all"
    val metadata: Map<String, String> = emptyMap()
)
