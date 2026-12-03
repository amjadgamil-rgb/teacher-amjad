package com.example.presentation.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ClassRoom
import com.example.domain.model.Exam
import com.example.domain.model.ExamContext
import com.example.domain.model.ExamStatus
import com.example.domain.model.ExamSubmission
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ExamCardStats(
    val submissionCount: Int = 0,
    val totalStudents: Int = 0,
    val pendingGradingCount: Int = 0
)

class ExamsViewModel(private val repository: AppRepository) : ViewModel() {
    private val teacherId: String
        get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private val _selectedExamContext = MutableStateFlow(
        if (EducationalSectionManager.currentSection.value == EducationalSection.QURAN) {
            ExamContext.QURAN_CIRCLE
        } else {
            ExamContext.SCHOOL
        }
    )
    val selectedExamContext: StateFlow<ExamContext> = _selectedExamContext.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    val selectedClassFilter = MutableStateFlow("")

    val searchQuery = MutableStateFlow("")

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val rawExams = repository.getExams()

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun matchesTeacher(itemTeacherId: String): Boolean {
        val currentTid = try { teacherId } catch (e: Exception) { "" }
        return currentTid.isBlank() || itemTeacherId.isBlank() || itemTeacherId == "amjad_teacher_default" || itemTeacherId == currentTid
    }

    val allTeacherExams: StateFlow<List<Exam>> = rawExams.map { list ->
        list.filter { matchesTeacher(it.teacherId) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<Student>> = repository.getStudents()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubmissions: StateFlow<List<ExamSubmission>> = repository.getAllExamSubmissions()
        .map { list ->
            list.filter { matchesTeacher(it.teacherId) }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examStatsMap: StateFlow<Map<String, ExamCardStats>> = combine(
        allTeacherExams,
        allSubmissions,
        classes,
        allStudents
    ) { teacherExams, submissions, classList, students ->
        val submissionsByExam = submissions.groupBy { it.examId }
        val studentsByClassId = students.groupBy { it.classId }
        val studentsByClassName = students.groupBy { it.classRoom }

        teacherExams.associate { exam ->
            val examSubs = submissionsByExam[exam.id] ?: emptyList()
            val pendingCount = examSubs.count { it.isPendingGrading }

            val targetClass = classList.find { it.id == exam.classId || it.name == exam.classRoom }
            val classStudentsCount = if (targetClass != null && targetClass.studentCount > 0) {
                targetClass.studentCount
            } else {
                val matchedStudents = studentsByClassId[exam.classId]
                    ?: studentsByClassName[exam.classRoom]
                    ?: emptyList()
                if (matchedStudents.isNotEmpty()) matchedStudents.size else exam.studentsCount
            }

            exam.id to ExamCardStats(
                submissionCount = examSubs.size,
                totalStudents = classStudentsCount,
                pendingGradingCount = pendingCount
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalCount = MutableStateFlow(0)
    val activeNowCount = MutableStateFlow(0)
    val pendingGradingTotalCount = MutableStateFlow(0)

    val quranExamsCount: StateFlow<Int> = rawExams.map { list ->
        list.count { it.isQuranExam && matchesTeacher(it.teacherId) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val schoolExamsCount: StateFlow<Int> = rawExams.map { list ->
        list.count { it.isSchoolExam && matchesTeacher(it.teacherId) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allExamsCount: StateFlow<Int> = rawExams.map { list ->
        list.count { matchesTeacher(it.teacherId) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val exams: StateFlow<List<Exam>> = combine(
        rawExams,
        _selectedTab,
        selectedClassFilter,
        searchQuery,
        allSubmissions
    ) { allExams, tab, classFilter, query, submissions ->
        val filteredByTeacher = allExams.filter { matchesTeacher(it.teacherId) }
        
        totalCount.value = filteredByTeacher.size
        activeNowCount.value = filteredByTeacher.count { it.status == ExamStatus.PUBLISHED || it.status == ExamStatus.IN_PROGRESS }
        
        val pendingSubmissionsCount = submissions.count { it.isPendingGrading }
        pendingGradingTotalCount.value = pendingSubmissionsCount

        // 1. Filter by Status Tab
        // Tabs: 0: "الكل", 1: "تحريري", 2: "شفوي / قرآن", 3: "منشور", 4: "مسودة", 5: "مغلق"
        val filteredByTab = when (tab) {
            1 -> filteredByTeacher.filter { it.isSchoolExam }
            2 -> filteredByTeacher.filter { it.isQuranExam || it.isOralExam }
            3 -> filteredByTeacher.filter { it.status == ExamStatus.PUBLISHED || it.status == ExamStatus.IN_PROGRESS }
            4 -> filteredByTeacher.filter { it.status == ExamStatus.DRAFT }
            5 -> filteredByTeacher.filter { it.status == ExamStatus.COMPLETED || it.status == ExamStatus.CLOSED }
            else -> filteredByTeacher
        }

        // 2. Filter by Class
        val filteredByClass = if (classFilter.isBlank()) {
            filteredByTab
        } else {
            filteredByTab.filter { it.classId == classFilter || it.classRoom == classFilter }
        }

        // 3. Search query
        if (query.isBlank()) {
            filteredByClass
        } else {
            filteredByClass.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.subject.contains(query, ignoreCase = true) ||
                it.grade.contains(query, ignoreCase = true) ||
                it.classRoom.contains(query, ignoreCase = true) ||
                it.accessCode.contains(query, ignoreCase = true)
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    init {
        // Sync with global section manager updates
        viewModelScope.launch {
            EducationalSectionManager.currentSection.collect { sec ->
                if (sec == EducationalSection.QURAN && _selectedExamContext.value != ExamContext.QURAN_CIRCLE) {
                    _selectedExamContext.value = ExamContext.QURAN_CIRCLE
                } else if (sec == EducationalSection.SCHOOL && _selectedExamContext.value != ExamContext.SCHOOL) {
                    _selectedExamContext.value = ExamContext.SCHOOL
                }
            }
        }
    }

    fun setExamContext(context: ExamContext) {
        _selectedExamContext.value = context
        when (context) {
            ExamContext.QURAN_CIRCLE -> EducationalSectionManager.selectSection(EducationalSection.QURAN)
            ExamContext.SCHOOL -> EducationalSectionManager.selectSection(EducationalSection.SCHOOL)
            ExamContext.ALL -> {}
        }
    }

    fun updateSelectedTab(index: Int) {
        _selectedTab.value = index
    }

    fun selectClassFilter(classId: String) {
        selectedClassFilter.value = classId
    }

    fun duplicateExam(examId: String, onComplete: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val newId = repository.duplicateExam(examId)
                _actionMessage.value = "تم تكرار الاختبار بنجاح"
                if (newId.isNotBlank()) {
                    onComplete?.invoke(newId)
                }
            } catch (e: Exception) {
                _actionMessage.value = "فشل في تكرار الاختبار: ${e.message}"
            }
        }
    }

    fun deleteExam(examId: String) {
        viewModelScope.launch {
            try {
                repository.deleteExam(examId)
                _actionMessage.value = "تم حذف الاختبار بنجاح"
            } catch (e: Exception) {
                _actionMessage.value = "فشل في حذف الاختبار: ${e.message}"
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}

