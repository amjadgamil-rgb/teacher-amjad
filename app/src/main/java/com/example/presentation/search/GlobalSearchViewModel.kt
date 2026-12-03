package com.example.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.August2026DataManager
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.domain.search.GlobalSearchResult
import com.example.domain.search.SearchCategory
import com.example.domain.search.SearchResultType
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class GlobalSearchViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(SearchCategory.ALL)
    val selectedCategory: StateFlow<SearchCategory> = _selectedCategory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Base data flows with section isolation
    private val currentSection = EducationalSectionManager.currentSection

    // All available entities cached in memory flows
    private val studentsFlow = repository.getStudents()
    private val assignmentsFlow = repository.getAssignments()
    private val examsFlow = repository.getExams()
    private val attendanceFlow = repository.getAllAttendanceRecords()
    private val quranRecitationsFlow = repository.getQuranRecitations()
    private val savedReportsFlow = repository.getSavedReports()
    private val notificationsFlow = repository.getNotifications()
    
    // We also combine August 2026 pre-filled data strictly in read-only manner
    private val augustEntries = August2026DataManager.augustEntries

    // Combined Search Results
    val searchResults: StateFlow<List<GlobalSearchResult>> = combine(
        _searchQuery.debounce(300L),
        _selectedCategory,
        currentSection,
        studentsFlow,
        assignmentsFlow,
        examsFlow,
        attendanceFlow,
        quranRecitationsFlow,
        savedReportsFlow,
        notificationsFlow
    ) { params ->
        val query = (params[0] as String).trim()
        val category = params[1] as SearchCategory
        val section = params[2] as EducationalSection
        val rawStudents = params[3] as List<Student>
        val rawAssignments = params[4] as List<Assignment>
        val rawExams = params[5] as List<Exam>
        val rawAttendance = params[6] as List<AttendanceRecord>
        val rawRecitations = params[7] as List<QuranRecitationRecord>
        val rawReports = params[8] as List<SavedReport>
        val rawNotifications = params[9] as List<Notification>

        if (query.isBlank()) {
            return@combine emptyList<GlobalSearchResult>()
        }

        val isQuran = section == EducationalSection.QURAN
        val results = mutableListOf<GlobalSearchResult>()

        // 1. STUDENTS SEARCH
        if (category == SearchCategory.ALL || category == SearchCategory.STUDENTS) {
            val filteredStudents = rawStudents.filter { st ->
                val matchesSection = if (isQuran) st.isQuranStudent else st.isSchoolStudent
                matchesSection && (
                    st.name.contains(query, ignoreCase = true) ||
                    st.studentNumber.contains(query, ignoreCase = true) ||
                    st.classRoom.contains(query, ignoreCase = true) ||
                    st.phone.contains(query, ignoreCase = true)
                )
            }
            results.addAll(filteredStudents.map { st ->
                GlobalSearchResult(
                    id = st.id,
                    type = SearchResultType.STUDENT,
                    title = st.name,
                    subtitle = "${if (st.isQuranStudent) "حلقة تحفيظ" else "مدرسة"} • ${st.classRoom.ifBlank { st.grade }}",
                    categoryLabel = "طالب",
                    dateOrExtra = if (st.averageScore > 0) "المعدل: ${st.averageScore.toInt()}%" else "نشط",
                    badgeText = if (st.isQuranStudent) "قرآن" else "مدرسة",
                    badgeColorHex = if (st.isQuranStudent) 0xFF00E5FF else 0xFF10B981,
                    studentId = st.id,
                    sectionId = if (st.isQuranStudent) "quran" else "school"
                )
            })
        }

        // 2. QURAN RECITATIONS SEARCH (Quran Section Only)
        if (isQuran && (category == SearchCategory.ALL || category == SearchCategory.QURAN)) {
            // Check Live Recitations
            val matchedRecitations = rawRecitations.filter { rec ->
                rec.studentName.contains(query, ignoreCase = true) ||
                rec.effectiveSurahName.contains(query, ignoreCase = true) ||
                rec.notes.contains(query, ignoreCase = true) ||
                rec.type.displayName.contains(query, ignoreCase = true)
            }
            results.addAll(matchedRecitations.take(20).map { rec ->
                GlobalSearchResult(
                    id = rec.id,
                    type = SearchResultType.QURAN_RECITATION,
                    title = "${rec.studentName} - سورة ${rec.effectiveSurahName}",
                    subtitle = "الآيات ${rec.fromAyah} إلى ${rec.toAyah} • ${rec.type.displayName}",
                    categoryLabel = "سجل قرآن",
                    dateOrExtra = rec.date.ifBlank { "سجل تسميع" },
                    badgeText = "${rec.score}%",
                    badgeColorHex = 0xFFD4AF37,
                    studentId = rec.studentId,
                    sectionId = "quran",
                    metadata = mapOf("surah" to rec.effectiveSurahName, "score" to rec.score.toString())
                )
            })

            // Also search in August 2026 Quran history (read-only)
            val matchedAugustQuran = augustEntries.filter { entry ->
                (entry.hasMemorization && (
                    entry.studentName.contains(query, ignoreCase = true) ||
                    entry.memorizationSurahName.contains(query, ignoreCase = true) ||
                    entry.memorizationText.contains(query, ignoreCase = true)
                )) ||
                (entry.hasRevision && (
                    entry.studentName.contains(query, ignoreCase = true) ||
                    entry.revisionSurahName.contains(query, ignoreCase = true) ||
                    entry.revisionText.contains(query, ignoreCase = true)
                ))
            }
            results.addAll(matchedAugustQuran.take(15).map { entry ->
                val surah = if (entry.hasMemorization) entry.memorizationSurahName.ifBlank { "القرآن الكريم" } else entry.revisionSurahName.ifBlank { "القرآن الكريم" }
                val detail = if (entry.hasMemorization) entry.memorizationText else entry.revisionText
                GlobalSearchResult(
                    id = "august_quran_${entry.studentId}_${entry.date}",
                    type = SearchResultType.QURAN_RECITATION,
                    title = "${entry.studentName} - سورة $surah",
                    subtitle = "$detail • ${entry.dayNameArabic}",
                    categoryLabel = "أرشيف أغسطس",
                    dateOrExtra = entry.date,
                    badgeText = "أغسطس 2026",
                    badgeColorHex = 0xFF38BDF8,
                    studentId = entry.studentId,
                    sectionId = "quran",
                    metadata = mapOf("date" to entry.date, "isAugust" to "true")
                )
            })
        }

        // 3. ATTENDANCE RECORDS SEARCH
        if (category == SearchCategory.ALL || category == SearchCategory.ATTENDANCE) {
            // Live attendance
            val matchedAttendance = rawAttendance.filter { att ->
                val matchesSection = if (isQuran) att.isQuranAttendance else !att.isQuranAttendance
                matchesSection && (
                    att.studentName.contains(query, ignoreCase = true) ||
                    att.date.contains(query, ignoreCase = true) ||
                    att.note.contains(query, ignoreCase = true)
                )
            }
            results.addAll(matchedAttendance.take(15).map { att ->
                val statusText = when (att.status) {
                    AttendanceStatus.PRESENT -> "حاضر"
                    AttendanceStatus.ABSENT -> "غائب"
                    AttendanceStatus.LATE -> "متأخر"
                    AttendanceStatus.EXCUSED -> "معذور"
                }
                val badgeColor = when (att.status) {
                    AttendanceStatus.PRESENT -> 0xFF10B981
                    AttendanceStatus.ABSENT -> 0xFFEF4444
                    AttendanceStatus.LATE -> 0xFFF59E0B
                    AttendanceStatus.EXCUSED -> 0xFF3B82F6
                }
                GlobalSearchResult(
                    id = att.id.ifBlank { att.attendanceId },
                    type = SearchResultType.ATTENDANCE,
                    title = "${att.studentName} - $statusText",
                    subtitle = "تاريخ: ${att.date} ${if (att.note.isNotBlank()) "• ${att.note}" else ""}",
                    categoryLabel = "سجل حضور",
                    dateOrExtra = att.date,
                    badgeText = statusText,
                    badgeColorHex = badgeColor,
                    studentId = att.studentId,
                    sectionId = if (isQuran) "quran" else "school"
                )
            })

            // August 2026 Attendance entries (all August entries belong to Quran circle)
            if (isQuran) {
                val matchedAugustAtt = augustEntries.filter { entry ->
                    entry.studentName.contains(query, ignoreCase = true) ||
                    entry.date.contains(query, ignoreCase = true) ||
                    entry.dayNameArabic.contains(query, ignoreCase = true)
                }
                results.addAll(matchedAugustAtt.take(15).map { entry ->
                    val statusText = when (entry.attendanceStatus) {
                        AttendanceStatus.PRESENT -> "حاضر"
                        AttendanceStatus.ABSENT -> "غائب"
                        AttendanceStatus.LATE -> "متأخر"
                        AttendanceStatus.EXCUSED -> "معذور"
                    }
                    GlobalSearchResult(
                        id = "august_att_${entry.studentId}_${entry.date}",
                        type = SearchResultType.ATTENDANCE,
                        title = "${entry.studentName} - $statusText (أغسطس 2026)",
                        subtitle = "تاريخ: ${entry.date} • ${entry.dayNameArabic} • سجل معتمد",
                        categoryLabel = "أرشيف الحضور",
                        dateOrExtra = entry.date,
                        badgeText = statusText,
                        badgeColorHex = 0xFF818CF8,
                        studentId = entry.studentId,
                        sectionId = "quran"
                    )
                })
            }
        }

        // 4. EXAMS SEARCH
        if (category == SearchCategory.ALL || category == SearchCategory.EXAMS) {
            val matchedExams = rawExams.filter { ex ->
                val matchesSection = if (isQuran) ex.isQuranExam else ex.isSchoolExam
                matchesSection && (
                    ex.title.contains(query, ignoreCase = true) ||
                    ex.subject.contains(query, ignoreCase = true) ||
                    ex.description.contains(query, ignoreCase = true) ||
                    ex.classRoom.contains(query, ignoreCase = true)
                )
            }
            results.addAll(matchedExams.map { ex ->
                GlobalSearchResult(
                    id = ex.id,
                    type = SearchResultType.EXAM,
                    title = ex.title,
                    subtitle = "${ex.subject.ifBlank { if (isQuran) "اختبار تحفيظ" else "مادة دراسية" }} • ${ex.classRoom}",
                    categoryLabel = "اختبار",
                    dateOrExtra = ex.date.ifBlank { ex.startDate },
                    badgeText = "${ex.effectiveMaxScore} درجة",
                    badgeColorHex = 0xFFEC4899,
                    sectionId = if (isQuran) "quran" else "school",
                    metadata = mapOf("examId" to ex.id)
                )
            })
        }

        // 5. ASSIGNMENTS SEARCH
        if (category == SearchCategory.ALL || category == SearchCategory.ASSIGNMENTS) {
            val matchedAssignments = rawAssignments.filter { asg ->
                val matchesSection = if (isQuran) asg.isQuranAssignment else asg.isSchoolAssignment
                matchesSection && (
                    asg.title.contains(query, ignoreCase = true) ||
                    asg.subject.contains(query, ignoreCase = true) ||
                    asg.description.contains(query, ignoreCase = true) ||
                    asg.assignmentType.contains(query, ignoreCase = true)
                )
            }
            results.addAll(matchedAssignments.map { asg ->
                GlobalSearchResult(
                    id = asg.id,
                    type = SearchResultType.ASSIGNMENT,
                    title = asg.title,
                    subtitle = "${asg.subject.ifBlank { asg.assignmentType }} • ${asg.classRoom}",
                    categoryLabel = "واجب",
                    dateOrExtra = asg.dueDate.ifBlank { "واجب" },
                    badgeText = "${asg.effectiveMaxScore} د",
                    badgeColorHex = 0xFFF59E0B,
                    sectionId = if (isQuran) "quran" else "school",
                    metadata = mapOf("assignmentId" to asg.id)
                )
            })
        }

        // 6. REPORTS SEARCH
        if (category == SearchCategory.ALL || category == SearchCategory.REPORTS) {
            val matchedReports = rawReports.filter { rep ->
                rep.title.contains(query, ignoreCase = true) ||
                rep.targetName.contains(query, ignoreCase = true) ||
                rep.period.contains(query, ignoreCase = true) ||
                rep.summaryText.contains(query, ignoreCase = true)
            }
            results.addAll(matchedReports.map { rep ->
                GlobalSearchResult(
                    id = rep.id,
                    type = SearchResultType.REPORT,
                    title = rep.title.ifBlank { "تقرير: ${rep.targetName}" },
                    subtitle = "${rep.type.title} • ${rep.targetName} (${rep.period})",
                    categoryLabel = "تقرير",
                    dateOrExtra = rep.period,
                    badgeText = "PDF",
                    badgeColorHex = 0xFF38BDF8,
                    studentId = rep.targetId,
                    sectionId = if (isQuran) "quran" else "school"
                )
            })
        }

        // 7. NOTIFICATIONS / ANNOUNCEMENTS SEARCH
        if (category == SearchCategory.ALL || category == SearchCategory.NOTIFICATIONS) {
            val matchedNotifs = rawNotifications.filter { notif ->
                val matchesSection = notif.sectionId.isBlank() || notif.sectionId == "all" ||
                    if (isQuran) notif.sectionId == "quran" else notif.sectionId == "school"
                matchesSection && (
                    notif.title.contains(query, ignoreCase = true) ||
                    notif.displayBody.contains(query, ignoreCase = true) ||
                    notif.studentName.contains(query, ignoreCase = true)
                )
            }
            results.addAll(matchedNotifs.take(15).map { notif ->
                GlobalSearchResult(
                    id = notif.id.ifBlank { notif.notificationId },
                    type = SearchResultType.NOTIFICATION,
                    title = notif.title,
                    subtitle = notif.displayBody,
                    categoryLabel = "إشعار",
                    dateOrExtra = notif.date,
                    badgeText = notif.priority,
                    badgeColorHex = 0xFFA855F7,
                    studentId = notif.studentId,
                    sectionId = notif.sectionId
                )
            })
        }

        results
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        emptyList()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelect(category: SearchCategory) {
        _selectedCategory.value = category
    }

    fun clearQuery() {
        _searchQuery.value = ""
    }
}
