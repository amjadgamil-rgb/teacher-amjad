package com.example.presentation.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Assignment
import com.example.domain.model.Student
import com.example.domain.model.Submission
import com.example.domain.model.SubmissionStatus
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudentSubmissionItem(
    val student: Student,
    val submission: Submission?,
    val displayStatus: SubmissionStatus,
    val score: Int?,
    val shortRating: String,
    val answer: String,
    val attachmentUrl: String,
    val attachmentName: String,
    val submittedAt: Long,
    val feedback: String
)

data class SubmissionsStats(
    val totalCount: Int = 0,
    val submittedCount: Int = 0,
    val notSubmittedCount: Int = 0,
    val lateCount: Int = 0,
    val gradedCount: Int = 0,
    val avgScore: Double = 0.0,
    val highestScore: Int = 0,
    val lowestScore: Int = 0
)

class SubmissionsViewModel(private val repository: AppRepository) : ViewModel() {
    
    private val _assignment = MutableStateFlow<Assignment?>(null)
    val assignment: StateFlow<Assignment?> = _assignment.asStateFlow()

    private val _students = MutableStateFlow<List<Student>>(emptyList())
    private val _submissions = MutableStateFlow<List<Submission>>(emptyList())

    val selectedTab = MutableStateFlow(0) // 0: الكل, 1: تم التسليم, 2: متأخر, 3: لم يسلم, 4: تم التصحيح
    val searchQuery = MutableStateFlow("")

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadSubmissions(assignmentId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getAssignmentById(assignmentId).collect { assignmentObj ->
                _assignment.value = assignmentObj
                if (assignmentObj != null) {
                    repository.getStudents().collect { allStudents ->
                        val classStudents = allStudents.filter { it.classId == assignmentObj.classId }
                        val filteredStudents = if (assignmentObj.studentIds.isNotEmpty()) {
                            classStudents.filter { assignmentObj.studentIds.contains(it.id) }
                        } else {
                            classStudents
                        }
                        _students.value = filteredStudents
                    }
                }
                _isLoading.value = false
            }
        }
        viewModelScope.launch {
            repository.getSubmissionsForAssignment(assignmentId).collect { subs ->
                _submissions.value = subs
            }
        }
    }

    val submissionStats: StateFlow<SubmissionsStats> = combine(_students, _submissions) { studentsList, submissionsList ->
        val total = studentsList.size
        val subMap = submissionsList.associateBy { it.studentId }
        
        var submitted = 0
        var late = 0
        var notSubmitted = 0
        var graded = 0
        val gradedScores = mutableListOf<Int>()

        for (student in studentsList) {
            val sub = subMap[student.id]
            when {
                sub == null || sub.status == SubmissionStatus.NOT_SUBMITTED || sub.status == SubmissionStatus.NOT_STARTED -> {
                    notSubmitted++
                }
                sub.status == SubmissionStatus.LATE -> {
                    submitted++
                    late++
                }
                sub.status == SubmissionStatus.SUBMITTED -> {
                    submitted++
                }
                sub.status == SubmissionStatus.GRADED -> {
                    submitted++
                    graded++
                    if (sub.score != null) {
                        gradedScores.add(sub.score)
                    }
                }
                else -> {
                    notSubmitted++
                }
            }
        }

        val avg = if (gradedScores.isNotEmpty()) gradedScores.average() else 0.0
        val high = gradedScores.maxOrNull() ?: 0
        val low = gradedScores.minOrNull() ?: 0

        SubmissionsStats(
            totalCount = total,
            submittedCount = submitted,
            notSubmittedCount = notSubmitted,
            lateCount = late,
            gradedCount = graded,
            avgScore = avg,
            highestScore = high,
            lowestScore = low
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SubmissionsStats())

    val submissionItems: StateFlow<List<StudentSubmissionItem>> = combine(
        _students,
        _submissions,
        selectedTab,
        searchQuery
    ) { studentsList, submissionsList, tab, query ->
        val subMap = submissionsList.associateBy { it.studentId }
        
        val items = studentsList.map { student ->
            val sub = subMap[student.id]
            val status = when {
                sub == null -> SubmissionStatus.NOT_SUBMITTED
                sub.status == SubmissionStatus.GRADED -> SubmissionStatus.GRADED
                sub.status == SubmissionStatus.SUBMITTED -> SubmissionStatus.SUBMITTED
                sub.status == SubmissionStatus.LATE -> SubmissionStatus.LATE
                sub.status == SubmissionStatus.IN_PROGRESS -> SubmissionStatus.IN_PROGRESS
                else -> SubmissionStatus.NOT_SUBMITTED
            }
            StudentSubmissionItem(
                student = student,
                submission = sub,
                displayStatus = status,
                score = sub?.score,
                shortRating = sub?.shortRating ?: "",
                answer = sub?.answer ?: "",
                attachmentUrl = sub?.attachmentUrl ?: "",
                attachmentName = sub?.attachmentName ?: "",
                submittedAt = sub?.submittedAt ?: 0L,
                feedback = sub?.feedback ?: sub?.notes ?: ""
            )
        }

        val filteredByTab = when (tab) {
            1 -> items.filter { it.displayStatus == SubmissionStatus.SUBMITTED || it.displayStatus == SubmissionStatus.LATE || it.displayStatus == SubmissionStatus.GRADED }
            2 -> items.filter { it.displayStatus == SubmissionStatus.LATE }
            3 -> items.filter { it.displayStatus == SubmissionStatus.NOT_SUBMITTED || it.displayStatus == SubmissionStatus.IN_PROGRESS }
            4 -> items.filter { it.displayStatus == SubmissionStatus.GRADED }
            else -> items
        }

        if (query.isBlank()) {
            filteredByTab
        } else {
            filteredByTab.filter { it.student.name.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun gradeSubmission(student: Student, score: Int, feedback: String, shortRating: String = "") {
        val currentAssign = _assignment.value ?: return
        viewModelScope.launch {
            val existingSub = _submissions.value.find { it.studentId == student.id }
            val updated = if (existingSub != null) {
                existingSub.copy(
                    score = score,
                    shortRating = shortRating,
                    feedback = feedback,
                    notes = feedback,
                    status = SubmissionStatus.GRADED,
                    gradedAt = System.currentTimeMillis()
                )
            } else {
                Submission(
                    id = "${currentAssign.id}_${student.id}",
                    assignmentId = currentAssign.id,
                    studentId = student.id,
                    teacherId = currentAssign.teacherId,
                    classId = currentAssign.classId,
                    studentName = student.name,
                    status = SubmissionStatus.GRADED,
                    score = score,
                    shortRating = shortRating,
                    feedback = feedback,
                    notes = feedback,
                    submittedAt = System.currentTimeMillis(),
                    gradedAt = System.currentTimeMillis()
                )
            }
            repository.updateSubmission(updated)

            // Send notification to student about their grade and feedback
            try {
                val ratingPart = if (shortRating.isNotBlank()) " ($shortRating)" else ""
                val notifTitle = "تم تصحيح واجب: ${currentAssign.title}"
                val notifBody = "حصلت على درجة $score من ${currentAssign.maxScore}$ratingPart. ${if (feedback.isNotBlank()) "ملاحظات المعلم: $feedback" else ""}".trim()
                val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                repository.addNotification(
                    com.example.domain.model.Notification(
                        id = "notif_${System.currentTimeMillis()}_${updated.id}",
                        notificationId = "notif_${System.currentTimeMillis()}_${updated.id}",
                        recipientId = student.id,
                        recipientRole = "student",
                        targetUserId = student.id,
                        userId = student.id,
                        title = notifTitle,
                        content = notifBody,
                        body = notifBody,
                        message = notifBody,
                        type = com.example.domain.model.NotificationType.RESULT,
                        date = sdfDate,
                        time = sdfTime,
                        sender = "المعلم",
                        studentId = student.id,
                        studentName = student.name,
                        sectionId = currentAssign.sectionId.ifBlank { "school" },
                        priority = "HIGH",
                        relatedType = "assignment",
                        relatedItemId = currentAssign.id,
                        referenceId = currentAssign.id,
                        createdAt = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                // Non-blocking notification
            }
        }
    }
}
