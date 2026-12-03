package com.example.domain.section

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EducationalSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconEmoji: String,
    val shortName: String
) {
    QURAN(
        id = "quran",
        title = "حلقة ربيعة بن كعب الأسلمي",
        subtitle = "حفظ القرآن الكريم، المراجعة، التسميع، أحكام التجويد، واختبارات الحلقة",
        iconEmoji = "🕌",
        shortName = "حلقة ربيعة"
    ),
    SCHOOL(
        id = "school",
        title = "المدرسة الحكومية",
        subtitle = "قسم المدرسة الحكومية - الطلاب، الفصول، الحضور، الواجبات، والاختبارات الأكاديمية",
        iconEmoji = "🏫",
        shortName = "المدرسة الحكومية"
    );

    val sectionKey: String get() = id
}

object EducationalSectionManager {
    const val SECTION_QURAN = "quran"
    const val SECTION_SCHOOL = "school"
    const val QURAN_CIRCLE_NAME = "حلقة ربيعة بن كعب الأسلمي"
    const val SCHOOL_SECTION_NAME = "المدرسة الحكومية"

    private val _currentSection = MutableStateFlow(EducationalSection.SCHOOL)
    val currentSection: StateFlow<EducationalSection> = _currentSection.asStateFlow()

    private val _hasSelectedSection = MutableStateFlow(false)
    val hasSelectedSection: StateFlow<Boolean> = _hasSelectedSection.asStateFlow()

    fun selectSection(section: EducationalSection) {
        _currentSection.value = section
        _hasSelectedSection.value = true
    }

    fun selectSectionById(sectionId: String) {
        if (sectionId.equals(SECTION_QURAN, ignoreCase = true) || sectionId.contains("حلقة") || sectionId.contains("ربيعة")) {
            selectSection(EducationalSection.QURAN)
        } else {
            selectSection(EducationalSection.SCHOOL)
        }
    }

    val isQuranSection: Boolean get() = _currentSection.value == EducationalSection.QURAN
    val isSchoolSection: Boolean get() = _currentSection.value == EducationalSection.SCHOOL

    fun resetSelection() {
        _hasSelectedSection.value = false
    }
}
