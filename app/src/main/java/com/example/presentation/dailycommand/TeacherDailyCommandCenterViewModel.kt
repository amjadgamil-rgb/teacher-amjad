package com.example.presentation.dailycommand

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class TeacherDailyCommandCenterViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val localDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }
    private val arabicDateFormatter = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).apply {
        timeZone = TimeZone.getDefault()
    }
    private val timeFormatter = SimpleDateFormat("hh:mm a", Locale("ar")).apply {
        timeZone = TimeZone.getDefault()
    }

    private val _manualRefreshTrigger = MutableStateFlow(0L)
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val currentSection: StateFlow<EducationalSection> = EducationalSectionManager.currentSection

    fun selectSection(section: EducationalSection) {
        EducationalSectionManager.selectSection(section)
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _manualRefreshTrigger.value = System.currentTimeMillis()
            kotlinx.coroutines.delay(400)
            _isRefreshing.value = false
        }
    }

    private fun getTodayDateString(): String {
        return localDateFormat.format(Date())
    }

    private fun formatArabicDate(dateStr: String): String {
        return try {
            val date = localDateFormat.parse(dateStr) ?: Date()
            arabicDateFormatter.format(date)
        } catch (e: Exception) {
            arabicDateFormatter.format(Date())
        }
    }

    private fun isMatchingDate(dateStr: String?, timestamp: Long, targetDate: String): Boolean {
        if (!dateStr.isNullOrBlank()) {
            val normalized = dateStr.trim().take(10)
            if (normalized == targetDate) return true
        }
        if (timestamp > 0L) {
            val formatted = localDateFormat.format(Date(timestamp))
            if (formatted == targetDate) return true
        }
        return false
    }

    // Repository flows
    private val studentsFlow = repository.getStudents()
    private val attendanceFlow = repository.getAllAttendanceRecords()
    private val quranRecitationsFlow = repository.getQuranRecitations()
    private val examsFlow = repository.getExams()
    private val examSubmissionsFlow = repository.getAllExamSubmissions()
    private val assignmentsFlow = repository.getAssignments()
    private val submissionsFlow = repository.getAllSubmissions()

    val uiState: StateFlow<TeacherDailyCommandCenterUiState> = combine(
        combine(
            studentsFlow,
            attendanceFlow,
            quranRecitationsFlow,
            examsFlow,
            examSubmissionsFlow
        ) { students, attendance, recitations, exams, examSubmissions ->
            Tuple1(students, attendance, recitations, exams, examSubmissions)
        },
        combine(
            assignmentsFlow,
            submissionsFlow,
            currentSection,
            _manualRefreshTrigger
        ) { assignments, submissions, section, _ ->
            Tuple2(assignments, submissions, section)
        }
    ) { t1, t2 ->
        Pair(t1, t2)
    }.flatMapLatest { (t1, t2) ->
        val sectionId = if (t2.section == EducationalSection.QURAN) "quran" else "school"
        repository.getConversations(sectionId).map { conversations ->
            buildUiState(t1, t2, conversations)
        }
    }.catch { error ->
        _errorMessage.value = "تعذر تحميل بعض بيانات اليوم: ${error.localizedMessage ?: "خطأ غير معروف"}"
        emit(
            TeacherDailyCommandCenterUiState(
                isLoading = false,
                errorMessage = _errorMessage.value,
                currentDate = getTodayDateString(),
                formattedArabicDate = formatArabicDate(getTodayDateString())
            )
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(30000),
        TeacherDailyCommandCenterUiState(
            isLoading = true,
            currentDate = getTodayDateString(),
            formattedArabicDate = formatArabicDate(getTodayDateString())
        )
    )

    private fun buildUiState(
        t1: Tuple1,
        t2: Tuple2,
        conversations: List<ConversationSummary>
    ): TeacherDailyCommandCenterUiState {
        val todayStr = getTodayDateString()
        val formattedArabic = formatArabicDate(todayStr)
        val section = t2.section
        val isQuranSection = section == EducationalSection.QURAN

        // Teacher Display Name
        val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val rawName = auth?.currentUser?.displayName?.ifBlank { "أمجد" } ?: "أمجد"
        val teacherName = if (rawName.startsWith("أستاذ") || rawName.startsWith("الأستاذ")) rawName else "أستاذ $rawName"

        // 1. FILTER STUDENTS STRICTLY BY SECTION
        val sectionStudents = t1.students.filter { student ->
            if (isQuranSection) {
                student.isQuranStudent
            } else {
                student.isSchoolStudent
            }
        }.sortedBy { it.name }

        val studentIdSet = sectionStudents.map { it.id }.toSet()

        // 2. FILTER ATTENDANCE FOR TODAY AND SECTION
        val allSectionAttendance = t1.attendance.filter { record ->
            studentIdSet.contains(record.studentId) ||
                    (if (isQuranSection) record.isQuranAttendance else !record.isQuranAttendance)
        }

        val todayAttendanceRecords = allSectionAttendance.filter { record ->
            isMatchingDate(record.date, record.createdAt, todayStr)
        }

        val recordedAttendanceList = sectionStudents.mapNotNull { student ->
            val record = todayAttendanceRecords.firstOrNull { it.studentId == student.id }
            if (record != null) {
                StudentAttendanceDailyInfo(student = student, record = record, isRecorded = true)
            } else null
        }

        val unrecordedAttendanceStudents = sectionStudents.filter { student ->
            todayAttendanceRecords.none { it.studentId == student.id }
        }

        val attendanceRecordedCount = recordedAttendanceList.size
        val totalExpectedAttendance = sectionStudents.size
        val attendanceSummaryText = if (attendanceRecordedCount == 0 && totalExpectedAttendance > 0) {
            "لم يسجل بعد"
        } else {
            "$attendanceRecordedCount / $totalExpectedAttendance"
        }

        // 3. FILTER RECITATIONS (MEMORIZATION & REVISION) TODAY FOR SECTION
        val allSectionRecitations = if (isQuranSection) {
            t1.recitations.filter { studentIdSet.contains(it.studentId) }
        } else {
            emptyList()
        }

        val todayRecitations = allSectionRecitations.filter { rec ->
            isMatchingDate(rec.date, rec.createdAt, todayStr)
        }

        val todayMemorizations = todayRecitations.filter { it.type == RecitationType.NEW_MEMORIZATION }
        val todayRevisions = todayRecitations.filter { it.type != RecitationType.NEW_MEMORIZATION }

        val recordedMemorizationList = sectionStudents.mapNotNull { student ->
            val rec = todayMemorizations.firstOrNull { it.studentId == student.id }
            if (rec != null) {
                StudentRecitationDailyInfo(student = student, record = rec, isRecorded = true)
            } else null
        }

        val unrecordedMemorizationStudents = if (isQuranSection) {
            sectionStudents.filter { student ->
                todayMemorizations.none { it.studentId == student.id }
            }
        } else emptyList()

        val memorizationRecordedCount = recordedMemorizationList.size
        val memorizationSummaryText = if (!isQuranSection) {
            "خاص بالتحفيظ"
        } else if (memorizationRecordedCount == 0 && sectionStudents.isNotEmpty()) {
            "لم يسجل بعد"
        } else {
            "$memorizationRecordedCount / ${sectionStudents.size}"
        }

        val recordedRevisionList = sectionStudents.mapNotNull { student ->
            val rec = todayRevisions.firstOrNull { it.studentId == student.id }
            if (rec != null) {
                StudentRecitationDailyInfo(student = student, record = rec, isRecorded = true)
            } else null
        }

        val unrecordedRevisionStudents = if (isQuranSection) {
            sectionStudents.filter { student ->
                todayRevisions.none { it.studentId == student.id }
            }
        } else emptyList()

        val revisionRecordedCount = recordedRevisionList.size
        val revisionSummaryText = if (!isQuranSection) {
            "خاص بالتحفيظ"
        } else if (revisionRecordedCount == 0 && sectionStudents.isNotEmpty()) {
            "لم يسجل بعد"
        } else {
            "$revisionRecordedCount / ${sectionStudents.size}"
        }

        // 4. FILTER EXAMS FOR SECTION
        val sectionExams = t1.exams.filter { exam ->
            if (isQuranSection) exam.isQuranExam || exam.classRoom.contains("حلقة")
            else exam.isSchoolExam || !exam.classRoom.contains("حلقة")
        }
        val sectionExamIds = sectionExams.map { it.id }.toSet()

        val sectionExamSubmissions = t1.examSubmissions.filter { sub ->
            studentIdSet.contains(sub.studentId) || sectionExamIds.contains(sub.examId)
        }

        val examsNeedingGrading = sectionExamSubmissions.filter { sub ->
            sub.needsGrading || sub.gradingStatus.equals("PENDING_REVIEW", ignoreCase = true)
        }.map { sub ->
            val examTitle = sectionExams.firstOrNull { it.id == sub.examId }?.title ?: sub.examTitle.ifBlank { "اختبار" }
            val studentName = sectionStudents.firstOrNull { it.id == sub.studentId }?.name ?: sub.studentName.ifBlank { "طالب" }
            ExamFollowupItem(
                examId = sub.examId,
                examTitle = examTitle,
                studentName = studentName,
                studentId = sub.studentId,
                score = sub.score,
                maxScore = sub.maxScore,
                needsGrading = true,
                isGraded = false,
                submittedAt = sub.submittedAt
            )
        }

        val recentlyGradedExams = sectionExamSubmissions.filter { sub ->
            sub.status == ExamSubmissionStatus.COMPLETED && !sub.needsGrading && sub.gradedAt > 0L
        }.sortedByDescending { it.gradedAt }.take(5).map { sub ->
            val examTitle = sectionExams.firstOrNull { it.id == sub.examId }?.title ?: sub.examTitle.ifBlank { "اختبار" }
            val studentName = sectionStudents.firstOrNull { it.id == sub.studentId }?.name ?: sub.studentName.ifBlank { "طالب" }
            ExamFollowupItem(
                examId = sub.examId,
                examTitle = examTitle,
                studentName = studentName,
                studentId = sub.studentId,
                score = sub.score,
                maxScore = sub.maxScore,
                needsGrading = false,
                isGraded = true,
                submittedAt = sub.submittedAt
            )
        }

        val newExamResults = sectionExamSubmissions.filter { sub ->
            sub.status == ExamSubmissionStatus.COMPLETED && isMatchingDate(null, sub.submittedAt, todayStr)
        }.sortedByDescending { it.submittedAt }.take(5).map { sub ->
            val examTitle = sectionExams.firstOrNull { it.id == sub.examId }?.title ?: sub.examTitle.ifBlank { "اختبار" }
            val studentName = sectionStudents.firstOrNull { it.id == sub.studentId }?.name ?: sub.studentName.ifBlank { "طالب" }
            ExamFollowupItem(
                examId = sub.examId,
                examTitle = examTitle,
                studentName = studentName,
                studentId = sub.studentId,
                score = sub.score,
                maxScore = sub.maxScore,
                needsGrading = sub.needsGrading,
                isGraded = !sub.needsGrading,
                submittedAt = sub.submittedAt
            )
        }

        val examsSummaryText = if (examsNeedingGrading.isNotEmpty()) {
            "${examsNeedingGrading.size} تحتاج تصحيح"
        } else if (newExamResults.isNotEmpty()) {
            "${newExamResults.size} نتيجة اليوم"
        } else if (sectionExams.isEmpty()) {
            "لا توجد اليوم"
        } else {
            "${sectionExams.size} اختبارات"
        }

        // 5. FILTER ASSIGNMENTS FOR SECTION
        val sectionAssignments = t2.assignments.filter { ass ->
            if (isQuranSection) ass.isQuranAssignment || ass.classRoom.contains("حلقة")
            else ass.isSchoolAssignment || !ass.classRoom.contains("حلقة")
        }
        val sectionAssignmentIds = sectionAssignments.map { it.id }.toSet()

        val sectionSubmissions = t2.submissions.filter { sub ->
            studentIdSet.contains(sub.studentId) || sectionAssignmentIds.contains(sub.assignmentId)
        }

        val submittedToday = sectionSubmissions.filter { sub ->
            (sub.status == SubmissionStatus.SUBMITTED || sub.status == SubmissionStatus.GRADED || sub.status == SubmissionStatus.LATE) &&
                    isMatchingDate(null, sub.submittedAt, todayStr)
        }.map { sub ->
            val assTitle = sectionAssignments.firstOrNull { it.id == sub.assignmentId }?.title ?: "واجب"
            val studentName = sectionStudents.firstOrNull { it.id == sub.studentId }?.name ?: sub.studentName.ifBlank { "طالب" }
            AssignmentFollowupItem(
                assignmentId = sub.assignmentId,
                assignmentTitle = assTitle,
                studentName = studentName,
                studentId = sub.studentId,
                isSubmitted = true,
                isLate = sub.isLate,
                dueDate = "",
                submittedAt = sub.submittedAt
            )
        }

        // Pending assignments (assigned to students who haven't submitted yet)
        val pendingAssignmentsList = mutableListOf<AssignmentFollowupItem>()
        for (ass in sectionAssignments) {
            val assignedStudents = if (ass.studentIds.isNotEmpty()) {
                sectionStudents.filter { ass.studentIds.contains(it.id) }
            } else {
                sectionStudents
            }
            for (student in assignedStudents) {
                val hasSub = sectionSubmissions.any { it.assignmentId == ass.id && it.studentId == student.id && (it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED) }
                if (!hasSub) {
                    pendingAssignmentsList.add(
                        AssignmentFollowupItem(
                            assignmentId = ass.id,
                            assignmentTitle = ass.title,
                            studentName = student.name,
                            studentId = student.id,
                            isSubmitted = false,
                            isLate = false,
                            dueDate = ass.dueDate,
                            submittedAt = 0L
                        )
                    )
                }
            }
        }

        val assignmentsSummaryText = if (submittedToday.isNotEmpty()) {
            "${submittedToday.size} تم تسليمها اليوم"
        } else if (pendingAssignmentsList.isNotEmpty()) {
            "${pendingAssignmentsList.size} قيد المتابعة"
        } else {
            "لا توجد اليوم"
        }

        // 6. MESSAGES FOR SECTION
        val unreadTotalMessages = conversations.sumOf { it.unreadCountForTeacher }
        val unreadConversationsList = conversations.filter { it.unreadCountForTeacher > 0 }
        val messagesSummaryText = if (unreadTotalMessages > 0) {
            "$unreadTotalMessages جديدة"
        } else {
            "0 رسائل جديدة"
        }

        // 7. SMART EVALUATION & FOLLOW-UP ALERTS (التقييم والمتابعة الذكية)
        val smartAlerts = mutableListOf<SmartFollowUpAlert>()

        for (student in sectionStudents) {
            // Attendance check
            val studentAllAtt = allSectionAttendance.filter { it.studentId == student.id }
            val absences = studentAllAtt.count { it.status == AttendanceStatus.ABSENT }
            val totalAtt = studentAllAtt.size
            val attRate = if (totalAtt > 0) (studentAllAtt.count { it.status == AttendanceStatus.PRESENT }.toDouble() / totalAtt.toDouble()) * 100.0 else 100.0

            if (absences >= 2 || (totalAtt >= 3 && attRate < 75.0)) {
                smartAlerts.add(
                    SmartFollowUpAlert(
                        student = student,
                        reason = "يحتاج إلى متابعة في الحضور",
                        detail = "نسبة الحضور ${attRate.toInt()}% ($absences غياب من $totalAtt أيام)",
                        urgency = DailyItemStatus.URGENT,
                        metricCategory = "حضور"
                    )
                )
            }

            // Exams check
            val studentExamSubs = sectionExamSubmissions.filter { it.studentId == student.id && it.status == ExamSubmissionStatus.COMPLETED }
            if (studentExamSubs.isNotEmpty()) {
                val examAvg = studentExamSubs.map { it.percentage }.average()
                if (examAvg < 70.0) {
                    smartAlerts.add(
                        SmartFollowUpAlert(
                            student = student,
                            reason = "يحتاج إلى متابعة في الاختبارات",
                            detail = "متوسط الدرجات ${examAvg.toInt()}% في ${studentExamSubs.size} اختبارات",
                            urgency = DailyItemStatus.ATTENTION,
                            metricCategory = "اختبارات"
                        )
                    )
                }
            }

            // Memorization / Revision check (Quran only)
            if (isQuranSection) {
                val studentRecs = allSectionRecitations.filter { it.studentId == student.id }
                if (studentRecs.isNotEmpty()) {
                    val lowScoreRecs = studentRecs.filter { it.score < 70 || it.totalErrors >= 3 }
                    if (lowScoreRecs.size >= 2) {
                        smartAlerts.add(
                            SmartFollowUpAlert(
                                student = student,
                                reason = "يحتاج إلى متابعة في الحفظ",
                                detail = "تكرار أخطاء التسميع في سورة ${lowScoreRecs.last().effectiveSurahName}",
                                urgency = DailyItemStatus.ATTENTION,
                                metricCategory = "حفظ"
                            )
                        )
                    }
                }
            }
        }

        // 8. 🔥 أهـم ما يحتاج إلى إنجاز اليوم (PRIORITY TASKS ORDERED BY URGENCY)
        val priorityTasksList = mutableListOf<DailyPriorityTask>()

        // 1. Attendance recording
        if (unrecordedAttendanceStudents.isNotEmpty()) {
            priorityTasksList.add(
                DailyPriorityTask(
                    id = "task_attendance",
                    type = PriorityTaskType.ATTENDANCE,
                    title = "تسجيل حضور ${unrecordedAttendanceStudents.size} من الطلاب",
                    description = "لم يتم رصد حضور اليوم لبعض الطلاب في ${section.shortName}",
                    urgency = DailyItemStatus.URGENT,
                    actionLabel = "تسجيل الحضور",
                    studentCount = unrecordedAttendanceStudents.size
                )
            )
        }

        // 2. Exam grading
        if (examsNeedingGrading.isNotEmpty()) {
            priorityTasksList.add(
                DailyPriorityTask(
                    id = "task_exams_grading",
                    type = PriorityTaskType.EXAM_GRADING,
                    title = "تصحيح ${examsNeedingGrading.size} إجابات اختبارات معلقة",
                    description = "توجد تسليمات بانتظار اعتماد درجاتها من المعلم",
                    urgency = DailyItemStatus.URGENT,
                    actionLabel = "تصحيح الاختبارات",
                    studentCount = examsNeedingGrading.size
                )
            )
        }

        // 3. Unread messages
        if (unreadTotalMessages > 0) {
            priorityTasksList.add(
                DailyPriorityTask(
                    id = "task_unread_messages",
                    type = PriorityTaskType.UNREAD_MESSAGES,
                    title = "الرد على $unreadTotalMessages رسائل جديدة",
                    description = "لديك استفسارات غير مقروءة في مركز التواصل",
                    urgency = DailyItemStatus.ATTENTION,
                    actionLabel = "فتح الرسائل",
                    studentCount = unreadConversationsList.size
                )
            )
        }

        // 4. Assignments followup
        if (pendingAssignmentsList.isNotEmpty()) {
            priorityTasksList.add(
                DailyPriorityTask(
                    id = "task_assignments",
                    type = PriorityTaskType.ASSIGNMENT_FOLLOWUP,
                    title = "متابعة تسليمات الواجبات (${pendingAssignmentsList.size} معلقة)",
                    description = "طلاب لم يسلموا الواجبات المقررة",
                    urgency = DailyItemStatus.ATTENTION,
                    actionLabel = "متابعة الواجبات",
                    studentCount = pendingAssignmentsList.size
                )
            )
        }

        // 5. Memorization recording for Quran section
        if (isQuranSection && unrecordedMemorizationStudents.isNotEmpty()) {
            priorityTasksList.add(
                DailyPriorityTask(
                    id = "task_memorization",
                    type = PriorityTaskType.MEMORIZATION_RECORDING,
                    title = "تسجيل حفظ اليوم لـ ${unrecordedMemorizationStudents.size} طلاب",
                    description = "لم يسجل حفظ اليوم لبعض طلاب الحلقة",
                    urgency = DailyItemStatus.ATTENTION,
                    actionLabel = "تسجيل الحفظ",
                    studentCount = unrecordedMemorizationStudents.size
                )
            )
        }

        // 6. Revision recording for Quran section
        if (isQuranSection && unrecordedRevisionStudents.isNotEmpty()) {
            priorityTasksList.add(
                DailyPriorityTask(
                    id = "task_revision",
                    type = PriorityTaskType.REVISION_RECORDING,
                    title = "تسجيل مراجعة اليوم لـ ${unrecordedRevisionStudents.size} طلاب",
                    description = "لم تسجل مراجعة اليوم لبعض طلاب الحلقة",
                    urgency = DailyItemStatus.ATTENTION,
                    actionLabel = "تسجيل المراجعة",
                    studentCount = unrecordedRevisionStudents.size
                )
            )
        }

        // 9. 🕒 آخر نشاط (RECENT ACTIVITY TIMELINE)
        val activityList = mutableListOf<RecentActivityItem>()

        // Recent attendance today
        for (att in todayAttendanceRecords) {
            val studentName = sectionStudents.firstOrNull { it.id == att.studentId }?.name ?: att.studentName
            val statusText = when (att.status) {
                AttendanceStatus.PRESENT -> "حاضر"
                AttendanceStatus.ABSENT -> "غائب"
                AttendanceStatus.LATE -> "متأخر"
                AttendanceStatus.EXCUSED -> "مستأذن"
            }
            val timeStr = if (att.createdAt > 0L) timeFormatter.format(Date(att.createdAt)) else att.checkInTime.ifBlank { "اليوم" }
            activityList.add(
                RecentActivityItem(
                    id = "att_${att.id.ifBlank { att.studentId }}",
                    title = "تسجيل حضور: $studentName",
                    description = "الحالة: $statusText • $timeStr",
                    timeFormatted = timeStr,
                    timestamp = att.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    type = "attendance",
                    badgeColorHex = when (att.status) {
                        AttendanceStatus.PRESENT -> 0xFF10B981
                        AttendanceStatus.ABSENT -> 0xFFEF4444
                        AttendanceStatus.LATE -> 0xFFF59E0B
                        AttendanceStatus.EXCUSED -> 0xFF38BDF8
                    }
                )
            )
        }

        // Recent recitations today
        for (rec in todayRecitations) {
            val studentName = sectionStudents.firstOrNull { it.id == rec.studentId }?.name ?: rec.studentName
            val typeTitle = if (rec.type == RecitationType.NEW_MEMORIZATION) "حفظ جديد" else "مراجعة"
            val timeStr = if (rec.createdAt > 0L) timeFormatter.format(Date(rec.createdAt)) else "اليوم"
            activityList.add(
                RecentActivityItem(
                    id = "rec_${rec.id}",
                    title = "$typeTitle: $studentName",
                    description = "سورة ${rec.effectiveSurahName} (${rec.fromAyah}–${rec.toAyah}) • درجة ${rec.score}%",
                    timeFormatted = timeStr,
                    timestamp = rec.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    type = if (rec.type == RecitationType.NEW_MEMORIZATION) "memorization" else "revision",
                    badgeColorHex = if (rec.type == RecitationType.NEW_MEMORIZATION) 0xFF10B981 else 0xFF818CF8
                )
            )
        }

        // Recent exam submissions today
        for (examSub in newExamResults) {
            val timeStr = if (examSub.submittedAt > 0L) timeFormatter.format(Date(examSub.submittedAt)) else "اليوم"
            activityList.add(
                RecentActivityItem(
                    id = "exam_sub_${examSub.examId}_${examSub.studentId}",
                    title = "تسليم اختبار: ${examSub.examTitle}",
                    description = "الطالب: ${examSub.studentName} • النتيجة: ${examSub.score}/${examSub.maxScore}",
                    timeFormatted = timeStr,
                    timestamp = examSub.submittedAt,
                    type = "exam",
                    badgeColorHex = 0xFF00E5FF
                )
            )
        }

        // Recent assignment submissions today
        for (assSub in submittedToday) {
            val timeStr = if (assSub.submittedAt > 0L) timeFormatter.format(Date(assSub.submittedAt)) else "اليوم"
            activityList.add(
                RecentActivityItem(
                    id = "ass_sub_${assSub.assignmentId}_${assSub.studentId}",
                    title = "تسليم واجب: ${assSub.assignmentTitle}",
                    description = "الطالب: ${assSub.studentName} • ${if (assSub.isLate) "تسليم متأخر" else "في الموعد"}",
                    timeFormatted = timeStr,
                    timestamp = assSub.submittedAt,
                    type = "assignment",
                    badgeColorHex = 0xFFF59E0B
                )
            )
        }

        val sortedActivities = activityList.sortedByDescending { it.timestamp }.take(10)

        val isAllCompleted = priorityTasksList.isEmpty() && sectionStudents.isNotEmpty()

        // Attendance Pulse counts
        val presentCount = recordedAttendanceList.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = recordedAttendanceList.count { it.status == AttendanceStatus.ABSENT }
        val lateCount = recordedAttendanceList.count { it.status == AttendanceStatus.LATE }
        val excusedCount = recordedAttendanceList.count { it.status == AttendanceStatus.EXCUSED }
        val absentStudentsList = recordedAttendanceList.filter { it.status == AttendanceStatus.ABSENT }

        // Deadlines Due Today (Assignments & Exams due today / within 24h)
        val deadlinesDueTodayList = mutableListOf<DeadlineDueTodayItem>()
        for (ass in sectionAssignments) {
            val isDueToday = isMatchingDate(ass.dueDate, 0L, todayStr) || ass.dueDate.contains(todayStr)
            if (isDueToday || ass.dueDate.isNotBlank()) {
                val assignedCount = if (ass.studentIds.isNotEmpty()) ass.studentIds.size else sectionStudents.size
                val subsCount = sectionSubmissions.count { it.assignmentId == ass.id && (it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED) }
                deadlinesDueTodayList.add(
                    DeadlineDueTodayItem(
                        id = ass.id,
                        title = ass.title,
                        type = "assignment",
                        subject = ass.subject.ifBlank { ass.assignmentType },
                        dueDateOrTime = ass.dueDate.ifBlank { "اليوم" },
                        targetClass = ass.classRoom.ifBlank { "الكل" },
                        totalSubmissions = subsCount,
                        expectedSubmissions = assignedCount,
                        isExpiringSoon = isDueToday
                    )
                )
            }
        }
        for (ex in sectionExams) {
            val isExamToday = isMatchingDate(ex.date, 0L, todayStr) || isMatchingDate(ex.startDate, 0L, todayStr)
            if (isExamToday) {
                val subsCount = sectionExamSubmissions.count { it.examId == ex.id }
                deadlinesDueTodayList.add(
                    DeadlineDueTodayItem(
                        id = ex.id,
                        title = ex.title,
                        type = "exam",
                        subject = ex.subject.ifBlank { "اختبار" },
                        dueDateOrTime = ex.date.ifBlank { ex.startDate },
                        targetClass = ex.classRoom.ifBlank { "الكل" },
                        totalSubmissions = subsCount,
                        expectedSubmissions = sectionStudents.size,
                        isExpiringSoon = true
                    )
                )
            }
        }

        // Scheduled Recitations Today (Quran Section queue)
        val scheduledRecitationsTodayList = if (isQuranSection) {
            sectionStudents.map { st ->
                val todayRec = todayRecitations.firstOrNull { it.studentId == st.id }
                val isDone = todayRec != null
                val targetType = if (todayRec?.type == RecitationType.NEW_MEMORIZATION) "حفظ جديد" else if (todayRec != null) "مراجعة" else "حفظ ومراجعة"
                val surahText = todayRec?.effectiveSurahName ?: "سورة مقررة"
                val planDesc = if (todayRec != null) "تم التسميع: ${todayRec.fromAyah}–${todayRec.toAyah}" else "مجدول للتسميع اليومي"
                ScheduledRecitationPlanItem(
                    studentId = st.id,
                    studentName = st.name,
                    currentSurah = surahText,
                    planTarget = planDesc,
                    targetType = targetType,
                    isCompletedToday = isDone,
                    lastScore = todayRec?.score ?: if (st.averageScore > 0) st.averageScore.toInt() else null
                )
            }
        } else emptyList()

        return TeacherDailyCommandCenterUiState(
            isLoading = false,
            isRefreshing = false,
            errorMessage = null,
            currentDate = todayStr,
            formattedArabicDate = formattedArabic,
            teacherName = teacherName,
            currentSection = section,
            totalStudentsCount = sectionStudents.size,
            attendanceRecordedCount = attendanceRecordedCount,
            attendanceSummaryText = attendanceSummaryText,
            memorizationRecordedCount = memorizationRecordedCount,
            memorizationSummaryText = memorizationSummaryText,
            revisionRecordedCount = revisionRecordedCount,
            revisionSummaryText = revisionSummaryText,
            examsNeedingGradingCount = examsNeedingGrading.size,
            examsSummaryText = examsSummaryText,
            assignmentsPendingCount = pendingAssignmentsList.size,
            assignmentsSummaryText = assignmentsSummaryText,
            unreadMessagesCount = unreadTotalMessages,
            messagesSummaryText = messagesSummaryText,
            presentStudentsCount = presentCount,
            absentStudentsCount = absentCount,
            lateStudentsCount = lateCount,
            excusedStudentsCount = excusedCount,
            absentStudentsList = absentStudentsList,
            deadlinesDueToday = deadlinesDueTodayList,
            scheduledRecitationsToday = scheduledRecitationsTodayList,
            priorityTasks = priorityTasksList,
            recordedAttendanceStudents = recordedAttendanceList,
            unrecordedAttendanceStudents = unrecordedAttendanceStudents,
            isAttendanceCompleted = unrecordedAttendanceStudents.isEmpty() && sectionStudents.isNotEmpty(),
            recordedMemorizationStudents = recordedMemorizationList,
            unrecordedMemorizationStudents = unrecordedMemorizationStudents,
            recordedRevisionStudents = recordedRevisionList,
            unrecordedRevisionStudents = unrecordedRevisionStudents,
            examsNeedingGrading = examsNeedingGrading,
            recentlyGradedExams = recentlyGradedExams,
            newExamResults = newExamResults,
            pendingAssignments = pendingAssignmentsList,
            submittedAssignments = submittedToday,
            unreadConversations = unreadConversationsList,
            smartFollowUpStudents = smartAlerts,
            recentActivities = sortedActivities,
            isAllWorkCompleted = isAllCompleted
        )
    }

    private data class Tuple1(
        val students: List<Student>,
        val attendance: List<AttendanceRecord>,
        val recitations: List<QuranRecitationRecord>,
        val exams: List<Exam>,
        val examSubmissions: List<ExamSubmission>
    )

    private data class Tuple2(
        val assignments: List<Assignment>,
        val submissions: List<Submission>,
        val section: EducationalSection
    )
}
