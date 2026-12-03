package com.example.presentation.exams.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.util.ExamAnswerEvaluator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class OralExamMistakeType(
    val title: String,
    val subtitle: String,
    val defaultPenalty: Double,
    val iconEmoji: String
) {
    MEMORIZATION("خطأ حفظ / نسيان", "تعثر في الآية أو استبدال كلمة", 2.0, "🧠"),
    PROMPTING("تنبيه وترديد", "تنبيه المعلم للطالب لتدارك الآية", 1.0, "🔔"),
    TAJWEED("أحكام تجويد ومخارج", "غنّة، مد، إخفاء، إدغام، مخارج", 0.5, "🗣️"),
    TASHKEEL("خطأ تشكيل وحركات", "حركة إعرابية أو بنية كلمة", 0.5, "✏️"),
    WAQF("وقف وابتداء", "وقف قبيح أو قطع مخل بالمعنى", 0.5, "🛑")
}

data class OralExamMistakeCount(
    val memorization: Int = 0,
    val prompting: Int = 0,
    val tajweed: Int = 0,
    val tashkeel: Int = 0,
    val waqf: Int = 0
) {
    val totalMistakes: Int get() = memorization + prompting + tajweed + tashkeel + waqf

    fun calculateTotalDeduction(): Double {
        return (memorization * OralExamMistakeType.MEMORIZATION.defaultPenalty) +
                (prompting * OralExamMistakeType.PROMPTING.defaultPenalty) +
                (tajweed * OralExamMistakeType.TAJWEED.defaultPenalty) +
                (tashkeel * OralExamMistakeType.TASHKEEL.defaultPenalty) +
                (waqf * OralExamMistakeType.WAQF.defaultPenalty)
    }

    fun toRecitationErrorBreakdown(): RecitationErrorBreakdown {
        return RecitationErrorBreakdown(
            memorizationErrors = memorization,
            forgettingErrors = memorization,
            promptingErrors = prompting,
            tajweedErrors = tajweed,
            tashkeelErrors = tashkeel,
            waqfErrors = waqf
        )
    }
}

class TeacherOralExamSessionViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val teacherId: String
        get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()

    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _allStudents = MutableStateFlow<List<Student>>(emptyList())
    val allStudents: StateFlow<List<Student>> = _allStudents.asStateFlow()

    private val _filteredStudents = MutableStateFlow<List<Student>>(emptyList())
    val filteredStudents: StateFlow<List<Student>> = _filteredStudents.asStateFlow()

    private val _selectedStudent = MutableStateFlow<Student?>(null)
    val selectedStudent: StateFlow<Student?> = _selectedStudent.asStateFlow()

    private val _studentAnswers = MutableStateFlow<Map<String, String>>(emptyMap())
    val studentAnswers: StateFlow<Map<String, String>> = _studentAnswers.asStateFlow()

    private val _questionScores = MutableStateFlow<Map<String, Int>>(emptyMap())
    val questionScores: StateFlow<Map<String, Int>> = _questionScores.asStateFlow()

    private val _questionNotes = MutableStateFlow<Map<String, String>>(emptyMap())
    val questionNotes: StateFlow<Map<String, String>> = _questionNotes.asStateFlow()

    // Real-time Oral / Quran Recitation Mistakes Counter
    private val _mistakeCounts = MutableStateFlow(OralExamMistakeCount())
    val mistakeCounts: StateFlow<OralExamMistakeCount> = _mistakeCounts.asStateFlow()

    // Quran target Surah and Ayah fields
    val targetSurahName = MutableStateFlow("")
    val targetFromAyah = MutableStateFlow(1)
    val targetToAyah = MutableStateFlow(10)

    val overallTeacherNotes = MutableStateFlow("")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _sessionTimerSeconds = MutableStateFlow(0)
    val sessionTimerSeconds: StateFlow<Int> = _sessionTimerSeconds.asStateFlow()

    private val _showFinishSummaryDialog = MutableStateFlow(false)
    val showFinishSummaryDialog: StateFlow<Boolean> = _showFinishSummaryDialog.asStateFlow()

    private val _sessionCode = MutableStateFlow("")
    val sessionCode: StateFlow<String> = _sessionCode.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var timerJob: Job? = null

    // Base score calculation
    val maxScore: StateFlow<Int> = combine(_exam, _questions) { examObj, qList ->
        val sum = qList.sumOf { it.points }
        when {
            sum > 0 -> sum
            examObj != null && examObj.effectiveMaxScore > 0 -> examObj.effectiveMaxScore
            else -> 100
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 100)

    // Dynamic Live Score: if standard questions exist, it is question scores minus mistake deductions;
    // if purely oral recitation without separate questions, starts from maxScore (100) and decrements live
    val liveCalculatedScore: StateFlow<Double> = combine(
        _questions,
        _questionScores,
        _mistakeCounts,
        maxScore
    ) { qList, scores, mistakes, max ->
        val deduction = mistakes.calculateTotalDeduction()
        if (qList.isNotEmpty()) {
            val answeredSum = scores.values.sum().toDouble()
            (answeredSum - deduction).coerceIn(0.0, max.toDouble())
        } else {
            (max.toDouble() - deduction).coerceIn(0.0, max.toDouble())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 100.0)

    val livePercentage: StateFlow<Double> = combine(liveCalculatedScore, maxScore) { score, max ->
        if (max > 0) (score / max.toDouble()) * 100.0 else 0.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 100.0)

    val livePerformanceLevel: StateFlow<PerformanceLevel> = livePercentage.map { pct ->
        PerformanceLevel.fromScore(pct.toInt())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PerformanceLevel.EXCELLENT)

    fun initializeSession(examId: String, initialStudentId: String? = null) {
        viewModelScope.launch {
            repository.getExamById(examId).collect { loadedExam ->
                _exam.value = loadedExam
                if (loadedExam != null) {
                    if (targetSurahName.value.isBlank()) {
                        targetSurahName.value = loadedExam.subject.ifBlank { loadedExam.title }
                    }
                }
                filterStudentsForExam(loadedExam)
            }
        }

        viewModelScope.launch {
            repository.getQuestionsForExam(examId).collect { list ->
                val sorted = list.sortedBy { it.order }
                _questions.value = sorted
            }
        }

        viewModelScope.launch {
            repository.getStudents().collect { students ->
                _allStudents.value = students
                filterStudentsForExam(_exam.value)
                if (!initialStudentId.isNullOrBlank() && _selectedStudent.value == null) {
                    val target = students.find { it.id == initialStudentId }
                    if (target != null) {
                        selectStudent(target)
                    }
                }
            }
        }

        if (_sessionCode.value.isBlank()) {
            _sessionCode.value = "#${(100000..999999).random()}"
        }
        startTimer()
    }

    private fun filterStudentsForExam(exam: Exam?) {
        val all = _allStudents.value
        if (exam == null || all.isEmpty()) {
            _filteredStudents.value = all
            return
        }

        val filtered = when {
            exam.isQuranExam -> all.filter { it.isQuranStudent }
            exam.classId.isNotBlank() -> all.filter { it.classId == exam.classId || it.classRoom == exam.classRoom }
            else -> all.filter { it.isSchoolStudent }
        }
        _filteredStudents.value = if (filtered.isNotEmpty()) filtered else all
    }

    fun selectStudent(student: Student) {
        _selectedStudent.value = student
        _currentQuestionIndex.value = 0
        _studentAnswers.value = emptyMap()
        _questionScores.value = emptyMap()
        _questionNotes.value = emptyMap()
        _mistakeCounts.value = OralExamMistakeCount()
        overallTeacherNotes.value = ""
        _sessionTimerSeconds.value = 0
        _sessionCode.value = "#${(100000..999999).random()}"
    }

    // Mistake increment / decrement
    fun incrementMistake(type: OralExamMistakeType) {
        val current = _mistakeCounts.value
        _mistakeCounts.value = when (type) {
            OralExamMistakeType.MEMORIZATION -> current.copy(memorization = current.memorization + 1)
            OralExamMistakeType.PROMPTING -> current.copy(prompting = current.prompting + 1)
            OralExamMistakeType.TAJWEED -> current.copy(tajweed = current.tajweed + 1)
            OralExamMistakeType.TASHKEEL -> current.copy(tashkeel = current.tashkeel + 1)
            OralExamMistakeType.WAQF -> current.copy(waqf = current.waqf + 1)
        }
    }

    fun decrementMistake(type: OralExamMistakeType) {
        val current = _mistakeCounts.value
        _mistakeCounts.value = when (type) {
            OralExamMistakeType.MEMORIZATION -> current.copy(memorization = (current.memorization - 1).coerceAtLeast(0))
            OralExamMistakeType.PROMPTING -> current.copy(prompting = (current.prompting - 1).coerceAtLeast(0))
            OralExamMistakeType.TAJWEED -> current.copy(tajweed = (current.tajweed - 1).coerceAtLeast(0))
            OralExamMistakeType.TASHKEEL -> current.copy(tashkeel = (current.tashkeel - 1).coerceAtLeast(0))
            OralExamMistakeType.WAQF -> current.copy(waqf = (current.waqf - 1).coerceAtLeast(0))
        }
    }

    fun resetMistakes() {
        _mistakeCounts.value = OralExamMistakeCount()
    }

    fun appendQuickFeedback(chipText: String) {
        val current = overallTeacherNotes.value.trim()
        if (current.isBlank()) {
            overallTeacherNotes.value = chipText
        } else if (!current.contains(chipText)) {
            overallTeacherNotes.value = "$current • $chipText"
        }
    }

    fun setAnswer(questionId: String, answer: String, autoEvaluate: Boolean = true) {
        val currentAnswers = _studentAnswers.value.toMutableMap()
        currentAnswers[questionId] = answer
        _studentAnswers.value = currentAnswers

        if (autoEvaluate) {
            val q = _questions.value.find { it.id == questionId }
            if (q != null) {
                val pts = ExamAnswerEvaluator.evaluateQuestionPoints(q, answer)
                setQuestionScore(questionId, pts)
            }
        }
    }

    fun setQuestionScore(questionId: String, score: Int) {
        val q = _questions.value.find { it.id == questionId }
        val maxPoints = q?.points ?: 100
        val clamped = score.coerceIn(0, maxPoints)

        val currentScores = _questionScores.value.toMutableMap()
        currentScores[questionId] = clamped
        _questionScores.value = currentScores
    }

    fun setQuestionNote(questionId: String, note: String) {
        val notes = _questionNotes.value.toMutableMap()
        notes[questionId] = note
        _questionNotes.value = notes
    }

    fun markCorrect(questionId: String) {
        val q = _questions.value.find { it.id == questionId } ?: return
        val answerText = when (q.type) {
            QuestionType.TRUE_FALSE -> q.correctAnswer.ifBlank { "صح" }
            QuestionType.MULTIPLE_CHOICE -> q.correctAnswer
            else -> "إجابة صحيحة نموذجية"
        }
        setAnswer(questionId, answerText, autoEvaluate = false)
        setQuestionScore(questionId, q.points)
    }

    fun markWrong(questionId: String) {
        val q = _questions.value.find { it.id == questionId } ?: return
        val wrongText = when (q.type) {
            QuestionType.TRUE_FALSE -> if (q.correctAnswer.contains("صح")) "خطأ" else "صح"
            else -> "إجابة خاطئة"
        }
        setAnswer(questionId, wrongText, autoEvaluate = false)
        setQuestionScore(questionId, 0)
    }

    fun nextQuestion() {
        if (_currentQuestionIndex.value < _questions.value.size - 1) {
            _currentQuestionIndex.value += 1
        }
    }

    fun previousQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }

    fun goToQuestion(index: Int) {
        if (index in _questions.value.indices) {
            _currentQuestionIndex.value = index
        }
    }

    fun promptFinishSummary() {
        if (_selectedStudent.value == null) {
            _errorMessage.value = "يرجى اختيار طالب أولاً لبدء واعتماد الجلسة"
            return
        }
        _showFinishSummaryDialog.value = true
    }

    fun dismissFinishSummary() {
        _showFinishSummaryDialog.value = false
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun saveAndCompleteSession(onComplete: (submissionId: String) -> Unit) {
        val student = _selectedStudent.value ?: return
        val examObj = _exam.value ?: return
        val qList = _questions.value
        val mistakes = _mistakeCounts.value

        viewModelScope.launch {
            _isSaving.value = true
            try {
                val subId = UUID.randomUUID().toString()
                val answersMap = _studentAnswers.value
                val scoresMap = _questionScores.value

                var correctCount = 0
                var wrongCount = 0
                var unansweredCount = 0

                qList.forEach { q ->
                    val ans = answersMap[q.id]
                    val pts = scoresMap[q.id] ?: 0
                    if (ans.isNullOrBlank() && !scoresMap.containsKey(q.id)) {
                        unansweredCount++
                    } else if (pts > 0) {
                        correctCount++
                    } else {
                        wrongCount++
                    }
                }

                val hasUnscoredEssay = qList.any { q ->
                    q.isEssay && !scoresMap.containsKey(q.id)
                }

                val finalScore = liveCalculatedScore.value.toInt()
                val finalPercentage = livePercentage.value
                val finalPerfLevel = livePerformanceLevel.value

                val combinedNotes = buildString {
                    if (overallTeacherNotes.value.isNotBlank()) {
                        append(overallTeacherNotes.value.trim())
                    }
                    if (mistakes.totalMistakes > 0) {
                        if (isNotEmpty()) append("\n---\n")
                        append("تفصيل الأخطاء الشفهية: ")
                        val details = mutableListOf<String>()
                        if (mistakes.memorization > 0) details.add("أخطاء حفظ (${mistakes.memorization})")
                        if (mistakes.prompting > 0) details.add("تنبيه وترديد (${mistakes.prompting})")
                        if (mistakes.tajweed > 0) details.add("تجويد ومخارج (${mistakes.tajweed})")
                        if (mistakes.tashkeel > 0) details.add("تشكيل (${mistakes.tashkeel})")
                        if (mistakes.waqf > 0) details.add("وقف وابتداء (${mistakes.waqf})")
                        append(details.joinToString("، "))
                    }
                    val notesMap = _questionNotes.value
                    if (notesMap.isNotEmpty()) {
                        if (isNotEmpty()) append("\n---\n")
                        append("ملاحظات الأسئلة:\n")
                        notesMap.forEach { (qid, note) ->
                            val qIndex = qList.indexOfFirst { it.id == qid } + 1
                            append("س$qIndex: $note\n")
                        }
                    }
                }.trim()

                val submission = ExamSubmission(
                    id = subId,
                    examId = examObj.id,
                    examTitle = examObj.title,
                    studentId = student.id,
                    uid = student.uid ?: student.id,
                    teacherId = examObj.teacherId.ifBlank { teacherId },
                    studentName = student.name,
                    studentType = if (examObj.isQuranExam || student.isQuranStudent) "quran" else "school",
                    examContext = if (examObj.isQuranExam || student.isQuranStudent) "quran" else "school",
                    score = finalScore,
                    percentage = finalPercentage,
                    status = ExamSubmissionStatus.COMPLETED,
                    answers = answersMap,
                    questionScores = scoresMap,
                    correctCount = correctCount,
                    wrongCount = wrongCount,
                    unansweredCount = unansweredCount,
                    attempts = 1,
                    needsGrading = hasUnscoredEssay,
                    manualGradingRequired = hasUnscoredEssay,
                    gradingStatus = if (hasUnscoredEssay) "NEEDS_GRADING" else "AUTO_GRADED",
                    teacherNotes = combinedNotes,
                    teacherFeedback = combinedNotes,
                    startedAt = System.currentTimeMillis() - (_sessionTimerSeconds.value * 1000L),
                    submittedAt = System.currentTimeMillis(),
                    gradedAt = System.currentTimeMillis(),
                    examCode = _sessionCode.value.ifBlank { examObj.accessCode }
                )

                // Save Exam Submission
                repository.saveExamSubmission(submission)

                // If Quran Exam or Student is in Quran Circle, also record a QuranRecitationRecord
                if (examObj.isQuranExam || student.isQuranStudent) {
                    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val surahName = targetSurahName.value.ifBlank { examObj.subject.ifBlank { examObj.title } }
                    val quranRecord = QuranRecitationRecord(
                        id = UUID.randomUUID().toString(),
                        studentId = student.id,
                        studentName = student.name,
                        classId = student.classId.ifBlank { examObj.classId },
                        teacherId = examObj.teacherId.ifBlank { teacherId },
                        surahName = surahName,
                        surah = surahName,
                        fromAyah = targetFromAyah.value,
                        toAyah = targetToAyah.value,
                        type = RecitationType.REVISION,
                        date = todayStr,
                        score = finalScore.coerceIn(0, 100),
                        performanceLevel = finalPerfLevel,
                        memorizationErrors = mistakes.memorization,
                        tajweedErrors = mistakes.tajweed,
                        recitationErrors = mistakes.prompting,
                        waqfErrors = mistakes.waqf,
                        errorBreakdown = mistakes.toRecitationErrorBreakdown(),
                        totalErrors = mistakes.totalMistakes,
                        notes = combinedNotes,
                        teacherNotes = combinedNotes,
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    repository.saveQuranRecitation(quranRecord)
                }

                _showFinishSummaryDialog.value = false
                onComplete(subId)
            } catch (e: Exception) {
                _errorMessage.value = "حدث خطأ أثناء حفظ نتيجة الجلسة: ${e.message}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _sessionTimerSeconds.value += 1
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
