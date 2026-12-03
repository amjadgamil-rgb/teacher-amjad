package com.example.presentation.performance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class StudentPerformanceTrackerViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow(PerformanceStatusCategory.ALL)
    val selectedCategoryFilter: StateFlow<PerformanceStatusCategory> = _selectedCategoryFilter.asStateFlow()

    private val _selectedSortCriteria = MutableStateFlow(PerformanceSortCriteria.ATTENDANCE_RATE)
    val selectedSortCriteria: StateFlow<PerformanceSortCriteria> = _selectedSortCriteria.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(PerformanceDatePeriod.THIS_MONTH)
    val selectedPeriod: StateFlow<PerformanceDatePeriod> = _selectedPeriod.asStateFlow()

    private val _customStartDate = MutableStateFlow("")
    val customStartDate: StateFlow<String> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow("")
    val customEndDate: StateFlow<String> = _customEndDate.asStateFlow()

    private val _selectedStudentDetailId = MutableStateFlow<String?>(null)
    val selectedStudentDetailId: StateFlow<String?> = _selectedStudentDetailId.asStateFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    init {
        val cal = Calendar.getInstance()
        val todayStr = dateFormat.format(cal.time)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val startOfMonth = dateFormat.format(cal.time)
        _customStartDate.value = startOfMonth
        _customEndDate.value = todayStr
    }

    private val studentsFlow = repository.getStudents()
    private val classesFlow = repository.getClassRooms()
    private val attendanceFlow = repository.getAllAttendanceRecords()
    private val quranRecitationsFlow = repository.getQuranRecitations()
    private val examsFlow = repository.getExams()
    private val examSubmissionsFlow = repository.getAllExamSubmissions()
    private val assignmentsFlow = repository.getAssignments()
    private val submissionsFlow = repository.getAllSubmissions()
    private val announcementsFlow = repository.getAnnouncements()

    val currentSection: StateFlow<EducationalSection> = EducationalSectionManager.currentSection

    fun setSection(section: EducationalSection) {
        EducationalSectionManager.selectSection(section)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateCategoryFilter(category: PerformanceStatusCategory) {
        _selectedCategoryFilter.value = category
    }

    fun updateSortCriteria(criteria: PerformanceSortCriteria) {
        _selectedSortCriteria.value = criteria
    }

    fun updatePeriod(period: PerformanceDatePeriod) {
        _selectedPeriod.value = period
    }

    fun updateCustomDateRange(start: String, end: String) {
        _customStartDate.value = start
        _customEndDate.value = end
    }

    fun selectStudentForDetail(studentId: String?) {
        _selectedStudentDetailId.value = studentId
    }

    // Date range helper
    private fun getDateRangeBounds(period: PerformanceDatePeriod, customStart: String, customEnd: String): Pair<String, String> {
        val cal = Calendar.getInstance()
        return when (period) {
            PerformanceDatePeriod.TODAY -> {
                val today = dateFormat.format(cal.time)
                Pair(today, today)
            }
            PerformanceDatePeriod.THIS_WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                val start = dateFormat.format(cal.time)
                cal.add(Calendar.DAY_OF_WEEK, 6)
                val end = dateFormat.format(cal.time)
                Pair(start, end)
            }
            PerformanceDatePeriod.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = dateFormat.format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val end = dateFormat.format(cal.time)
                Pair(start, end)
            }
            PerformanceDatePeriod.LAST_MONTH -> {
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = dateFormat.format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val end = dateFormat.format(cal.time)
                Pair(start, end)
            }
            PerformanceDatePeriod.LAST_30_DAYS -> {
                val end = dateFormat.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -30)
                val start = dateFormat.format(cal.time)
                Pair(start, end)
            }
            PerformanceDatePeriod.CUSTOM -> {
                val s = customStart.ifBlank { "2020-01-01" }
                val e = customEnd.ifBlank { "2030-12-31" }
                Pair(s, e)
            }
        }
    }

    private fun isDateInRange(dateStr: String?, timestamp: Long, startDate: String, endDate: String): Boolean {
        if (!dateStr.isNullOrBlank()) {
            val normalized = dateStr.trim().take(10)
            if (normalized.length == 10 && normalized >= startDate && normalized <= endDate) {
                return true
            }
        }
        if (timestamp > 0L) {
            val formatted = dateFormat.format(Date(timestamp))
            return formatted >= startDate && formatted <= endDate
        }
        return false
    }

    // Dashboard Overview State
    val dashboardUiState: StateFlow<StudentPerformanceDashboardUiState> = combine(
        combine(
            studentsFlow,
            attendanceFlow,
            quranRecitationsFlow,
            examsFlow,
            examSubmissionsFlow
        ) { s, a, q, e, es -> DataTuple1(s, a, q, e, es) },
        combine(
            assignmentsFlow,
            submissionsFlow,
            announcementsFlow,
            currentSection,
            _searchQuery
        ) { ass, sub, ann, sec, query -> DataTuple2(ass, sub, ann, sec, query) },
        combine(
            _selectedCategoryFilter,
            _selectedSortCriteria,
            _selectedPeriod,
            _customStartDate,
            _customEndDate
        ) { cat, sort, period, start, end -> DataTuple3(cat, sort, period, start, end) }
    ) { tuple1, tuple2, tuple3 ->
        val (startDate, endDate) = getDateRangeBounds(tuple3.period, tuple3.customStart, tuple3.customEnd)

        // 1. Filter students strictly by selected educational section
        val sectionStudents = tuple1.students.filter { student ->
            when (tuple2.section) {
                EducationalSection.QURAN -> student.isQuranStudent
                EducationalSection.SCHOOL -> student.isSchoolStudent
            }
        }

        // 2. Filter records within date range
        val periodAttendance = tuple1.attendance.filter { isDateInRange(it.date, it.createdAt, startDate, endDate) }
        val periodRecitations = tuple1.recitations.filter { isDateInRange(it.date, it.createdAt, startDate, endDate) }
        val periodExamSubmissions = tuple1.examSubmissions.filter { isDateInRange(null, it.submittedAt, startDate, endDate) }
        val periodAssignments = tuple2.assignments.filter { isDateInRange(it.dueDate, it.createdAt, startDate, endDate) }
        val periodSubmissions = tuple2.submissions.filter { isDateInRange(null, it.submittedAt, startDate, endDate) }

        // 3. Compute per-student statistics
        val overviewList = sectionStudents.map { student ->
            // Attendance
            val studentAtt = periodAttendance.filter { it.studentId == student.id }
            val presentCount = studentAtt.count { it.status == AttendanceStatus.PRESENT }
            val totalAtt = studentAtt.size
            val attendanceRate = if (totalAtt > 0) (presentCount.toDouble() / totalAtt.toDouble()) * 100.0 else null

            // Memorization & Revision
            val studentRec = periodRecitations.filter { it.studentId == student.id }
            val memorizations = studentRec.filter { it.type == RecitationType.NEW_MEMORIZATION }.sortedByDescending { it.date.ifBlank { it.createdAt.toString() } }
            val revisions = studentRec.filter { it.type != RecitationType.NEW_MEMORIZATION }.sortedByDescending { it.date.ifBlank { it.createdAt.toString() } }
            
            val lastMem = memorizations.firstOrNull()
            val lastRev = revisions.firstOrNull()

            val lastMemText = lastMem?.let { "سورة ${it.effectiveSurahName} (${it.fromAyah}–${it.toAyah})" }
            val lastRevText = lastRev?.let { "سورة ${it.effectiveSurahName} (${it.fromAyah}–${it.toAyah})" }

            // Exams
            val studentExams = periodExamSubmissions.filter { it.studentId == student.id && it.status == ExamSubmissionStatus.COMPLETED }
            val examAvg = if (studentExams.isNotEmpty()) {
                studentExams.map { it.percentage }.average()
            } else null

            // Assignments
            val targetAssignments = periodAssignments.filter { ass ->
                ass.studentIds.isEmpty() || ass.studentIds.contains(student.id) ||
                (ass.classId.isNotBlank() && ass.classId == student.classId) ||
                (ass.classRoom.isNotBlank() && ass.classRoom == student.classRoom)
            }
            val studentSubs = periodSubmissions.filter { sub -> sub.studentId == student.id && (sub.status == SubmissionStatus.SUBMITTED || sub.status == SubmissionStatus.GRADED || sub.status == SubmissionStatus.LATE) }
            val subCount = studentSubs.size
            val expectedAssCount = targetAssignments.size
            val assRate = if (expectedAssCount > 0) {
                ((subCount.toDouble() / expectedAssCount.toDouble()) * 100.0).coerceAtMost(100.0)
            } else if (subCount > 0) 100.0 else null

            // Check if there is actual data
            val hasData = totalAtt > 0 || studentRec.isNotEmpty() || studentExams.isNotEmpty() || subCount > 0

            // Overall Performance Score Calculation
            val scoreComponents = mutableListOf<Double>()
            attendanceRate?.let { scoreComponents.add(it) }
            examAvg?.let { scoreComponents.add(it) }
            assRate?.let { scoreComponents.add(it) }
            if (studentRec.isNotEmpty()) {
                val recScores = studentRec.map { it.score.toDouble() }
                if (recScores.isNotEmpty()) scoreComponents.add(recScores.average())
            }

            val overallScore = if (scoreComponents.isNotEmpty()) scoreComponents.average() else null
            val category = PerformanceStatusCategory.fromScore(overallScore)

            StudentPerformanceOverview(
                student = student,
                attendancePresent = presentCount,
                attendanceTotal = totalAtt,
                attendanceRate = attendanceRate,
                memorizationCount = memorizations.size,
                lastMemorizationText = lastMemText,
                lastMemorizationDate = lastMem?.date,
                revisionCount = revisions.size,
                lastRevisionText = lastRevText,
                lastRevisionDate = lastRev?.date,
                completedExamsCount = studentExams.size,
                examAverageScore = examAvg,
                submittedAssignmentsCount = subCount,
                totalAssignmentsCount = expectedAssCount,
                assignmentCompletionRate = assRate,
                performanceCategory = category,
                overallScore = overallScore,
                hasData = hasData
            )
        }

        // 4. Filter by query
        val trimmedQuery = tuple2.query.trim()
        val queryFiltered = if (trimmedQuery.isBlank()) overviewList else {
            overviewList.filter {
                it.student.name.contains(trimmedQuery, ignoreCase = true) ||
                it.student.studentNumber.contains(trimmedQuery, ignoreCase = true) ||
                it.student.classRoom.contains(trimmedQuery, ignoreCase = true)
            }
        }

        // 5. Filter by category
        val categoryFiltered = if (tuple3.categoryFilter == PerformanceStatusCategory.ALL) queryFiltered else {
            queryFiltered.filter { it.performanceCategory == tuple3.categoryFilter }
        }

        // 6. Sort by chosen criteria
        val sortedList = when (tuple3.sortCriteria) {
            PerformanceSortCriteria.ATTENDANCE_RATE -> categoryFiltered.sortedByDescending { it.attendanceRate ?: -1.0 }
            PerformanceSortCriteria.EXAM_AVERAGE -> categoryFiltered.sortedByDescending { it.examAverageScore ?: -1.0 }
            PerformanceSortCriteria.ASSIGNMENT_COMPLETION -> categoryFiltered.sortedByDescending { it.assignmentCompletionRate ?: -1.0 }
            PerformanceSortCriteria.MEMORIZATION_COUNT -> categoryFiltered.sortedByDescending { it.memorizationCount }
            PerformanceSortCriteria.REVISION_COUNT -> categoryFiltered.sortedByDescending { it.revisionCount }
        }.mapIndexed { index, item -> item.copy(rank = index + 1) }

        val excellent = overviewList.count { it.performanceCategory == PerformanceStatusCategory.EXCELLENT }
        val good = overviewList.count { it.performanceCategory == PerformanceStatusCategory.GOOD }
        val needsFollowUp = overviewList.count { it.performanceCategory == PerformanceStatusCategory.NEEDS_FOLLOW_UP }

        StudentPerformanceDashboardUiState(
            isLoading = false,
            errorMessage = null,
            searchQuery = tuple2.query,
            selectedCategoryFilter = tuple3.categoryFilter,
            selectedSortCriteria = tuple3.sortCriteria,
            selectedPeriod = tuple3.period,
            customStartDate = tuple3.customStart,
            customEndDate = tuple3.customEnd,
            studentsOverviewList = sortedList,
            totalStudentsCount = sectionStudents.size,
            excellentCount = excellent,
            goodCount = good,
            needsFollowUpCount = needsFollowUp
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StudentPerformanceDashboardUiState(isLoading = true)
    )

    // Detailed Student Performance State Flow
    fun getStudentDetailedState(studentId: String): StateFlow<StudentDetailedPerformanceState> {
        return combine(
            studentsFlow,
            classesFlow,
            attendanceFlow,
            quranRecitationsFlow,
            examsFlow,
            examSubmissionsFlow,
            assignmentsFlow,
            submissionsFlow,
            announcementsFlow,
            _selectedPeriod,
            _customStartDate,
            _customEndDate
        ) { args ->
            val students = args[0] as List<Student>
            val classes = args[1] as List<ClassRoom>
            val attendance = args[2] as List<AttendanceRecord>
            val recitations = args[3] as List<QuranRecitationRecord>
            val exams = args[4] as List<Exam>
            val examSubmissions = args[5] as List<ExamSubmission>
            val assignments = args[6] as List<Assignment>
            val submissions = args[7] as List<Submission>
            val announcements = args[8] as List<Announcement>
            val period = args[9] as PerformanceDatePeriod
            val customStart = args[10] as String
            val customEnd = args[11] as String

            val student = students.find { it.id == studentId }
            val className = classes.find { it.id == student?.classId || it.id == student?.classRoom }?.name
                ?: student?.classRoom?.ifBlank { "غير محدد" } ?: "غير محدد"

            val (startDate, endDate) = getDateRangeBounds(period, customStart, customEnd)

            if (student == null) {
                StudentDetailedPerformanceState(
                    isLoading = false,
                    errorMessage = "لم يتم العثور على بيانات الطالب",
                    selectedPeriod = period,
                    customStartDate = customStart,
                    customEndDate = customEnd
                )
            } else {
                // 1. Attendance (Strict section separation)
                val studentAttendance = attendance.filter {
                    it.studentId == studentId &&
                    (if (student.isQuranStudent) {
                        it.isQuranAttendance || it.studentType.equals("quran", ignoreCase = true) || it.classRoomId.contains("حلقة") || it.classId.contains("حلقة")
                    } else {
                        !it.isQuranAttendance && !it.studentType.equals("quran", ignoreCase = true)
                    }) &&
                    isDateInRange(it.date, it.createdAt, startDate, endDate)
                }.sortedByDescending { it.date.ifBlank { it.createdAt.toString() } }

                val present = studentAttendance.count { it.status == AttendanceStatus.PRESENT }
                val absent = studentAttendance.count { it.status == AttendanceStatus.ABSENT }
                val excused = studentAttendance.count { it.status == AttendanceStatus.EXCUSED }
                val late = studentAttendance.count { it.status == AttendanceStatus.LATE }
                val totalAtt = present + absent + excused + late
                val attRate = if (totalAtt > 0) (present.toDouble() / (present + absent + excused).coerceAtLeast(1).toDouble()) * 100.0 else null

                // 2. Quran Memorization & Revision (Only for Quran section)
                val studentRec = if (student.isQuranStudent) {
                    recitations.filter {
                        it.studentId == studentId && isDateInRange(it.date, it.createdAt, startDate, endDate)
                    }.sortedByDescending { it.date.ifBlank { it.createdAt.toString() } }
                } else emptyList()

                val memorizations = studentRec.filter { it.type == RecitationType.NEW_MEMORIZATION }
                // Prompt Rule: If revision is "لا يوجد", it is NOT considered a revision session
                val revisions = studentRec.filter {
                    it.type != RecitationType.NEW_MEMORIZATION &&
                    !it.surahName.contains("لا يوجد") &&
                    !it.effectiveSurahName.contains("لا يوجد") &&
                    !it.notes.contains("لا يوجد")
                }
                val lastMem = memorizations.firstOrNull()
                val lastRev = revisions.firstOrNull()

                // 3. Exams (Strict Section Separation)
                val studentExams = examSubmissions.filter {
                    val examInfo = exams.find { ex -> ex.id == it.examId }
                    val matchesSection = if (student.isQuranStudent) {
                        (examInfo?.isQuranExam == true) || (examInfo?.classRoom?.contains("حلقة") == true)
                    } else {
                        (examInfo?.isSchoolExam == true) || (examInfo?.classRoom?.contains("حلقة") == false)
                    }
                    it.studentId == studentId && it.status == ExamSubmissionStatus.COMPLETED &&
                    matchesSection && isDateInRange(null, it.submittedAt, startDate, endDate)
                }.sortedByDescending { it.submittedAt }

                val examAvg = if (studentExams.isNotEmpty()) studentExams.map { it.percentage }.average() else null
                val highestExam = if (studentExams.isNotEmpty()) studentExams.maxOfOrNull { it.percentage } else null
                val lowestExam = if (studentExams.isNotEmpty()) studentExams.minOfOrNull { it.percentage } else null
                val passedExams = studentExams.count { it.percentage >= 60.0 }

                // 4. Assignments (Strict Section Separation)
                val studentSubs = submissions.filter {
                    val assInfo = assignments.find { ass -> ass.id == it.assignmentId }
                    val matchesSection = if (student.isQuranStudent) {
                        (assInfo?.isQuranAssignment == true) || (assInfo?.classRoom?.contains("حلقة") == true)
                    } else {
                        (assInfo?.isSchoolAssignment == true) || (assInfo?.classRoom?.contains("حلقة") == false)
                    }
                    it.studentId == studentId && matchesSection && isDateInRange(null, it.submittedAt, startDate, endDate)
                }.sortedByDescending { it.submittedAt }

                val targetAssignments = assignments.filter { ass ->
                    val matchesSection = if (student.isQuranStudent) {
                        ass.isQuranAssignment || ass.classRoom.contains("حلقة") || ass.sectionId == "quran" || ass.sectionId.isBlank()
                    } else {
                        ass.isSchoolAssignment || (!ass.classRoom.contains("حلقة") && ass.sectionId != "quran")
                    }
                    val matchesStudent = ass.studentIds.isEmpty() || ass.studentIds.contains(studentId) ||
                        (ass.classId.isNotBlank() && ass.classId == student.classId) ||
                        (ass.classRoom.isNotBlank() && ass.classRoom == student.classRoom)
                    matchesSection && matchesStudent && isDateInRange(ass.dueDate, ass.createdAt, startDate, endDate)
                }

                val submittedCount = studentSubs.count { it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED }
                val lateCount = studentSubs.count { it.status == SubmissionStatus.LATE || it.isLate }
                val totalAssTarget = targetAssignments.size.coerceAtLeast(submittedCount + lateCount)
                val unsubmittedCount = (totalAssTarget - (submittedCount + lateCount)).coerceAtLeast(0)
                val assRate = if (totalAssTarget > 0) (((submittedCount + lateCount).toDouble() / totalAssTarget.toDouble()) * 100.0).coerceAtMost(100.0) else null

                // 5. Announcements interaction
                val targetedAnnouncements = announcements.filter { ann ->
                    val matchesSection = (student.isQuranStudent && ann.isQuranAnnouncement) ||
                                         (student.isSchoolStudent && ann.isSchoolAnnouncement)
                    val matchesTarget = ann.targetType == AnnouncementTargetType.ALL_STUDENTS ||
                                        (ann.targetType == AnnouncementTargetType.SPECIFIC_STUDENT && ann.targetStudents.contains(studentId)) ||
                                        (ann.targetType == AnnouncementTargetType.SPECIFIC_CLASS && (ann.classId == student.classId || ann.classId == student.classRoom))
                    matchesSection && matchesTarget && isDateInRange(ann.date, ann.createdAt, startDate, endDate)
                }
                val readAnnouncements = targetedAnnouncements.count { it.readByStudentIds.contains(studentId) }
                val unreadAnnouncements = (targetedAnnouncements.size - readAnnouncements).coerceAtLeast(0)

                // 6. Overall Performance Assessment
                val hasSufficientData = totalAtt > 0 || studentRec.isNotEmpty() || studentExams.isNotEmpty() || studentSubs.isNotEmpty()

                val scoreComponents = mutableListOf<Double>()
                attRate?.let { scoreComponents.add(it) }
                examAvg?.let { scoreComponents.add(it) }
                assRate?.let { scoreComponents.add(it) }
                if (studentRec.isNotEmpty()) {
                    scoreComponents.add(studentRec.map { it.score.toDouble() }.average())
                }

                val overallScore = if (scoreComponents.isNotEmpty()) scoreComponents.average() else null
                val overallCategory = PerformanceStatusCategory.fromScore(overallScore)
                val overallDesc = when (overallCategory) {
                    PerformanceStatusCategory.EXCELLENT -> "أداء استثنائي متوازن ومثالي في الحضور والتحصيل الأكاديمي."
                    PerformanceStatusCategory.GOOD -> "مستوى جيد مع استمرارية منتظمة، يمكن تحسين بعض الجوانب للحصول على الامتياز."
                    PerformanceStatusCategory.NEEDS_FOLLOW_UP -> "يحتاج إلى خطة متابعة ودعم لتعزيز الحضور والمشاركة الدورية."
                    PerformanceStatusCategory.ALL -> ""
                }

                // 7. Timeline Activities (Sorted chronologically descending)
                val activities = mutableListOf<StudentActivityItem>()

                studentRec.forEach { rec ->
                    val actType = if (rec.type == RecitationType.NEW_MEMORIZATION) StudentActivityType.MEMORIZATION else StudentActivityType.REVISION
                    activities.add(
                        StudentActivityItem(
                            id = "rec_${rec.id}",
                            type = actType,
                            title = "${actType.displayName}: سورة ${rec.effectiveSurahName}",
                            subtitle = "الآيات (${rec.fromAyah} – ${rec.toAyah}) • التقييم: ${rec.performanceLevel.displayName}",
                            date = rec.date.ifBlank { dateFormat.format(Date(rec.createdAt.coerceAtLeast(1L))) },
                            timestamp = rec.createdAt,
                            scoreText = "${rec.score}%",
                            tag = rec.performanceLevel.displayName
                        )
                    )
                }

                studentExams.forEach { ex ->
                    val examInfo = exams.find { it.id == ex.examId }
                    activities.add(
                        StudentActivityItem(
                            id = "exam_${ex.id}",
                            type = StudentActivityType.EXAM,
                            title = "اختبار: ${ex.examTitle.ifBlank { examInfo?.title ?: "اختبار أكاديمي" }}",
                            subtitle = "الدرجة: ${ex.score}/${ex.maxScore} (${String.format(Locale.US, "%.1f", ex.percentage)}%)",
                            date = if (ex.submittedAt > 0L) dateFormat.format(Date(ex.submittedAt)) else "",
                            timestamp = ex.submittedAt,
                            scoreText = "${String.format(Locale.US, "%.1f", ex.percentage)}%",
                            tag = if (ex.percentage >= 60.0) "ناجح" else "راسب"
                        )
                    )
                }

                studentSubs.forEach { sub ->
                    val assInfo = assignments.find { it.id == sub.assignmentId }
                    activities.add(
                        StudentActivityItem(
                            id = "sub_${sub.id}",
                            type = StudentActivityType.ASSIGNMENT,
                            title = "تسليم واجب: ${assInfo?.title ?: "واجب مدرسي"}",
                            subtitle = if (sub.isLate) "تم التسليم متأخراً" else "تم التسليم بنجاح",
                            date = if (sub.submittedAt > 0L) dateFormat.format(Date(sub.submittedAt)) else "",
                            timestamp = sub.submittedAt,
                            scoreText = sub.score?.let { "$it درجات" },
                            tag = if (sub.isLate) "متأخر" else "مكتمل"
                        )
                    )
                }

                studentAttendance.take(5).forEach { att ->
                    val statusText = when (att.status) {
                        AttendanceStatus.PRESENT -> "🟢 حاضر"
                        AttendanceStatus.ABSENT -> "🔴 غائب"
                        AttendanceStatus.EXCUSED -> "🟡 مستأذن"
                        AttendanceStatus.LATE -> "🟠 متأخر"
                    }
                    activities.add(
                        StudentActivityItem(
                            id = "att_${att.id}",
                            type = StudentActivityType.ATTENDANCE,
                            title = "حالة الحضور: $statusText",
                            subtitle = att.note.ifBlank { att.notes.ifBlank { "سجل يومي" } },
                            date = att.date,
                            timestamp = att.createdAt,
                            scoreText = null,
                            tag = statusText
                        )
                    )
                }

                val sortedActivities = activities.sortedByDescending { it.timestamp.coerceAtLeast(parseDateToMillis(it.date)) }

                // 8. Trend Points
                val trendPoints = mutableListOf<PerformanceTrendPoint>()
                studentAttendance.take(7).reversed().forEach { att ->
                    trendPoints.add(
                        PerformanceTrendPoint(
                            date = att.date,
                            label = att.date.takeLast(5),
                            score = if (att.status == AttendanceStatus.PRESENT) 100.0 else if (att.status == AttendanceStatus.EXCUSED) 50.0 else 0.0,
                            typeName = "حضور"
                        )
                    )
                }
                studentExams.take(7).reversed().forEach { ex ->
                    val d = if (ex.submittedAt > 0L) dateFormat.format(Date(ex.submittedAt)) else ""
                    trendPoints.add(
                        PerformanceTrendPoint(
                            date = d,
                            label = d.takeLast(5),
                            score = ex.percentage,
                            typeName = "اختبار"
                        )
                    )
                }

                // 9. Strengths and Needs Analysis
                val dynamicStrengths = mutableListOf<String>()
                val dynamicNeeds = mutableListOf<String>()

                if (attRate != null && attRate >= 85.0 && present >= 1) {
                    dynamicStrengths.add("🏆 حضور منتظم ومواظبة ممتازة (${attRate.toInt()}%)")
                } else if (attRate != null && attRate < 75.0 && absent > 0) {
                    dynamicNeeds.add("⚠️ متابعة نسبة الغياب والالتزام بالحضور (${absent} أيام غياب)")
                }

                if (memorizations.isNotEmpty()) {
                    val avgMemScore = memorizations.map { it.score }.average()
                    if (avgMemScore >= 85.0) {
                        dynamicStrengths.add("📖 إتقان ممتاز في جلسات الحفظ الجديد (${memorizations.size} جلسات)")
                    } else if (avgMemScore < 75.0) {
                        dynamicNeeds.add("🎯 التركيز على إتقان الآيات ومخارج الحروف في الحفظ الجديد")
                    }
                }

                if (revisions.isNotEmpty()) {
                    val avgRevScore = revisions.map { it.score }.average()
                    if (avgRevScore >= 85.0) {
                        dynamicStrengths.add("🔄 إتقان ومواظبة في جلسات مراجعة وتثبيت القرآن")
                    } else if (avgRevScore < 75.0) {
                        dynamicNeeds.add("🎯 تكثيف جلسات المراجعة وتثبيت المحفوظ السابق")
                    }
                } else if (student.isQuranStudent && memorizations.isNotEmpty()) {
                    dynamicNeeds.add("🎯 تعزيز خطة المراجعة وتثبيت ما تم حفظه")
                }

                if (studentExams.isNotEmpty() && examAvg != null) {
                    if (examAvg >= 85.0) {
                        dynamicStrengths.add("📝 نتائج مميزة وتفوق في الاختبارات (${examAvg.toInt()}%)")
                    } else if (examAvg < 70.0) {
                        dynamicNeeds.add("🎯 مراجعة موضوعات الاختبارات لرفع مستوى التحصيل الأكاديمي")
                    }
                }

                if (assRate != null) {
                    if (assRate >= 85.0 && submittedCount > 0) {
                        dynamicStrengths.add("📚 التزام منتظم بتسليم الواجبات في موعدها")
                    } else if (assRate < 75.0 && unsubmittedCount > 0) {
                        dynamicNeeds.add("🎯 الاهتمام بتسليم الواجبات المتبقية (${unsubmittedCount} واجب متبقي)")
                    }
                }

                if (dynamicStrengths.isEmpty()) {
                    dynamicStrengths.add("يواصل الطالب بناء مستواه التعليمي خلال الفترة المحددة")
                }
                if (dynamicNeeds.isEmpty()) {
                    dynamicNeeds.add("مستوى الطالب مستقر ولا توجد مؤشرات ضعف تستدعي المتابعة حالياً")
                }

                // 10. Detailed Exam & Assignment records
                val examsDetailsList = studentExams.map { ex ->
                    val examInfo = exams.find { it.id == ex.examId }
                    val title = ex.examTitle.ifBlank { examInfo?.title ?: "اختبار أكاديمي" }
                    val subject = examInfo?.subject?.ifBlank { if (student.isQuranStudent) "القرآن الكريم" else "المادة الدراسية" } ?: "القرآن الكريم"
                    val d = if (ex.submittedAt > 0L) dateFormat.format(Date(ex.submittedAt)) else ""
                    StudentExamItemDetail(
                        submissionId = ex.id,
                        examId = ex.examId,
                        title = title,
                        subject = subject,
                        date = d,
                        score = ex.score,
                        maxScore = ex.maxScore,
                        percentage = ex.percentage,
                        isPassed = ex.percentage >= 60.0
                    )
                }

                val assignmentsDetailsList = targetAssignments.map { ass ->
                    val sub = studentSubs.find { it.assignmentId == ass.id }
                    val d = ass.dueDate.ifBlank { ass.startDate.ifBlank { if (ass.createdAt > 0L) dateFormat.format(Date(ass.createdAt)) else "" } }
                    val isCompleted = sub != null && (sub.status == SubmissionStatus.SUBMITTED || sub.status == SubmissionStatus.GRADED)
                    val isLate = sub?.isLate == true || sub?.status == SubmissionStatus.LATE
                    StudentAssignmentItemDetail(
                        assignmentId = ass.id,
                        submissionId = sub?.id,
                        title = ass.title.ifBlank { "واجب تعليمي" },
                        subject = ass.subject.ifBlank { if (student.isQuranStudent) "القرآن الكريم" else "المادة الدراسية" },
                        date = d,
                        isCompleted = isCompleted,
                        isLate = isLate,
                        score = sub?.score,
                        maxScore = ass.maxScore
                    )
                }

                StudentDetailedPerformanceState(
                    student = student,
                    className = className,
                    selectedPeriod = period,
                    customStartDate = customStart,
                    customEndDate = customEnd,
                    isLoading = false,
                    attendanceRecords = studentAttendance,
                    presentCount = present,
                    absentCount = absent,
                    excusedCount = excused,
                    lateCount = late,
                    attendanceRate = attRate,
                    hasAttendanceData = totalAtt > 0,
                    memorizationRecords = memorizations,
                    memorizationCount = memorizations.size,
                    lastMemorization = lastMem,
                    hasMemorizationData = memorizations.isNotEmpty(),
                    revisionRecords = revisions,
                    revisionCount = revisions.size,
                    lastRevision = lastRev,
                    hasRevisionData = revisions.isNotEmpty(),
                    completedExams = studentExams,
                    examAvgScore = examAvg,
                    highestExamScore = highestExam,
                    lowestExamScore = lowestExam,
                    passedExamsCount = passedExams,
                    hasExamData = studentExams.isNotEmpty(),
                    submittedAssignments = submittedCount,
                    unsubmittedAssignments = unsubmittedCount,
                    lateAssignments = lateCount,
                    totalAssignmentsForStudent = totalAssTarget,
                    assignmentCompletionRate = assRate,
                    studentSubmissions = studentSubs,
                    hasAssignmentData = totalAssTarget > 0 || studentSubs.isNotEmpty(),
                    announcementsTargetedCount = targetedAnnouncements.size,
                    announcementsReadCount = readAnnouncements,
                    announcementsUnreadCount = unreadAnnouncements,
                    hasAnnouncementData = targetedAnnouncements.isNotEmpty(),
                    overallCategory = overallCategory,
                    overallScore = overallScore,
                    overallDescription = overallDesc,
                    hasSufficientData = hasSufficientData,
                    timelineActivities = sortedActivities,
                    performanceTrendPoints = trendPoints,
                    strengths = dynamicStrengths,
                    needsImprovement = dynamicNeeds,
                    examsDetails = examsDetailsList,
                    assignmentsDetails = assignmentsDetailsList
                )
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StudentDetailedPerformanceState(isLoading = true)
        )
    }

    private fun parseDateToMillis(dateStr: String): Long {
        return try {
            if (dateStr.isBlank()) 0L else dateFormat.parse(dateStr)?.time ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
}

private data class DataTuple1(
    val students: List<Student>,
    val attendance: List<AttendanceRecord>,
    val recitations: List<QuranRecitationRecord>,
    val exams: List<Exam>,
    val examSubmissions: List<ExamSubmission>
)

private data class DataTuple2(
    val assignments: List<Assignment>,
    val submissions: List<Submission>,
    val announcements: List<Announcement>,
    val section: EducationalSection,
    val query: String
)

private data class DataTuple3(
    val categoryFilter: PerformanceStatusCategory,
    val sortCriteria: PerformanceSortCriteria,
    val period: PerformanceDatePeriod,
    val customStart: String,
    val customEnd: String
)
