package com.example.presentation.honor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.FirestoreCertificateDataSource
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HonorRollUiState(
    val selectedFilter: HonorRollFilter = HonorRollFilter.ALL,
    val selectedSort: HonorRollSortCriteria = HonorRollSortCriteria.OVERALL,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val topThreeStudents: List<HonorRollStudent> = emptyList(),
    val allRankedStudents: List<HonorRollStudent> = emptyList(),
    val totalStudentsCount: Int = 0,
    val totalCertificatesCount: Int = 0,
    val highestAverageScore: Double = 0.0,
    val activeQuranStudentsCount: Int = 0,
    val activeSchoolStudentsCount: Int = 0
)

class HonorRollViewModel(
    private val repository: AppRepository,
    private val certificateDataSource: FirestoreCertificateDataSource
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(HonorRollFilter.ALL)
    private val _selectedSort = MutableStateFlow(HonorRollSortCriteria.OVERALL)
    private val _searchQuery = MutableStateFlow("")

    val studentsFlow = repository.getStudents()
    val attendanceFlow = repository.getAllAttendanceRecords()
    val recitationsFlow = repository.getQuranRecitations()
    val examSubmissionsFlow = repository.getAllExamSubmissions()
    val certificatesFlow = certificateDataSource.getAllCertificates()

    val uiState: StateFlow<HonorRollUiState> = combine(
        studentsFlow,
        attendanceFlow,
        recitationsFlow,
        examSubmissionsFlow,
        certificatesFlow,
        _selectedFilter,
        _selectedSort,
        _searchQuery
    ) { params ->
        @Suppress("UNCHECKED_CAST")
        val students = params[0] as List<Student>
        @Suppress("UNCHECKED_CAST")
        val attendance = params[1] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val recitations = params[2] as List<QuranRecitationRecord>
        @Suppress("UNCHECKED_CAST")
        val examSubs = params[3] as List<ExamSubmission>
        @Suppress("UNCHECKED_CAST")
        val certificates = params[4] as List<StudentCertificate>
        val filter = params[5] as HonorRollFilter
        val sort = params[6] as HonorRollSortCriteria
        val search = params[7] as String

        // Deduplicate students strictly
        val uniqueStudents = students
            .distinctBy { it.name.trim() }
            .filter { it.status == StudentStatus.ACTIVE }

        val certsByStudent = certificates.groupBy { it.studentId }
        val attendanceByStudent = attendance.groupBy { it.studentId }
        val recitationsByStudent = recitations.groupBy { it.studentId }
        val examSubsByStudent = examSubs.groupBy { it.studentId }

        // Compute metrics for each student
        val calculatedList = uniqueStudents.map { student ->
            val stdCerts = certsByStudent[student.id] ?: emptyList()
            val stdAttendance = attendanceByStudent[student.id] ?: emptyList()
            val stdRecitations = recitationsByStudent[student.id] ?: emptyList()
            val stdExams = examSubsByStudent[student.id] ?: emptyList()

            val totalAtt = stdAttendance.size
            val presentAtt = stdAttendance.count { it.status == AttendanceStatus.PRESENT }
            val attRate = if (totalAtt > 0) (presentAtt.toDouble() / totalAtt.toDouble()) * 100.0 else 100.0

            // Base score from student record or fallback
            val baseScore = if (student.averageScore > 0.0) student.averageScore else {
                if (student.isQuranStudent) 94.0 else 93.0
            }

            val examAvg = if (stdExams.isNotEmpty()) {
                stdExams.map { it.score }.average()
            } else null

            // Composite score: weighted 60% base/exam score + 40% attendance rate
            val finalScore = if (examAvg != null && examAvg > 0.0) {
                (examAvg * 0.6) + (attRate * 0.4)
            } else {
                (baseScore * 0.7) + (attRate * 0.3)
            }

            HonorRollStudent(
                student = student,
                overallScore = String.format(java.util.Locale.US, "%.1f", finalScore).toDoubleOrNull() ?: finalScore,
                attendanceRate = String.format(java.util.Locale.US, "%.1f", attRate).toDoubleOrNull() ?: attRate,
                recitationCount = stdRecitations.size,
                completedExamsCount = stdExams.size,
                certificatesCount = stdCerts.size
            )
        }

        // Filter by section
        val sectionFiltered = when (filter) {
            HonorRollFilter.ALL -> calculatedList
            HonorRollFilter.QURAN -> calculatedList.filter { it.student.isQuranStudent }
            HonorRollFilter.SCHOOL -> calculatedList.filter { it.student.isSchoolStudent }
        }

        // Filter by search query
        val searchFiltered = if (search.isBlank()) {
            sectionFiltered
        } else {
            sectionFiltered.filter {
                it.student.name.contains(search, ignoreCase = true) ||
                it.student.studentNumber.contains(search, ignoreCase = true)
            }
        }

        // Sort by criteria
        val sortedList = when (sort) {
            HonorRollSortCriteria.OVERALL -> searchFiltered.sortedByDescending { it.overallScore }
            HonorRollSortCriteria.ATTENDANCE -> searchFiltered.sortedByDescending { it.attendanceRate }
            HonorRollSortCriteria.QURAN_RECITATION -> searchFiltered.sortedByDescending { it.recitationCount }
            HonorRollSortCriteria.EXAMS -> searchFiltered.sortedByDescending { it.overallScore }
        }

        // Assign ranks and badges
        val rankedList = sortedList.mapIndexed { index, item ->
            val rank = index + 1
            val (tier, badgeEmoji, badgeTitle) = when (rank) {
                1 -> Triple(
                    HonorTier.FIRST,
                    "🥇",
                    if (item.student.isQuranStudent) "فارس الحفظ والتلاوة الأول" else "نجم التفوق الدراسي الذهبي"
                )
                2 -> Triple(
                    HonorTier.SECOND,
                    "🥈",
                    if (item.student.isQuranStudent) "وصيف الحفظ الفضي" else "وسام الإبداع الأكاديمي الفضي"
                )
                3 -> Triple(
                    HonorTier.THIRD,
                    "🥉",
                    if (item.student.isQuranStudent) "درع الإتقان البرونزي" else "وسام التميز والمثابرة"
                )
                else -> Triple(
                    HonorTier.HONORABLE,
                    "⭐",
                    if (item.attendanceRate >= 95.0) "نجم المواظبة والانضباط" else "عضو لوحة الشرف"
                )
            }
            item.copy(
                rank = rank,
                honorTier = tier,
                badgeEmoji = badgeEmoji,
                badgeTitle = badgeTitle
            )
        }

        val topThree = rankedList.take(3)
        val highestScore = rankedList.maxOfOrNull { it.overallScore } ?: 0.0
        val quranCount = uniqueStudents.count { it.isQuranStudent }
        val schoolCount = uniqueStudents.count { it.isSchoolStudent }

        HonorRollUiState(
            selectedFilter = filter,
            selectedSort = sort,
            searchQuery = search,
            isLoading = false,
            topThreeStudents = topThree,
            allRankedStudents = rankedList,
            totalStudentsCount = uniqueStudents.size,
            totalCertificatesCount = certificates.size,
            highestAverageScore = highestScore,
            activeQuranStudentsCount = quranCount,
            activeSchoolStudentsCount = schoolCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HonorRollUiState(isLoading = true)
    )

    fun setFilter(filter: HonorRollFilter) {
        _selectedFilter.value = filter
    }

    fun setSort(sort: HonorRollSortCriteria) {
        _selectedSort.value = sort
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }
}
