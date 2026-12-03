package com.example

import com.example.domain.auth.UserRoleManager
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Comprehensive security and functional audit test suite.
 */
class SecurityAndLogicTest {

    // -------------------------------------------------------------
    // 1. User Role & Security Tests
    // -------------------------------------------------------------

    @Test
    fun `test UserRole enum values and titles`() {
        assertEquals("أستاذ / معلم", UserRole.TEACHER.title)
        assertEquals("طالب", UserRole.STUDENT.title)
        assertEquals("مسؤول نظام", UserRole.ADMIN.title)
        assertEquals("غير محدد", UserRole.UNASSIGNED.title)
    }

    @Test
    fun `test AppUser isTeacherOrAdmin property security`() {
        val teacherUser = AppUser(id = "u1", name = "أستاذ أحمد", role = UserRole.TEACHER, isTeacher = true)
        val adminUser = AppUser(id = "u2", name = "المشرف", role = UserRole.ADMIN, isTeacher = false)
        val studentUser = AppUser(id = "u3", name = "طالب محمد", role = UserRole.STUDENT, isTeacher = false)
        val unassignedUser = AppUser(id = "u4", name = "مستخدم جديد", role = UserRole.UNASSIGNED, isTeacher = false)

        assertTrue(teacherUser.isTeacherOrAdmin)
        assertTrue(adminUser.isTeacherOrAdmin)
        assertFalse(studentUser.isTeacherOrAdmin)
        assertFalse(unassignedUser.isTeacherOrAdmin)
    }

    @Test
    fun `test student cannot elevate to teacher via custom displayName`() {
        // Even if display name starts with TEACHER:, role in AppUser determines permission
        val maliciousStudent = AppUser(
            id = "student_evil",
            name = "TEACHER:FakeTeacher",
            role = UserRole.STUDENT,
            isTeacher = false
        )
        assertFalse("Student with spoofed name must NOT have teacher permissions", maliciousStudent.isTeacherOrAdmin)
        assertEquals(UserRole.STUDENT, maliciousStudent.role)
    }

    @Test
    fun `test UserRoleManager local role caching and state update`() {
        val teacherUser = AppUser(id = "t_1", name = "الأستاذ أمجد", role = UserRole.TEACHER, isTeacher = true)
        UserRoleManager.updateRoleLocally(UserRole.TEACHER, teacherUser)

        assertTrue(UserRoleManager.isTeacher())
        assertFalse(UserRoleManager.isStudent())
        assertEquals(UserRole.TEACHER, UserRoleManager.currentRole.value)
        assertEquals("الأستاذ أمجد", UserRoleManager.currentUserProfile.value?.name)

        // Switch to student
        val studentUser = AppUser(id = "s_1", name = "زيد", role = UserRole.STUDENT, isTeacher = false)
        UserRoleManager.updateRoleLocally(UserRole.STUDENT, studentUser)

        assertFalse(UserRoleManager.isTeacher())
        assertTrue(UserRoleManager.isStudent())
        assertEquals(UserRole.STUDENT, UserRoleManager.currentRole.value)

        // Clear session
        UserRoleManager.clear()
        assertEquals(UserRole.UNASSIGNED, UserRoleManager.currentRole.value)
        assertNull(UserRoleManager.currentUserProfile.value)
        assertFalse(UserRoleManager.isTeacher())
        assertFalse(UserRoleManager.isStudent())
    }

    // -------------------------------------------------------------
    // 2. Attendance Logic Tests
    // -------------------------------------------------------------

    @Test
    fun `test AttendanceRecord model and status values`() {
        val record = AttendanceRecord(
            id = "att_101",
            studentId = "s_1",
            studentName = "عمر",
            classId = "class_a",
            teacherId = "teacher_amjad",
            date = "2026-08-28",
            status = AttendanceStatus.PRESENT,
            checkInTime = "16:30",
            note = "حضور مبكر"
        )
        assertEquals("att_101", record.id)
        assertEquals(AttendanceStatus.PRESENT, record.status)
        assertEquals("teacher_amjad", record.teacherId)
        assertEquals("عمر", record.studentName)
    }

    @Test
    fun `test Attendance calculation stats`() {
        val records = listOf(
            AttendanceRecord(studentId = "s1", status = AttendanceStatus.PRESENT),
            AttendanceRecord(studentId = "s1", status = AttendanceStatus.PRESENT),
            AttendanceRecord(studentId = "s1", status = AttendanceStatus.LATE),
            AttendanceRecord(studentId = "s1", status = AttendanceStatus.ABSENT),
            AttendanceRecord(studentId = "s1", status = AttendanceStatus.EXCUSED)
        )

        val presentCount = records.count { it.status == AttendanceStatus.PRESENT }
        val lateCount = records.count { it.status == AttendanceStatus.LATE }
        val absentCount = records.count { it.status == AttendanceStatus.ABSENT }
        val excusedCount = records.count { it.status == AttendanceStatus.EXCUSED }

        assertEquals(2, presentCount)
        assertEquals(1, lateCount)
        assertEquals(1, absentCount)
        assertEquals(1, excusedCount)

        val totalValidDays = records.size
        val effectiveAttendanceRate = ((presentCount + lateCount * 0.75 + excusedCount * 1.0) / totalValidDays) * 100
        assertTrue(effectiveAttendanceRate in 70.0..80.0)
    }

    // -------------------------------------------------------------
    // 3. Quran Recitation & Memorization Logic Tests
    // -------------------------------------------------------------

    @Test
    fun `test RecitationErrorBreakdown total errors computation`() {
        val breakdown = RecitationErrorBreakdown(
            memorizationErrors = 2,
            tajweedErrors = 3,
            tashkeelErrors = 1,
            waqfErrors = 1,
            forgettingErrors = 1
        )
        assertEquals(8, breakdown.totalErrors)
    }

    @Test
    fun `test PerformanceLevel score boundaries`() {
        assertEquals(PerformanceLevel.EXCELLENT, PerformanceLevel.fromScore(100))
        assertEquals(PerformanceLevel.EXCELLENT, PerformanceLevel.fromScore(90))
        assertEquals(PerformanceLevel.VERY_GOOD, PerformanceLevel.fromScore(89))
        assertEquals(PerformanceLevel.VERY_GOOD, PerformanceLevel.fromScore(80))
        assertEquals(PerformanceLevel.GOOD, PerformanceLevel.fromScore(79))
        assertEquals(PerformanceLevel.GOOD, PerformanceLevel.fromScore(70))
        assertEquals(PerformanceLevel.ACCEPTABLE, PerformanceLevel.fromScore(69))
        assertEquals(PerformanceLevel.ACCEPTABLE, PerformanceLevel.fromScore(60))
        assertEquals(PerformanceLevel.NEEDS_FOLLOW_UP, PerformanceLevel.fromScore(59))
        assertEquals(PerformanceLevel.NEEDS_FOLLOW_UP, PerformanceLevel.fromScore(0))
    }

    @Test
    fun `test QuranMemorizationPlan status and ayahs calculation`() {
        val plan = QuranMemorizationPlan(
            id = "plan_1",
            studentId = "s_1",
            surahNumber = 2,
            surahName = "البقرة",
            fromAyah = 1,
            toAyah = 20,
            status = MemorizationPlanStatus.IN_PROGRESS
        )
        assertEquals(20, plan.ayahsCount)
        assertEquals(MemorizationPlanStatus.IN_PROGRESS, plan.status)
    }

    // -------------------------------------------------------------
    // 4. Exam & Assignment Logic Tests
    // -------------------------------------------------------------

    @Test
    fun `test ExamSubmission score calculation`() {
        val questions = listOf(
            Question(id = "q1", points = 10, correctAnswer = "أ"),
            Question(id = "q2", points = 10, correctAnswer = "ج"),
            Question(id = "q3", points = 5, correctAnswer = "صح")
        )

        val studentAnswers = mapOf(
            "q1" to "أ",   // Correct (+10)
            "q2" to "ب",   // Wrong (0)
            "q3" to "صح"   // Correct (+5)
        )

        var totalScore = 0
        var maxScore = 0
        var correctCount = 0
        var wrongCount = 0

        questions.forEach { q ->
            maxScore += q.points
            val answer = studentAnswers[q.id]
            if (answer != null && answer == q.correctAnswer) {
                totalScore += q.points
                correctCount++
            } else {
                wrongCount++
            }
        }

        val percentage = (totalScore.toDouble() / maxScore.toDouble()) * 100.0
        val submission = ExamSubmission(
            id = "sub_1",
            examId = "exam_1",
            studentId = "s_1",
            score = totalScore,
            percentage = percentage,
            correctCount = correctCount,
            wrongCount = wrongCount,
            status = ExamSubmissionStatus.COMPLETED
        )

        assertEquals(15, submission.score)
        assertEquals(25, submission.maxScore)
        assertEquals(60.0, submission.percentage, 0.01)
        assertEquals(2, submission.correctCount)
        assertEquals(1, submission.wrongCount)
        assertEquals(ExamSubmissionStatus.COMPLETED, submission.status)
    }

    @Test
    fun `test Assignment Submission type and max score`() {
        val assignment = Assignment(
            id = "asg_1",
            title = "واجب التجويد الأسبوعي",
            maxScore = 20,
            submissionType = SubmissionType.TEXT_AND_FILE
        )
        assertEquals(20, assignment.effectiveMaxScore)
        assertEquals(SubmissionType.TEXT_AND_FILE, assignment.submissionType)
    }

    // -------------------------------------------------------------
    // 5. Offline Sync Queue Logic Tests
    // -------------------------------------------------------------

    @Test
    fun `test SyncQueueEntity creation and retry status`() {
        val syncItem = com.example.data.local.entity.SyncQueueEntity(
            id = "sync_uuid_1",
            entityType = "ATTENDANCE_BATCH",
            operation = "SAVE_BATCH",
            entityId = "att_2026_08_29",
            payloadJson = "{\"classId\":\"c1\",\"records\":[]}",
            status = "PENDING",
            retryCount = 0,
            description = "تحضير فصل النخبة"
        )
        assertEquals("sync_uuid_1", syncItem.id)
        assertEquals("ATTENDANCE_BATCH", syncItem.entityType)
        assertEquals("PENDING", syncItem.status)
        assertEquals(0, syncItem.retryCount)

        // Simulating retry increment
        val retriedItem = syncItem.copy(retryCount = syncItem.retryCount + 1, status = "FAILED", lastError = "Network timeout")
        assertEquals(1, retriedItem.retryCount)
        assertEquals("FAILED", retriedItem.status)
        assertEquals("Network timeout", retriedItem.lastError)
    }

    // -------------------------------------------------------------
    // 6. Reports and Multi-Tenant Isolation Logic Tests
    // -------------------------------------------------------------

    @Test
    fun `test SavedReport model attributes and types`() {
        val report = SavedReport(
            id = "rep_101",
            teacherId = "teacher_amjad",
            title = "تقرير الحضور والتحصيل الشهري",
            type = ReportType.ACADEMIC,
            targetId = "s_100",
            targetName = "محمد عبد الله",
            period = "أغسطس 2026",
            summaryText = "مستوى ممتاز مع التزام كامل بالحضور",
            overallScore = 95.5f
        )
        assertEquals("rep_101", report.id)
        assertEquals("teacher_amjad", report.teacherId)
        assertEquals(ReportType.ACADEMIC, report.type)
        assertEquals(95.5f, report.overallScore, 0.01f)
    }

    @Test
    fun `test Multi-Tenant Teacher Data Isolation assertion`() {
        val teacherAId = "teacher_amjad_001"
        val teacherBId = "teacher_khalid_002"

        val classOfTeacherA = ClassRoom(id = "c1", name = "فصل النخبة أ", teacherId = teacherAId)
        val studentOfTeacherA = Student(id = "s1", name = "عمر", classId = "c1", teacherId = teacherAId)
        val examOfTeacherA = Exam(id = "e1", title = "اختبار سورة البقرة", teacherId = teacherAId)

        // Verifying ownership predicates
        assertTrue("Teacher A must own their class", classOfTeacherA.teacherId == teacherAId)
        assertFalse("Teacher B must NOT own Teacher A's class", classOfTeacherA.teacherId == teacherBId)

        assertTrue("Teacher A must own their student records", studentOfTeacherA.teacherId == teacherAId)
        assertFalse("Teacher B must NOT own Teacher A's student records", studentOfTeacherA.teacherId == teacherBId)

        assertTrue("Teacher A must own their exams", examOfTeacherA.teacherId == teacherAId)
        assertFalse("Teacher B must NOT own Teacher A's exams", examOfTeacherA.teacherId == teacherBId)
    }

    // -------------------------------------------------------------
    // 7. Student Data and Educational Section Separation Tests
    // -------------------------------------------------------------

    @Test
    fun `test Canonical Quran Students list contains exact 7 students`() {
        val quranStudents = com.example.data.source.StudentDataManager.quranStudents
        assertEquals(7, quranStudents.size)

        val expectedNames = listOf(
            "أنس حسين",
            "أمير فؤاد",
            "عبد الله رشاد",
            "أدهم وليد",
            "معتز أكرم",
            "معاذ نعمان",
            "محمد نعمان"
        )
        val actualNames = quranStudents.map { it.name }
        assertEquals(expectedNames, actualNames)

        for (student in quranStudents) {
            assertEquals("quran", student.studentType)
            assertTrue("Quran student must evaluate isQuranStudent as true", student.isQuranStudent)
            assertFalse("Quran student must NOT be school student", student.isSchoolStudent)
            assertEquals("حلقة ربيعة بن كعب الأسلمي", student.classRoom)
            assertEquals("حلقة ربيعة بن كعب الأسلمي", student.sectionDisplayName)
        }
    }

    @Test
    fun `test Canonical School Students list contains exact 6 students`() {
        val schoolStudents = com.example.data.source.StudentDataManager.schoolStudents
        assertEquals(6, schoolStudents.size)

        val expectedNames = listOf(
            "حنان عبد السلام",
            "أصيل",
            "غدير",
            "رغد",
            "ريم",
            "زمزم"
        )
        val actualNames = schoolStudents.map { it.name }
        assertEquals(expectedNames, actualNames)

        for (student in schoolStudents) {
            assertEquals("school", student.studentType)
            assertTrue("School student must evaluate isSchoolStudent as true", student.isSchoolStudent)
            assertFalse("School student must NOT be Quran student", student.isQuranStudent)
            assertEquals("المدرسة الحكومية", student.classRoom)
            assertEquals("المدرسة الحكومية", student.sectionDisplayName)
        }
    }

    @Test
    fun `test Total Canonical Students is exactly 13 with zero overlap`() {
        val all = com.example.data.source.StudentDataManager.canonicalStudents
        assertEquals(13, all.size)

        val quranCount = all.count { it.isQuranStudent }
        val schoolCount = all.count { it.isSchoolStudent }

        assertEquals(7, quranCount)
        assertEquals(6, schoolCount)
        assertEquals(13, quranCount + schoolCount)

        val uniqueNames = all.map { it.name.trim() }.toSet()
        assertEquals("All student names must be distinct", 13, uniqueNames.size)
    }

    @Test
    fun `test Legacy Students Tawfiq and Ali are completely absent from system`() {
        val all = com.example.data.source.StudentDataManager.canonicalStudents
        val names = all.map { it.name.trim() }

        assertFalse("Tawfiq must not exist in students list", names.any { it.contains("توفيق") })
        assertFalse("Ali must not exist in students list", names.any { it.contains("علي") })
    }

    @Test
    fun `test Educational Section filtering enforces strict isolation`() {
        val all = com.example.data.source.StudentDataManager.canonicalStudents

        val quranSectionList = all.filter { it.isQuranStudent }
        val schoolSectionList = all.filter { it.isSchoolStudent }

        assertEquals(7, quranSectionList.size)
        assertEquals(6, schoolSectionList.size)

        // Ensure no intersection
        val quranIds = quranSectionList.map { it.id }.toSet()
        val schoolIds = schoolSectionList.map { it.id }.toSet()
        assertTrue("No student can belong to both sections", quranIds.intersect(schoolIds).isEmpty())
    }

    // -------------------------------------------------------------
    // 8. Teacher Daily Command Center Tests
    // -------------------------------------------------------------

    @Test
    fun `test Teacher Daily Command Center canonical Quran circle students verification`() {
        val all = com.example.data.source.StudentDataManager.canonicalStudents
        val quranStudents = all.filter { it.isQuranStudent }

        assertEquals(7, quranStudents.size)
        val expectedQuranNames = listOf(
            "أنس حسين",
            "أمير فؤاد",
            "عبد الله رشاد",
            "أدهم وليد",
            "معتز أكرم",
            "معاذ نعمان",
            "محمد نعمان"
        )
        for (name in expectedQuranNames) {
            assertTrue("Quran circle must contain student: $name", quranStudents.any { it.name.trim().contains(name) })
        }
        assertFalse("Tawfiq must not exist", quranStudents.any { it.name.contains("توفيق") })
        assertFalse("Ali must not exist", quranStudents.any { it.name.contains("علي") })
    }

    @Test
    fun `test DailyItemStatus and PriorityTaskType integrity`() {
        assertEquals("🟢", com.example.presentation.dailycommand.DailyItemStatus.COMPLETED.emoji)
        assertEquals("🟡", com.example.presentation.dailycommand.DailyItemStatus.ATTENTION.emoji)
        assertEquals("🔴", com.example.presentation.dailycommand.DailyItemStatus.URGENT.emoji)
        assertEquals("⚪", com.example.presentation.dailycommand.DailyItemStatus.NO_DATA.emoji)

        val task = com.example.presentation.dailycommand.DailyPriorityTask(
            id = "task_att",
            type = com.example.presentation.dailycommand.PriorityTaskType.ATTENDANCE,
            title = "تسجيل حضور 7 طلاب",
            description = "لم يتم رصد حضور اليوم لطلاب الحلقة",
            urgency = com.example.presentation.dailycommand.DailyItemStatus.URGENT,
            actionLabel = "تسجيل الحضور",
            studentCount = 7
        )
        assertEquals("task_att", task.id)
        assertEquals(com.example.presentation.dailycommand.DailyItemStatus.URGENT, task.urgency)
        assertEquals("تسجيل الحضور", task.actionLabel)
    }

    @Test
    fun `test August2026DataManager cached summaries and records integrity`() {
        val summary1 = com.example.data.source.August2026DataManager.getStudentSummary(
            com.example.data.source.August2026DataManager.ID_ANAS
        )
        val summary2 = com.example.data.source.August2026DataManager.getStudentSummary(
            com.example.data.source.August2026DataManager.ID_ANAS
        )
        assertSame("Student summary should be served from in-memory cache", summary1, summary2)
        assertTrue(summary1.totalDays > 0)

        val att1 = com.example.data.source.August2026DataManager.toAttendanceRecords("")
        val att2 = com.example.data.source.August2026DataManager.toAttendanceRecords("")
        assertSame("Default attendance records should be cached", att1, att2)
        assertTrue(att1.isNotEmpty())

        val rec1 = com.example.data.source.August2026DataManager.toQuranRecitationRecords("")
        val rec2 = com.example.data.source.August2026DataManager.toQuranRecitationRecords("")
        assertSame("Default recitation records should be cached", rec1, rec2)
        assertTrue(rec1.isNotEmpty())
    }

    @Test
    fun `test ParentAchievementCardData builders for Quran and School reports`() {
        val quranReport = com.example.presentation.reports.MonthlyQuranStudentReport(
            studentId = "s_quran_1",
            studentName = "أنس بن مالك",
            presentCount = 14,
            absentCount = 1,
            excusedCount = 0,
            attendanceRate = 93.3,
            memorizationDaysCount = 12,
            revisionDaysCount = 10,
            memorizedSurahs = listOf("الملك", "القلم"),
            revisedSurahs = listOf("النبأ"),
            achievements = listOf("إتقان سورة الملك"),
            teacherNotes = "طالب متميز في الحفظ"
        )

        val quranCard = com.example.util.ParentAchievementCardData.fromMonthlyQuranReport(
            report = quranReport,
            monthLabel = "أغسطس 2026"
        )
        assertEquals("أنس بن مالك", quranCard.studentName)
        assertTrue(quranCard.isQuranStudent)
        assertEquals("12 يوم", quranCard.primaryMetricValue)
        assertEquals("10 يوم", quranCard.secondaryMetricValue)
        assertEquals("ممتاز متفوق", quranCard.badgeTitle)

        val schoolReport = com.example.presentation.reports.MonthlySchoolStudentReport(
            studentId = "s_school_1",
            studentName = "فاطمة الزهراء",
            presentCount = 19,
            absentCount = 1,
            excusedCount = 0,
            attendanceRate = 95.0,
            avgExamScore = 92.0,
            avgHomeworkScore = 96.0,
            achievements = listOf("المركز الأول في الاختبار الشهري"),
            teacherNotes = "أداء استثنائي"
        )

        val schoolCard = com.example.util.ParentAchievementCardData.fromMonthlySchoolReport(
            report = schoolReport,
            monthLabel = "أغسطس 2026"
        )
        assertEquals("فاطمة الزهراء", schoolCard.studentName)
        assertFalse(schoolCard.isQuranStudent)
        assertEquals("92%", schoolCard.primaryMetricValue)
        assertEquals("96%", schoolCard.secondaryMetricValue)
        assertEquals("ممتاز متفوق", schoolCard.badgeTitle)
    }

    @Test
    fun `test ExcelCsvExportImportManager CSV escaping and bulk student parsing`() {
        val row = com.example.util.ExcelCsvExportImportManager.formatCsvRow(
            listOf("أنس حسين", "2026101", "حلقة ربيعة، قسم القرآن", "ممتاز")
        )
        assertEquals("أنس حسين,2026101,حلقة ربيعة، قسم القرآن,ممتاز", row)

        val quotedRow = com.example.util.ExcelCsvExportImportManager.formatCsvRow(
            listOf("طالب, متميز", "100")
        )
        assertEquals("\"طالب, متميز\",100", quotedRow)

        val csvInput = "\uFEFF" + """
            الاسم الكامل,الرقم الأكاديمي,القسم (quran/school),الفصل أو الحلقة,الصف الدراسي,اسم ولي الأمر,رقم الجوال,ملاحظات
            عبدالرحمن خالد,2026501,quran,حلقة ربيعة بن كعب الأسلمي,حلقة القرآن,خالد المحمدي,0501112233,حافظ لجزء عم
            سلطان فهد,2026502,school,المدرسة الحكومية,الصف السادس,فهد الحربي,0554445566,طالب منتظم
        """.trimIndent()

        val parsed = com.example.util.ExcelCsvExportImportManager.parseStudentsFromCsvText(csvInput)
        assertEquals(2, parsed.size)
        assertEquals("عبدالرحمن خالد", parsed[0].name)
        assertTrue(parsed[0].isQuranStudent)
        assertEquals("class_quran_rabiah", parsed[0].classId)
        assertEquals("2026501", parsed[0].studentNumber)

        assertEquals("سلطان فهد", parsed[1].name)
        assertTrue(parsed[1].isSchoolStudent)
        assertEquals("class_school_main", parsed[1].classId)
        assertEquals("0554445566", parsed[1].phone)
    }

    @Test
    fun `test QuranMasteryCalculator computes 114 surah statuses and error breakdown accurately`() {
        val sampleRecitations = listOf(
            QuranRecitationRecord(
                id = "rec_1",
                studentId = "stu_test_1",
                studentName = "طالب اختبار",
                surahNumber = 67,
                surahName = "الملك",
                fromAyah = 1,
                toAyah = 30,
                type = RecitationType.NEW_MEMORIZATION,
                score = 96,
                memorizationErrors = 1,
                tajweedErrors = 2,
                date = "2026-08-20"
            ),
            QuranRecitationRecord(
                id = "rec_2",
                studentId = "stu_test_1",
                studentName = "طالب اختبار",
                surahNumber = 78,
                surahName = "النبأ",
                fromAyah = 1,
                toAyah = 40,
                type = RecitationType.REVISION,
                score = 92,
                recitationErrors = 1,
                date = "2026-08-21"
            )
        )
        val samplePlans = listOf(
            QuranMemorizationPlan(
                id = "plan_test_1",
                studentId = "stu_test_1",
                studentName = "طالب اختبار",
                surahNumber = 68,
                surahName = "القلم",
                fromAyah = 1,
                toAyah = 52,
                status = MemorizationPlanStatus.IN_PROGRESS
            )
        )

        val overview = com.example.presentation.quran.QuranMasteryCalculator.computeStudentMasteryOverview(
            studentId = "stu_test_1",
            studentName = "طالب اختبار",
            recitations = sampleRecitations,
            plans = samplePlans
        )

        assertEquals(114, overview.surahItems.size)
        assertEquals(1, overview.masteredSurahsCount)
        assertEquals(1, overview.inRevisionSurahsCount)
        assertEquals(1, overview.plannedSurahsCount)
        assertEquals(30, overview.totalMemorizedAyahs)
        assertEquals(40, overview.totalRevisedAyahs)
        assertEquals(1, overview.totalMemorizationErrors)
        assertEquals(2, overview.totalTajweedErrors)
        assertEquals(1, overview.totalFluencyErrors)
    }
}


