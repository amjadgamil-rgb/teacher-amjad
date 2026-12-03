package com.example.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.August2026DataManager
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class TeacherAnalyticsViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _selectedClassId = MutableStateFlow<String?>(null)
    private val _selectedPeriod = MutableStateFlow(DatePeriod.THIS_MONTH)
    private val _customStartDate = MutableStateFlow("")
    private val _customEndDate = MutableStateFlow("")
    private val _searchQuery = MutableStateFlow("")
    private val _selectedStudentId = MutableStateFlow<String?>(null)
    private val _isRefreshing = MutableStateFlow(false)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("MM/dd", Locale("ar"))
    private val arabicDayFormat = SimpleDateFormat("EEEE", Locale("ar"))

    init {
        val cal = Calendar.getInstance()
        val todayStr = dateFormat.format(cal.time)
        cal.add(Calendar.DAY_OF_MONTH, -30)
        val monthAgoStr = dateFormat.format(cal.time)
        _customStartDate.value = monthAgoStr
        _customEndDate.value = todayStr
    }

    private val sectionFlow = EducationalSectionManager.currentSection
    private val studentsFlow = repository.getStudents()
    private val classesFlow = repository.getClassRooms()
    private val attendanceFlow = repository.getAllAttendanceRecords()
    private val recitationsFlow = repository.getQuranRecitations()
    private val examsFlow = repository.getExams()
    private val examSubmissionsFlow = repository.getAllExamSubmissions()
    private val assignmentsFlow = repository.getAssignments()
    private val submissionsFlow = repository.getAllSubmissions()

    private val filterFlow = combine(
        combine(_selectedClassId, _selectedPeriod) { c, p -> Pair(c, p) },
        combine(_customStartDate, _customEndDate) { s, e -> Pair(s, e) },
        combine(_searchQuery, _selectedStudentId, _isRefreshing) { q, stId, r -> Triple(q, stId, r) }
    ) { (classId, period), (cStart, cEnd), (query, stId, refreshing) ->
        FilterBundle(classId, period, cStart, cEnd, query, stId, refreshing)
    }

    val uiState: StateFlow<TeacherAnalyticsUiState> = combine(
        sectionFlow,
        filterFlow,
        combine(studentsFlow, classesFlow) { s, c -> Pair(s, c) },
        combine(attendanceFlow, recitationsFlow) { a, r -> Pair(a, r) },
        combine(examsFlow, examSubmissionsFlow, assignmentsFlow, submissionsFlow) { e, es, ass, sub ->
            DataBundle(e, es, ass, sub)
        }
    ) { section, filter, (students, classes), (rawAttendance, rawRecitations), dataBundle ->

        val (startDate, endDate, prevStartDate, prevEndDate) = calculateDateRanges(
            filter.period,
            filter.customStartDate,
            filter.customEndDate
        )

        // 1. SECTION DATA SEPARATION & STUDENTS
        val sectionStudents: List<Student> = when (section) {
            EducationalSection.QURAN -> {
                // Ensure strictly the canonical 7 Quran students are present, without old test students
                val existingQuran = students.filter {
                    it.isQuranStudent &&
                    !it.name.contains("توفيق", ignoreCase = true) &&
                    !it.name.contains("علي", ignoreCase = true)
                }
                val canonicalQuran = August2026DataManager.quranStudentsList.map { (id, name) ->
                    Student(
                        id = id,
                        name = name,
                        studentType = "quran",
                        classRoom = August2026DataManager.CLASS_NAME,
                        classId = August2026DataManager.CLASS_ID
                    )
                }
                (existingQuran + canonicalQuran).distinctBy { it.id }
            }
            EducationalSection.SCHOOL -> {
                students.filter { it.isSchoolStudent }
            }
        }

        val targetStudents = if (filter.selectedStudentId != null) {
            sectionStudents.filter { it.id == filter.selectedStudentId }
        } else if (filter.classId != null) {
            sectionStudents.filter { it.classId == filter.classId || it.classRoom == filter.classId }
        } else {
            sectionStudents
        }
        val targetStudentIds = targetStudents.map { it.id }.toSet()

        // 2. MERGE HISTORICAL AUGUST 2026 DATA STRICTLY FOR QURAN CIRCLE
        val (allAttendance, allRecitations) = if (section == EducationalSection.QURAN) {
            val augustAtt = August2026DataManager.toAttendanceRecords()
            val augustRec = August2026DataManager.toQuranRecitationRecords()
            val mergedAtt = (rawAttendance.filter { it.isQuranAttendance } + augustAtt)
                .distinctBy { "${it.studentId}_${it.date}" }
            val mergedRec = (rawRecitations + augustRec)
                .distinctBy { it.id.ifBlank { "${it.studentId}_${it.date}_${it.type}" } }
            Pair(mergedAtt, mergedRec)
        } else {
            // Strictly school attendance, no recitation records
            Pair(rawAttendance.filter { !it.isQuranAttendance }, emptyList<QuranRecitationRecord>())
        }

        // 3. EXAMS & ASSIGNMENTS SEPARATION
        val sectionExams = if (section == EducationalSection.QURAN) {
            dataBundle.exams.filter { it.isQuranExam }
        } else {
            dataBundle.exams.filter { it.isSchoolExam }
        }

        val sectionAssignments = if (section == EducationalSection.QURAN) {
            dataBundle.assignments.filter { it.isQuranAssignment }
        } else {
            dataBundle.assignments.filter { it.isSchoolAssignment }
        }

        // 4. PERIOD FILTERING
        val periodAttendance = allAttendance.filter { rec ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(rec.studentId)) &&
            (filter.classId == null || rec.classRoomId == filter.classId) &&
            isDateInRange(rec.date, startDate, endDate)
        }
        val prevAttendance = allAttendance.filter { rec ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(rec.studentId)) &&
            (filter.classId == null || rec.classRoomId == filter.classId) &&
            isDateInRange(rec.date, prevStartDate, prevEndDate)
        }

        val periodRecitations = allRecitations.filter { rec ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(rec.studentId)) &&
            (filter.classId == null || rec.classId == filter.classId) &&
            isDateInRange(rec.date, startDate, endDate)
        }
        val prevRecitations = allRecitations.filter { rec ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(rec.studentId)) &&
            (filter.classId == null || rec.classId == filter.classId) &&
            isDateInRange(rec.date, prevStartDate, prevEndDate)
        }

        val periodExams = sectionExams.filter { ex ->
            (filter.classId == null || ex.classId == filter.classId || ex.classRoom == filter.classId)
        }
        val periodExamSubs = dataBundle.examSubmissions.filter { sub ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(sub.studentId)) &&
            isTimestampInRange(sub.submittedAt.takeIf { it > 0 } ?: sub.startedAt, startDate, endDate)
        }
        val prevExamSubs = dataBundle.examSubmissions.filter { sub ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(sub.studentId)) &&
            isTimestampInRange(sub.submittedAt.takeIf { it > 0 } ?: sub.startedAt, prevStartDate, prevEndDate)
        }

        val periodAssignments = sectionAssignments.filter { ass ->
            (filter.classId == null || ass.classId == filter.classId || ass.classRoom == filter.classId)
        }
        val periodAssignmentSubs = dataBundle.submissions.filter { sub ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(sub.studentId)) &&
            isTimestampInRange(sub.submittedAt, startDate, endDate)
        }
        val prevAssignmentSubs = dataBundle.submissions.filter { sub ->
            (targetStudentIds.isEmpty() || targetStudentIds.contains(sub.studentId)) &&
            isTimestampInRange(sub.submittedAt, prevStartDate, prevEndDate)
        }

        // --- CORE CALCULATIONS ---

        // A. ATTENDANCE
        val totalAtt = periodAttendance.size
        val presentAtt = periodAttendance.count { it.status == AttendanceStatus.PRESENT }
        val absentAtt = periodAttendance.count { it.status == AttendanceStatus.ABSENT }
        val excusedAtt = periodAttendance.count { it.status == AttendanceStatus.EXCUSED }
        val lateAtt = periodAttendance.count { it.status == AttendanceStatus.LATE }

        val presentRate = if (totalAtt > 0) (presentAtt.toDouble() / totalAtt) * 100 else 0.0
        val absentRate = if (totalAtt > 0) (absentAtt.toDouble() / totalAtt) * 100 else 0.0
        val excusedRate = if (totalAtt > 0) ((excusedAtt + lateAtt).toDouble() / totalAtt) * 100 else 0.0

        val presentFormatted = if (totalAtt > 0) "${String.format(Locale.US, "%.0f", presentRate)}%" else "لا توجد بيانات"
        val absentFormatted = if (totalAtt > 0) "${String.format(Locale.US, "%.0f", absentRate)}%" else "لا توجد بيانات"
        val excusedFormatted = if (totalAtt > 0) "${String.format(Locale.US, "%.0f", excusedRate)}%" else "لا توجد بيانات"

        val attendanceRateOverall = if (totalAtt > 0) {
            ((presentAtt + lateAtt).toDouble() / totalAtt) * 100
        } else null

        val dailyAttendancePoints = periodAttendance
            .groupBy { it.date }
            .toSortedMap()
            .map { (dateStr, records) ->
                val p = records.count { it.status == AttendanceStatus.PRESENT }
                val ab = records.count { it.status == AttendanceStatus.ABSENT }
                val ex = records.count { it.status == AttendanceStatus.EXCUSED || it.status == AttendanceStatus.LATE }
                val dayName = try {
                    val parsed = dateFormat.parse(dateStr)
                    if (parsed != null) arabicDayFormat.format(parsed) else dateStr
                } catch (e: Exception) {
                    dateStr
                }
                DailyAttendancePoint(
                    date = dateStr,
                    dayName = dayName,
                    presentCount = p,
                    absentCount = ab,
                    excusedCount = ex,
                    totalCount = records.size
                )
            }

        val attendanceStats = AttendanceBreakdownStats(
            totalRecords = totalAtt,
            presentCount = presentAtt,
            absentCount = absentAtt,
            excusedCount = excusedAtt,
            lateCount = lateAtt,
            presentRate = presentRate,
            absentRate = absentRate,
            excusedRate = excusedRate,
            lateRate = if (totalAtt > 0) (lateAtt.toDouble() / totalAtt) * 100 else 0.0,
            presentRateFormatted = presentFormatted,
            absentRateFormatted = absentFormatted,
            excusedRateFormatted = excusedFormatted,
            dailyPoints = dailyAttendancePoints,
            hasData = totalAtt > 0
        )

        // B. MEMORIZATION & REVISION (QURAN SECTION)
        val memorizationRecs = periodRecitations.filter {
            it.type == RecitationType.NEW_MEMORIZATION || it.type == RecitationType.CONSOLIDATION
        }
        val memTotal = memorizationRecs.size
        val memActiveStudents = memorizationRecs.map { it.studentId }.distinct().size
        val memMostActiveDayGroup = memorizationRecs.groupBy { it.date }.maxByOrNull { it.value.size }
        val memMostActiveDay = memMostActiveDayGroup?.let { (d, list) ->
            val dayName = try {
                val parsed = dateFormat.parse(d)
                if (parsed != null) arabicDayFormat.format(parsed) else d
            } catch (e: Exception) { d }
            "$dayName $d (${list.size} عمليات)"
        }
        val memTopStudents = memorizationRecs.groupBy { it.studentName }
            .map { Pair(it.key, it.value.size) }
            .sortedByDescending { it.second }
            .take(5)
        val memDailyCounts = memorizationRecs.groupBy { it.date }
            .map { Pair(it.key, it.value.size) }
            .sortedBy { it.first }

        val memorizationStats = MemorizationAnalyticsStats(
            totalRecords = memTotal,
            activeStudentsCount = memActiveStudents,
            mostActiveDay = memMostActiveDay,
            topStudents = memTopStudents,
            dailyCounts = memDailyCounts,
            hasData = memTotal > 0
        )

        val revisionRecs = periodRecitations.filter { it.type == RecitationType.REVISION }
        val revTotal = revisionRecs.size
        val revActiveStudents = revisionRecs.map { it.studentId }.distinct().size
        val revMostActiveDayGroup = revisionRecs.groupBy { it.date }.maxByOrNull { it.value.size }
        val revMostActiveDay = revMostActiveDayGroup?.let { (d, list) ->
            val dayName = try {
                val parsed = dateFormat.parse(d)
                if (parsed != null) arabicDayFormat.format(parsed) else d
            } catch (e: Exception) { d }
            "$dayName $d (${list.size} عمليات)"
        }
        val revTopStudents = revisionRecs.groupBy { it.studentName }
            .map { Pair(it.key, it.value.size) }
            .sortedByDescending { it.second }
            .take(5)
        val revDailyCounts = revisionRecs.groupBy { it.date }
            .map { Pair(it.key, it.value.size) }
            .sortedBy { it.first }

        val revisionStats = RevisionAnalyticsStats(
            totalRecords = revTotal,
            activeStudentsCount = revActiveStudents,
            mostActiveDay = revMostActiveDay,
            topStudents = revTopStudents,
            dailyCounts = revDailyCounts,
            hasData = revTotal > 0
        )

        // C. PRIMARY STATISTICAL CARDS
        val primaryCards = PrimaryCardsStats(
            totalStudents = targetStudents.size,
            totalPresent = presentAtt,
            totalAbsent = absentAtt,
            totalExcused = excusedAtt + lateAtt,
            totalMemorization = if (section == EducationalSection.QURAN) memTotal else 0,
            totalRevision = if (section == EducationalSection.QURAN) revTotal else 0,
            totalExams = periodExams.size,
            totalAssignments = periodAssignments.size,
            hasData = totalAtt > 0 || memTotal > 0 || revTotal > 0 || periodExams.isNotEmpty() || periodAssignments.isNotEmpty()
        )

        // D. MOST ACTIVE STUDENTS (الأكثر تسجيلاً للأنشطة)
        val mostActiveStudents = sectionStudents.map { st ->
            val attDays = periodAttendance.count { it.studentId == st.id && it.status == AttendanceStatus.PRESENT }
            val memCount = periodRecitations.count {
                it.studentId == st.id && (it.type == RecitationType.NEW_MEMORIZATION || it.type == RecitationType.CONSOLIDATION)
            }
            val revCount = periodRecitations.count { it.studentId == st.id && it.type == RecitationType.REVISION }
            val examCount = periodExamSubs.count { it.studentId == st.id && (it.status == ExamSubmissionStatus.COMPLETED || it.score > 0) }
            val total = attDays + memCount + revCount + examCount

            MostActiveStudentItem(
                studentId = st.id,
                studentName = st.name,
                attendanceDays = attDays,
                memorizationCount = memCount,
                revisionCount = revCount,
                examsCount = examCount,
                totalActivities = total
            )
        }.sortedByDescending { it.totalActivities }

        // E. WEEKLY TRENDS
        val weeklyTrends = mutableListOf<WeeklyTrendPoint>()
        try {
            val sDate = dateFormat.parse(startDate)
            val eDate = dateFormat.parse(endDate)
            if (sDate != null && eDate != null) {
                val weekCal = Calendar.getInstance().apply { time = sDate }
                var weekIndex = 1
                while (weekCal.time.time <= eDate.time) {
                    val wStartStr = dateFormat.format(weekCal.time)
                    weekCal.add(Calendar.DAY_OF_MONTH, 6)
                    val wEndStr = if (weekCal.time.time > eDate.time) dateFormat.format(eDate) else dateFormat.format(weekCal.time)

                    val wPresent = periodAttendance.count {
                        it.status == AttendanceStatus.PRESENT && isDateInRange(it.date, wStartStr, wEndStr)
                    }
                    val wMem = periodRecitations.count {
                        (it.type == RecitationType.NEW_MEMORIZATION || it.type == RecitationType.CONSOLIDATION) &&
                        isDateInRange(it.date, wStartStr, wEndStr)
                    }
                    val wRev = periodRecitations.count {
                        it.type == RecitationType.REVISION && isDateInRange(it.date, wStartStr, wEndStr)
                    }

                    weeklyTrends.add(
                        WeeklyTrendPoint(
                            weekTitle = "الأسبوع $weekIndex",
                            dateRange = "$wStartStr إلى $wEndStr",
                            presentCount = wPresent,
                            memorizationCount = wMem,
                            revisionCount = wRev
                        )
                    )
                    weekIndex++
                    weekCal.add(Calendar.DAY_OF_MONTH, 1)
                }
            }
        } catch (e: Exception) {
            // keep empty on error
        }

        // F. INDIVIDUAL STUDENT ANALYTICS
        val individualAnalytics = if (filter.selectedStudentId != null) {
            val st = sectionStudents.find { it.id == filter.selectedStudentId }
            if (st != null) {
                val stAtt = periodAttendance.filter { it.studentId == st.id }
                val stPresent = stAtt.count { it.status == AttendanceStatus.PRESENT }
                val stAbsent = stAtt.count { it.status == AttendanceStatus.ABSENT }
                val stExcused = stAtt.count { it.status == AttendanceStatus.EXCUSED || it.status == AttendanceStatus.LATE }
                val stMem = periodRecitations.count {
                    it.studentId == st.id && (it.type == RecitationType.NEW_MEMORIZATION || it.type == RecitationType.CONSOLIDATION)
                }
                val stRev = periodRecitations.count { it.studentId == st.id && it.type == RecitationType.REVISION }
                val stExams = periodExamSubs.filter { it.studentId == st.id && (it.status == ExamSubmissionStatus.COMPLETED || it.score > 0) }
                val stAvgExam = if (stExams.isNotEmpty()) stExams.map { it.percentage }.average() else null
                val stAss = periodAssignmentSubs.filter { it.studentId == st.id && (it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED) }

                // Comparison with previous period
                val prevStAtt = prevAttendance.filter { it.studentId == st.id }
                val prevStPresent = prevStAtt.count { it.status == AttendanceStatus.PRESENT }
                val prevStMem = prevRecitations.count {
                    it.studentId == st.id && (it.type == RecitationType.NEW_MEMORIZATION || it.type == RecitationType.CONSOLIDATION)
                }
                val prevStRev = prevRecitations.count { it.studentId == st.id && it.type == RecitationType.REVISION }

                val currActivities = stPresent + stMem + stRev + stExams.size
                val prevActivities = prevStPresent + prevStMem + prevStRev

                val (trend, desc) = if (prevStartDate.isNotBlank() && prevActivities > 0) {
                    val diff = currActivities - prevActivities
                    when {
                        diff > 0 -> Pair(TrendDirection.UP, "+$diff نشاط مقارنة بالفترة السابقة")
                        diff < 0 -> Pair(TrendDirection.DOWN, "$diff نشاط مقارنة بالفترة السابقة")
                        else -> Pair(TrendDirection.STABLE, "مستقر مقارنة بالفترة السابقة")
                    }
                } else {
                    Pair(TrendDirection.NO_DATA, "لا توجد بيانات سابقة كافية للمقارنة")
                }

                IndividualStudentAnalytics(
                    studentId = st.id,
                    studentName = st.name,
                    periodDisplayName = filter.period.displayName,
                    daysPresent = stPresent,
                    daysAbsent = stAbsent,
                    daysExcused = stExcused,
                    memorizationCount = stMem,
                    revisionCount = stRev,
                    examsCount = stExams.size,
                    averageScore = stAvgExam,
                    assignmentsCount = stAss.size,
                    activityTrend = trend,
                    trendDescription = desc,
                    hasData = currActivities > 0 || stAbsent > 0 || stExcused > 0
                )
            } else null
        } else null

        // G. EXAM & ASSIGNMENT DETAILS
        val completedExams = periodExamSubs.filter { it.status == ExamSubmissionStatus.COMPLETED || it.score > 0 }
        val totalExamSubs = completedExams.size
        val avgExamScore = if (totalExamSubs > 0) completedExams.map { it.percentage }.average() else null
        val highestExamScore = completedExams.maxOfOrNull { it.percentage }
        val lowestExamScore = completedExams.minOfOrNull { it.percentage }

        val publishedExams = periodExams.filter { it.status == ExamStatus.PUBLISHED }
        var uncompletedExamStudentsCount = 0
        if (publishedExams.isNotEmpty() && targetStudents.isNotEmpty()) {
            for (st in targetStudents) {
                val studentExamTakenCount = completedExams.count { it.studentId == st.id }
                if (studentExamTakenCount < publishedExams.size) {
                    uncompletedExamStudentsCount++
                }
            }
        }

        val gradeDist = mutableMapOf(
            "ممتاز (90-100%)" to 0,
            "جيد جداً (80-89%)" to 0,
            "جيد (70-79%)" to 0,
            "مقبول (60-69%)" to 0,
            "يحتاج دعم (<60%)" to 0
        )
        completedExams.forEach { sub ->
            when {
                sub.percentage >= 90 -> gradeDist["ممتاز (90-100%)"] = (gradeDist["ممتاز (90-100%)"] ?: 0) + 1
                sub.percentage >= 80 -> gradeDist["جيد جداً (80-89%)"] = (gradeDist["جيد جداً (80-89%)"] ?: 0) + 1
                sub.percentage >= 70 -> gradeDist["جيد (70-79%)"] = (gradeDist["جيد (70-79%)"] ?: 0) + 1
                sub.percentage >= 60 -> gradeDist["مقبول (60-69%)"] = (gradeDist["مقبول (60-69%)"] ?: 0) + 1
                else -> gradeDist["يحتاج دعم (<60%)"] = (gradeDist["يحتاج دعم (<60%)"] ?: 0) + 1
            }
        }

        val examStats = ExamAnalyticsStats(
            totalSubmissions = totalExamSubs,
            averageScore = avgExamScore,
            highestScore = highestExamScore,
            lowestScore = lowestExamScore,
            studentsNotTakenCount = uncompletedExamStudentsCount,
            gradeDistribution = gradeDist,
            hasData = totalExamSubs > 0
        )

        val totalAss = periodAssignments.size
        val expectedSubmissions = totalAss * targetStudents.size.coerceAtLeast(1)
        val submittedCount = periodAssignmentSubs.count {
            it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.LATE || it.status == SubmissionStatus.GRADED
        }
        val unsubmittedCount = (expectedSubmissions - submittedCount).coerceAtLeast(0)
        val lateCount = periodAssignmentSubs.count { it.isLate || it.status == SubmissionStatus.LATE }
        val gradedCount = periodAssignmentSubs.count { it.status == SubmissionStatus.GRADED }
        val gradedList = periodAssignmentSubs.filter { it.status == SubmissionStatus.GRADED }
        val avgAssScore = if (gradedList.isNotEmpty()) {
            gradedList.map { sub ->
                val ass = periodAssignments.find { it.id == sub.assignmentId }
                val max = ass?.effectiveMaxScore ?: 10
                ((sub.score?.toDouble() ?: 0.0) / max) * 100
            }.average()
        } else null

        val assignmentStats = AssignmentAnalyticsStats(
            totalAssignments = totalAss,
            totalExpectedSubmissions = expectedSubmissions,
            submittedCount = submittedCount,
            unsubmittedCount = unsubmittedCount,
            lateCount = lateCount,
            gradedCount = gradedCount,
            averageScore = avgAssScore,
            submissionRate = if (expectedSubmissions > 0) (submittedCount.toDouble() / expectedSubmissions) * 100 else 0.0,
            hasData = totalAss > 0 || periodAssignmentSubs.isNotEmpty()
        )

        // H. GENERAL SUMMARY STATS
        val totalRecs = periodRecitations.size
        val avgRecScore = if (totalRecs > 0) periodRecitations.map { it.score }.average() else null
        val bestRecScore = periodRecitations.maxOfOrNull { it.score }
        val totalRecErrors = periodRecitations.sumOf { it.totalErrors }
        val avgRecErrors = if (totalRecs > 0) totalRecErrors.toDouble() / totalRecs else 0.0

        val scoreHistory = periodRecitations
            .groupBy { it.date }
            .toSortedMap()
            .map { (dateStr, list) ->
                DateScorePoint(
                    date = dateStr,
                    displayDate = formatDisplayDate(dateStr),
                    score = list.map { it.score }.average()
                )
            }

        val recitationStats = RecitationAnalyticsStats(
            totalSessions = totalRecs,
            averageScore = avgRecScore,
            bestScore = bestRecScore,
            totalErrors = totalRecErrors,
            avgErrorsPerSession = avgRecErrors,
            scoreHistory = scoreHistory,
            hasData = totalRecs > 0
        )

        val summaryStats = GeneralSummaryStats(
            totalStudents = targetStudents.size,
            attendanceRate = attendanceRateOverall?.let { "${it.toInt()}%" } ?: "لا توجد بيانات",
            attendanceRateValue = attendanceRateOverall,
            recitationAvg = avgRecScore?.let { "${it.toInt()}%" } ?: "لا توجد بيانات",
            recitationAvgValue = avgRecScore,
            examAvg = avgExamScore?.let { "${it.toInt()}%" } ?: "لا توجد بيانات",
            examAvgValue = avgExamScore,
            submittedAssignments = submittedCount,
            totalAssignments = expectedSubmissions,
            assignmentsRatioText = if (expectedSubmissions > 0) "$submittedCount / $expectedSubmissions" else "لا توجد بيانات"
        )

        // I. ACTIONABLE LISTS & COMPARISON
        val prevAttTotal = prevAttendance.size
        val prevAttPresent = prevAttendance.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
        val prevAttRate: Double? = if (prevAttTotal > 0) (prevAttPresent.toDouble() / prevAttTotal) * 100 else null

        val prevRecAvg: Double? = if (prevRecitations.isNotEmpty()) prevRecitations.map { it.score }.average() else null
        val prevCompletedExams = prevExamSubs.filter { it.status == ExamSubmissionStatus.COMPLETED || it.score > 0 }
        val prevExamAvg: Double? = if (prevCompletedExams.isNotEmpty()) prevCompletedExams.map { it.percentage }.average() else null

        val prevAssSubsCount = prevAssignmentSubs.count { it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED || it.status == SubmissionStatus.LATE }
        val prevAssTotalExpected = periodAssignments.size * targetStudents.size.coerceAtLeast(1)
        val prevAssRate: Double? = if (prevAssTotalExpected > 0) (prevAssSubsCount.toDouble() / prevAssTotalExpected) * 100 else null

        val prevMemCount = prevRecitations.count { it.type == RecitationType.NEW_MEMORIZATION || it.type == RecitationType.CONSOLIDATION }
        val prevRevCount = prevRecitations.count { it.type == RecitationType.REVISION }

        val hasPrevData = prevAttRate != null || prevRecAvg != null || prevExamAvg != null || prevAssRate != null || prevMemCount > 0 || prevRevCount > 0

        val attDelta = if (attendanceRateOverall != null && prevAttRate != null) attendanceRateOverall - prevAttRate else 0.0
        val memDelta = memTotal - prevMemCount
        val revDelta = revTotal - prevRevCount
        val recDelta = if (avgRecScore != null && prevRecAvg != null) avgRecScore - prevRecAvg else 0.0
        val examDelta = if (avgExamScore != null && prevExamAvg != null) avgExamScore - prevExamAvg else 0.0
        val assDelta = if (assignmentStats.hasData && prevAssRate != null) assignmentStats.submissionRate - prevAssRate else 0.0

        val attCompText = if (hasPrevData && prevAttRate != null && attendanceRateOverall != null) {
            val d = attDelta.toInt()
            "${if (d >= 0) "+$d" else "$d"}% مقارنة بالفترة السابقة"
        } else "لا توجد بيانات سابقة كافية للمقارنة"

        val memCompText = if (hasPrevData && (prevMemCount > 0 || memTotal > 0)) {
            "${if (memDelta >= 0) "+$memDelta" else "$memDelta"} عملية مقارنة بالفترة السابقة"
        } else "لا توجد بيانات سابقة كافية للمقارنة"

        val revCompText = if (hasPrevData && (prevRevCount > 0 || revTotal > 0)) {
            "${if (revDelta >= 0) "+$revDelta" else "$revDelta"} عملية مقارنة بالفترة السابقة"
        } else "لا توجد بيانات سابقة كافية للمقارنة"

        val comparisonStats = PeriodComparisonStats(
            hasPreviousData = hasPrevData,
            attendanceTrend = calculateTrend(attendanceRateOverall, prevAttRate),
            attendanceDelta = attDelta,
            attendanceComparisonText = attCompText,
            memorizationTrend = if (hasPrevData) (if (memDelta > 0) TrendDirection.UP else if (memDelta < 0) TrendDirection.DOWN else TrendDirection.STABLE) else TrendDirection.NO_DATA,
            memorizationDelta = memDelta,
            memorizationComparisonText = memCompText,
            revisionTrend = if (hasPrevData) (if (revDelta > 0) TrendDirection.UP else if (revDelta < 0) TrendDirection.DOWN else TrendDirection.STABLE) else TrendDirection.NO_DATA,
            revisionDelta = revDelta,
            revisionComparisonText = revCompText,
            recitationTrend = calculateTrend(avgRecScore, prevRecAvg),
            recitationDelta = recDelta,
            examTrend = calculateTrend(avgExamScore, prevExamAvg),
            examDelta = examDelta,
            assignmentTrend = calculateTrend(if (assignmentStats.hasData) assignmentStats.submissionRate else null, prevAssRate),
            assignmentDelta = assDelta
        )

        // FOLLOW UPS & RANKINGS
        val followUps = mutableListOf<FollowUpStudentAlert>()
        for (st in targetStudents) {
            val studentAtt = periodAttendance.filter { it.studentId == st.id }
            val studentAbsences = studentAtt.count { it.status == AttendanceStatus.ABSENT }
            if (studentAbsences >= AnalyticsConstants.THRESHOLD_ABSENCE_COUNT) {
                followUps.add(
                    FollowUpStudentAlert(
                        studentId = st.id,
                        studentName = st.name,
                        className = classes.find { it.id == st.classId }?.name ?: st.classRoom,
                        reason = "غياب متكرر ($studentAbsences أيام غياب)",
                        indicator = "⚠️ $studentAbsences غيابات خلال الفترة",
                        severity = if (studentAbsences >= 3) AlertSeverity.HIGH else AlertSeverity.MEDIUM
                    )
                )
            }
        }

        val rankedList = targetStudents.map { st ->
            val stAtt = periodAttendance.filter { it.studentId == st.id }
            val stRecs = periodRecitations.filter { it.studentId == st.id }
            val stExamSubs = periodExamSubs.filter { it.studentId == st.id && (it.status == ExamSubmissionStatus.COMPLETED || it.score > 0) }
            val stAssSubs = periodAssignmentSubs.filter { it.studentId == st.id && (it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED || it.status == SubmissionStatus.LATE) }

            val attRate: Double? = if (stAtt.isNotEmpty()) {
                val p = stAtt.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
                (p.toDouble() / stAtt.size) * 100
            } else null

            val recAvg: Double? = if (stRecs.isNotEmpty()) {
                stRecs.map { it.score }.average()
            } else null

            val examAvgVal: Double? = if (stExamSubs.isNotEmpty()) {
                stExamSubs.map { it.percentage }.average()
            } else null

            val assRate: Double? = if (periodAssignments.isNotEmpty()) {
                (stAssSubs.size.toDouble() / periodAssignments.size) * 100
            } else null

            var totalWeight = 0.0f
            var weightedSum = 0.0

            if (attRate != null) {
                weightedSum += attRate * AnalyticsConstants.WEIGHT_ATTENDANCE
                totalWeight += AnalyticsConstants.WEIGHT_ATTENDANCE
            }
            if (recAvg != null) {
                weightedSum += recAvg * AnalyticsConstants.WEIGHT_RECITATION
                totalWeight += AnalyticsConstants.WEIGHT_RECITATION
            }
            if (examAvgVal != null) {
                weightedSum += examAvgVal * AnalyticsConstants.WEIGHT_EXAMS
                totalWeight += AnalyticsConstants.WEIGHT_EXAMS
            }
            if (assRate != null) {
                weightedSum += assRate * AnalyticsConstants.WEIGHT_ASSIGNMENTS
                totalWeight += AnalyticsConstants.WEIGHT_ASSIGNMENTS
            }

            val composite = if (totalWeight > 0f) weightedSum / totalWeight else 0.0
            val activitiesCount = (if (stAtt.isNotEmpty()) 1 else 0) +
                    (if (stRecs.isNotEmpty()) 1 else 0) +
                    (if (stExamSubs.isNotEmpty()) 1 else 0) +
                    (if (stAssSubs.isNotEmpty()) 1 else 0)

            StudentPerformanceRank(
                student = st,
                compositeScore = composite,
                attendanceRate = attRate,
                recitationAvg = recAvg,
                examAvg = examAvgVal,
                assignmentsRate = assRate,
                completedActivitiesCount = activitiesCount
            )
        }.sortedByDescending { it.compositeScore }
            .mapIndexed { idx, item -> item.copy(rank = idx + 1) }

        val filteredRankings = if (filter.query.isNotBlank()) {
            rankedList.filter {
                it.student.name.contains(filter.query.trim(), ignoreCase = true) ||
                it.student.studentNumber.contains(filter.query.trim())
            }
        } else {
            rankedList
        }

        val topPerformers = rankedList.filter { it.compositeScore > 0 && it.completedActivitiesCount > 0 }.take(5)

        TeacherAnalyticsUiState(
            isLoading = false,
            isRefreshing = filter.refreshing,
            currentSection = section,
            classes = classes,
            selectedClassId = filter.classId,
            selectedPeriod = filter.period,
            customStartDate = filter.customStartDate,
            customEndDate = filter.customEndDate,
            searchQuery = filter.query,
            selectedStudentId = filter.selectedStudentId,
            sectionStudents = sectionStudents,
            primaryCards = primaryCards,
            memorizationAnalytics = memorizationStats,
            revisionAnalytics = revisionStats,
            mostActiveStudents = mostActiveStudents,
            weeklyTrends = weeklyTrends,
            individualAnalytics = individualAnalytics,
            summary = summaryStats,
            attendance = attendanceStats,
            recitation = recitationStats,
            exams = examStats,
            assignments = assignmentStats,
            followUpStudents = followUps,
            topPerformers = topPerformers,
            studentRankings = filteredRankings,
            comparison = comparisonStats
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TeacherAnalyticsUiState(isLoading = true)
    )

    fun selectClass(classId: String?) {
        _selectedClassId.value = classId
    }

    fun selectPeriod(period: DatePeriod) {
        _selectedPeriod.value = period
    }

    fun selectStudent(studentId: String?) {
        _selectedStudentId.value = studentId
    }

    fun setCustomDateRange(start: String, end: String) {
        _customStartDate.value = start
        _customEndDate.value = end
        _selectedPeriod.value = DatePeriod.CUSTOM
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            kotlinx.coroutines.delay(600)
            _isRefreshing.value = false
        }
    }

    private fun calculateTrend(current: Double?, previous: Double?): TrendDirection {
        if (current == null || previous == null) return TrendDirection.NO_DATA
        val diff = current - previous
        return when {
            diff > 1.5 -> TrendDirection.UP
            diff < -1.5 -> TrendDirection.DOWN
            else -> TrendDirection.STABLE
        }
    }

    private fun calculateDateRanges(
        period: DatePeriod,
        customStart: String,
        customEnd: String
    ): Array<String> {
        val cal = Calendar.getInstance()
        val now = cal.time
        val todayStr = dateFormat.format(now)

        return when (period) {
            DatePeriod.TODAY -> {
                cal.add(Calendar.DAY_OF_MONTH, -1)
                val yesterdayStr = dateFormat.format(cal.time)
                arrayOf(todayStr, todayStr, yesterdayStr, yesterdayStr)
            }
            DatePeriod.THIS_WEEK, DatePeriod.LAST_7_DAYS -> {
                val currentCal = Calendar.getInstance()
                currentCal.firstDayOfWeek = Calendar.SUNDAY
                currentCal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
                val weekStartStr = dateFormat.format(currentCal.time)
                
                currentCal.add(Calendar.WEEK_OF_YEAR, -1)
                val prevWeekStartStr = dateFormat.format(currentCal.time)
                currentCal.add(Calendar.DAY_OF_MONTH, 6)
                val prevWeekEndStr = dateFormat.format(currentCal.time)

                arrayOf(weekStartStr, todayStr, prevWeekStartStr, prevWeekEndStr)
            }
            DatePeriod.THIS_MONTH -> {
                val currentCal = Calendar.getInstance()
                currentCal.set(Calendar.DAY_OF_MONTH, 1)
                val monthStartStr = dateFormat.format(currentCal.time)

                currentCal.add(Calendar.MONTH, -1)
                val prevMonthStartStr = dateFormat.format(currentCal.time)
                currentCal.set(Calendar.DAY_OF_MONTH, currentCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val prevMonthEndStr = dateFormat.format(currentCal.time)

                arrayOf(monthStartStr, todayStr, prevMonthStartStr, prevMonthEndStr)
            }
            DatePeriod.AUGUST_2026 -> {
                arrayOf("2026-08-01", "2026-08-31", "2026-07-01", "2026-07-31")
            }
            DatePeriod.LAST_30_DAYS -> {
                cal.add(Calendar.DAY_OF_MONTH, -30)
                val start30Str = dateFormat.format(cal.time)
                
                cal.add(Calendar.DAY_OF_MONTH, -30)
                val prevStart60Str = dateFormat.format(cal.time)

                arrayOf(start30Str, todayStr, prevStart60Str, start30Str)
            }
            DatePeriod.THIS_YEAR -> {
                val currentCal = Calendar.getInstance()
                currentCal.set(Calendar.DAY_OF_YEAR, 1)
                val yearStartStr = dateFormat.format(currentCal.time)
                currentCal.add(Calendar.YEAR, -1)
                val prevYearStartStr = dateFormat.format(currentCal.time)
                currentCal.set(Calendar.MONTH, Calendar.DECEMBER)
                currentCal.set(Calendar.DAY_OF_MONTH, 31)
                val prevYearEndStr = dateFormat.format(currentCal.time)
                arrayOf(yearStartStr, todayStr, prevYearStartStr, prevYearEndStr)
            }
            DatePeriod.CUSTOM -> {
                val start = customStart.ifBlank { todayStr }
                val end = customEnd.ifBlank { todayStr }
                try {
                    val sDate = dateFormat.parse(start)
                    val eDate = dateFormat.parse(end)
                    if (sDate != null && eDate != null) {
                        val diffMs = (eDate.time - sDate.time).coerceAtLeast(0L)
                        val prevEndCal = Calendar.getInstance().apply {
                            time = sDate
                            add(Calendar.DAY_OF_MONTH, -1)
                        }
                        val prevEnd = dateFormat.format(prevEndCal.time)
                        val prevStartCal = Calendar.getInstance().apply {
                            timeInMillis = prevEndCal.timeInMillis - diffMs
                        }
                        val prevStart = dateFormat.format(prevStartCal.time)
                        arrayOf(start, end, prevStart, prevEnd)
                    } else {
                        arrayOf(start, end, "", "")
                    }
                } catch (e: Exception) {
                    arrayOf(start, end, "", "")
                }
            }
        }
    }

    private fun isDateInRange(dateStr: String, startDate: String, endDate: String): Boolean {
        if (dateStr.isBlank()) return false
        if (startDate.isBlank() && endDate.isBlank()) return true
        val normalized = dateStr.replace("/", "-").trim()
        val s = startDate.replace("/", "-").trim()
        val e = endDate.replace("/", "-").trim()

        if (s.isNotBlank() && normalized < s) return false
        if (e.isNotBlank() && normalized > e) return false
        return true
    }

    private fun isTimestampInRange(timestamp: Long, startDate: String, endDate: String): Boolean {
        if (timestamp <= 0L) return false
        val dateStr = dateFormat.format(Date(timestamp))
        return isDateInRange(dateStr, startDate, endDate)
    }

    private fun formatDisplayDate(dateStr: String): String {
        return try {
            val date = dateFormat.parse(dateStr.replace("/", "-"))
            if (date != null) displayDateFormat.format(date) else dateStr
        } catch (e: Exception) {
            dateStr
        }
    }

    private data class FilterBundle(
        val classId: String?,
        val period: DatePeriod,
        val customStartDate: String,
        val customEndDate: String,
        val query: String,
        val selectedStudentId: String?,
        val refreshing: Boolean
    )

    private data class DataBundle(
        val exams: List<Exam>,
        val examSubmissions: List<ExamSubmission>,
        val assignments: List<Assignment>,
        val submissions: List<Submission>
    )
}
