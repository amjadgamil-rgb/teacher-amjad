package com.example.presentation.student.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Assignment
import com.example.domain.model.Submission
import com.example.domain.model.SubmissionStatus
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class StudentAssignmentItem(
    val assignment: Assignment,
    val submission: Submission?,
    val studentStatus: SubmissionStatus,
    val score: Int?,
    val feedback: String
)

class StudentAssignmentsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    val currentStudent = MutableStateFlow<com.example.domain.model.Student?>(null)
    val studentId = MutableStateFlow("")
    val studentClassId = MutableStateFlow("")
    val studentName = MutableStateFlow("")

    val selectedTab = MutableStateFlow(0) // 0: الكل, 1: المطلوبة, 2: تم التسليم, 3: متأخر
    val searchQuery = MutableStateFlow("")

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        val uid = auth.currentUser?.uid ?: ""
        studentId.value = uid
        val rawName = auth.currentUser?.displayName?.removePrefix("STUDENT:")?.removePrefix("TEACHER:")?.ifBlank { "الطالب" } ?: "الطالب"
        studentName.value = rawName

        viewModelScope.launch {
            combine(
                repository.getStudents(),
                com.example.domain.auth.UserRoleManager.activeStudentId
            ) { allStudents, activeId ->
                com.example.domain.auth.UserRoleManager.resolveActiveStudent(allStudents, activeId)
            }.collect { student ->
                student?.let {
                    currentStudent.value = it
                    studentId.value = it.id
                    studentClassId.value = it.classId
                    studentName.value = it.name.ifBlank { rawName }
                }
            }
        }
    }

    private val studentSubmissions: Flow<List<Submission>> = studentId.flatMapLatest { sId ->
        if (sId.isNotBlank()) repository.getStudentSubmissions(sId) else flowOf(emptyList())
    }

    val assignmentItems: StateFlow<List<StudentAssignmentItem>> = combine(
        repository.getAssignments(),
        studentSubmissions,
        currentStudent,
        selectedTab,
        searchQuery
    ) { assignments, submissions, st, tab, query ->
        _isLoading.value = false
        if (st == null) return@combine emptyList()

        val subMap = submissions.associateBy { it.assignmentId }
        val isQuran = st.isQuranStudent

        // Strict Section Separation and student assignment check
        val studentAssignments = assignments.filter { assign ->
            // Must not be draft (only PUBLISHED or CLOSED)
            (assign.isPublished || assign.isClosed) &&
            // Strict Section Separation
            (if (isQuran) assign.isQuranAssignment else assign.isSchoolAssignment) &&
            // Target student check
            (assign.studentIds.isEmpty() || assign.studentIds.contains(st.id))
        }

        val items = studentAssignments.map { assign ->
            val sub = subMap[assign.id]
            val status = when {
                sub == null -> {
                    if (assign.isExpired) SubmissionStatus.LATE else SubmissionStatus.NOT_SUBMITTED
                }
                sub.status == SubmissionStatus.GRADED -> SubmissionStatus.GRADED
                sub.status == SubmissionStatus.SUBMITTED -> SubmissionStatus.SUBMITTED
                sub.status == SubmissionStatus.LATE -> SubmissionStatus.LATE
                sub.status == SubmissionStatus.IN_PROGRESS -> {
                    if (assign.isExpired) SubmissionStatus.LATE else SubmissionStatus.IN_PROGRESS
                }
                else -> SubmissionStatus.NOT_SUBMITTED
            }
            StudentAssignmentItem(
                assignment = assign,
                submission = sub,
                studentStatus = status,
                score = sub?.score,
                feedback = sub?.feedback ?: sub?.notes ?: ""
            )
        }

        val filteredByTab = when (tab) {
            1 -> items.filter { it.studentStatus == SubmissionStatus.NOT_SUBMITTED || it.studentStatus == SubmissionStatus.IN_PROGRESS }
            2 -> items.filter { it.studentStatus == SubmissionStatus.SUBMITTED || it.studentStatus == SubmissionStatus.GRADED }
            3 -> items.filter { it.studentStatus == SubmissionStatus.LATE || (it.studentStatus == SubmissionStatus.NOT_SUBMITTED && it.assignment.isExpired) }
            else -> items
        }

        if (query.isBlank()) {
            filteredByTab
        } else {
            filteredByTab.filter {
                it.assignment.title.contains(query, ignoreCase = true) ||
                it.assignment.subject.contains(query, ignoreCase = true) ||
                it.assignment.assignmentType.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
