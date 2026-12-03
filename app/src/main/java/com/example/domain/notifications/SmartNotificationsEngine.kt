package com.example.domain.notifications

import android.util.Log
import com.example.data.source.August2026DataManager
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*

/**
 * 🔔 Smart Notifications & Alerts Engine
 * Analyzes real data (Attendance, Memorization, Revision, Exams, Assignments, Announcements, Reports)
 * to generate smart, deterministic, non-duplicated notifications strictly scoped by sectionId and studentId.
 */
object SmartNotificationsEngine {
    private const val TAG = "SmartNotifEngine"

    suspend fun generateAndSyncSmartNotifications(
        repository: AppRepository,
        currentUserId: String,
        isTeacher: Boolean,
        activeStudentId: String? = null
    ) {
        try {
            val settings = repository.getNotificationSettings(currentUserId).firstOrNull() ?: NotificationSettings()
            
            // Respect Do Not Disturb setting
            if (settings.doNotDisturb) {
                Log.d(TAG, "Do Not Disturb is enabled for user: $currentUserId. Skipping notification generation.")
                return
            }

            val allStudents = repository.getStudents().firstOrNull() ?: emptyList()
            val existingNotifs = repository.getNotifications(currentUserId).firstOrNull() ?: emptyList()
            val existingIds = existingNotifs.map { it.id }.toSet()

            val generatedList = mutableListOf<Notification>()

            // 1. Recurrent Absence Alerts (using configured threshold, default 3 days)
            if (settings.recurrentAbsenceEnabled && isTeacher) {
                generateAbsenceAlerts(allStudents, isTeacher, settings.absenceThresholdDays, generatedList)
            }

            // 2. Low Activity Alerts (Recitation & Memorization)
            if (settings.lowActivityEnabled && isTeacher) {
                generateLowActivityAlerts(allStudents, isTeacher, generatedList)
            }

            // 3. Outstanding Achievements & Badges
            if (settings.achievementsEnabled) {
                generateAchievementAlerts(allStudents, isTeacher, activeStudentId, generatedList)
            }

            // 4. Monthly Reports Alerts (August 2026 and current)
            if (settings.reportsEnabled && isTeacher) {
                generateMonthlyReportAlerts(generatedList)
            }

            // 5. Memorization & Revision Alerts (Quran Circle)
            if (settings.quranEnabled) {
                generateQuranRecitationSmartAlerts(repository, allStudents, isTeacher, activeStudentId, generatedList)
            }

            // 6. Exam Results & Upcoming Exam Reminders
            if (settings.examsEnabled) {
                generateExamSmartAlerts(repository, allStudents, isTeacher, activeStudentId, generatedList)
            }

            // 7. Assignment Reminders & Overdue Alerts
            if (settings.assignmentsEnabled) {
                generateAssignmentSmartAlerts(repository, allStudents, isTeacher, activeStudentId, generatedList)
            }

            // 8. Follow-up Reminders for Teachers
            if (isTeacher) {
                generateFollowUpReminders(allStudents, generatedList)
            }

            // 9. Announcements
            if (settings.announcementsEnabled) {
                generateAnnouncementSmartAlerts(repository, allStudents, isTeacher, activeStudentId, generatedList)
            }

            // Insert newly generated notifications if they do not already exist
            for (notif in generatedList) {
                if (!existingIds.contains(notif.id)) {
                    // Strictly verify recipient role and identity
                    val matchesTarget = if (isTeacher) {
                        notif.recipientRole == "teacher" || notif.userId == currentUserId || notif.targetUserId == currentUserId
                    } else {
                        notif.recipientRole == "student" && (notif.studentId == activeStudentId || notif.targetUserId == activeStudentId || notif.userId == activeStudentId)
                    }

                    if (matchesTarget) {
                        repository.addNotification(notif)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating smart notifications", e)
        }
    }

    /**
     * Detects students with recurrent absences exceeding thresholdDays (default 3) in August 2026 or recorded history.
     */
    private fun generateAbsenceAlerts(
        allStudents: List<Student>,
        isTeacher: Boolean,
        thresholdDays: Int,
        output: MutableList<Notification>
    ) {
        if (!isTeacher) return

        val augustEntries = August2026DataManager.augustEntries
        val augustGroupedByStudent = augustEntries.groupBy { it.studentId }

        for ((studentId, records) in augustGroupedByStudent) {
            val absentRecords = records.filter { it.attendanceStatus == AttendanceStatus.ABSENT }
            if (absentRecords.size >= thresholdDays) {
                val studentName = records.firstOrNull()?.studentName ?: "طالب"
                val lastAbsent = absentRecords.maxByOrNull { it.date }
                val notifId = "smart_absence_${studentId}_2026_08"

                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = "teacher",
                    recipientRole = "teacher",
                    title = "⚠️ تنبيه حضور: $studentName",
                    body = "الطالب لديه عدد متكرر من حالات الغياب خلال الفترة المحددة (${absentRecords.size} حالات غياب). آخر غياب مسجل: ${lastAbsent?.dayNameArabic ?: lastAbsent?.date}. يُرجى الاطمئنان عليه ومتابعته.",
                    content = "الطالب لديه عدد متكرر من حالات الغياب خلال الفترة المحددة (${absentRecords.size} حالات غياب).",
                    message = "تنبيه غياب متكرر: $studentName (${absentRecords.size} أيام)",
                    type = NotificationType.RECURRENT_ABSENCE,
                    priority = "HIGH",
                    sectionId = "quran",
                    studentId = studentId,
                    studentName = studentName,
                    relatedId = studentId,
                    relatedItemId = studentId,
                    referenceId = studentId,
                    relatedType = "student",
                    date = lastAbsent?.date ?: "2026-08-30",
                    time = "18:00",
                    sender = "نظام المتابعة الذكية",
                    senderId = "system",
                    createdAt = parseDateToMillis(lastAbsent?.date ?: "2026-08-30")
                )
                output.add(notif)
            }
        }
    }

    /**
     * Detects low activity in memorization or revision logs.
     * Respects constraint: Message must say "لم يتم تسجيل نشاط" and never say "الطالب لم يحضر" unless attendance record explicitly shows absent.
     */
    private fun generateLowActivityAlerts(
        allStudents: List<Student>,
        isTeacher: Boolean,
        output: MutableList<Notification>
    ) {
        if (!isTeacher) return

        val augustEntries = August2026DataManager.augustEntries
        val augustGroupedByStudent = augustEntries.groupBy { it.studentId }

        for ((studentId, records) in augustGroupedByStudent) {
            val activeLogs = records.filter { it.hasMemorization || it.hasRevision }
            val totalPresent = records.count { it.attendanceStatus == AttendanceStatus.PRESENT }

            // If attended multiple days but recorded very few active logs
            if (totalPresent >= 5 && activeLogs.size <= 3) {
                val studentName = records.firstOrNull()?.studentName ?: "طالب"
                val notifId = "smart_low_act_${studentId}_2026_08"

                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = "teacher",
                    recipientRole = "teacher",
                    title = "📉 انخفاض النشاط: $studentName",
                    body = "لم يتم تسجيل نشاط حفظ أو مراجعة للطالب خلال الفترة المحددة (حضر $totalPresent أيام وسجل فقط ${activeLogs.size} جلسات). يُرجى متابعته وتحفيزه لمواصلة الحفظ.",
                    content = "لم يتم تسجيل نشاط حفظ أو مراجعة للطالب خلال الفترة المحددة (حضر $totalPresent أيام وسجل فقط ${activeLogs.size} جلسات).",
                    message = "انخفاض نشاط: $studentName",
                    type = NotificationType.LOW_ACTIVITY,
                    priority = "MEDIUM",
                    sectionId = "quran",
                    studentId = studentId,
                    studentName = studentName,
                    relatedId = studentId,
                    relatedItemId = studentId,
                    referenceId = studentId,
                    relatedType = "student",
                    date = "2026-08-31",
                    time = "19:00",
                    sender = "مساعد التوجيه القرآني",
                    senderId = "system",
                    createdAt = parseDateToMillis("2026-08-31")
                )
                output.add(notif)
            }
        }
    }

    /**
     * Generates memorization (حفظ جديد) and revision (مراجعة جديدة) smart alerts.
     */
    private suspend fun generateQuranRecitationSmartAlerts(
        repository: AppRepository,
        allStudents: List<Student>,
        isTeacher: Boolean,
        activeStudentId: String?,
        output: MutableList<Notification>
    ) {
        val recitations = repository.getQuranRecitations().firstOrNull() ?: emptyList()

        for (rec in recitations) {
            val stName = rec.studentName.ifBlank {
                allStudents.find { it.id == rec.studentId }?.name ?: "طالب"
            }

            if (rec.type == RecitationType.NEW_MEMORIZATION) {
                val notifId = "smart_memo_${rec.studentId}_${rec.id}"
                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = if (isTeacher) "teacher" else rec.studentId,
                    recipientRole = if (isTeacher) "teacher" else "student",
                    userId = if (isTeacher) "" else rec.studentId,
                    targetUserId = if (isTeacher) "" else rec.studentId,
                    title = "📖 حفظ جديد: $stName",
                    body = "تم تسجيل حفظ جديد: سورة ${rec.surahName} (من آية ${rec.fromAyah} إلى ${rec.toAyah}). التقييم: ${rec.performanceLevel.displayName} (${rec.score}%).",
                    content = "تم تسجيل حفظ جديد لسورة ${rec.surahName} (من آية ${rec.fromAyah} إلى ${rec.toAyah}).",
                    message = "حفظ جديد: $stName في سورة ${rec.surahName}",
                    type = NotificationType.QURAN_RECITATION,
                    priority = "NORMAL",
                    sectionId = "quran",
                    studentId = rec.studentId,
                    studentName = stName,
                    relatedId = rec.id,
                    relatedItemId = rec.id,
                    referenceId = rec.id,
                    relatedType = "quran",
                    date = rec.date.ifBlank { "2026-08-20" },
                    time = "17:30",
                    sender = "حلقة ربيعة بن كعب الأسلمي",
                    senderId = "system",
                    createdAt = rec.createdAt
                )
                output.add(notif)
            } else if (rec.type == RecitationType.REVISION) {
                val notifId = "smart_rev_${rec.studentId}_${rec.id}"
                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = if (isTeacher) "teacher" else rec.studentId,
                    recipientRole = if (isTeacher) "teacher" else "student",
                    userId = if (isTeacher) "" else rec.studentId,
                    targetUserId = if (isTeacher) "" else rec.studentId,
                    title = "🔄 مراجعة جديدة: $stName",
                    body = "تم تسجيل جلسة مراجعة للطالب في سورة ${rec.surahName} (من آية ${rec.fromAyah} إلى ${rec.toAyah}) بتاريخ ${rec.date}.",
                    content = "تم تسجيل جلسة مراجعة لسورة ${rec.surahName}.",
                    message = "مراجعة جديدة: $stName في سورة ${rec.surahName}",
                    type = NotificationType.RECITATION,
                    priority = "NORMAL",
                    sectionId = "quran",
                    studentId = rec.studentId,
                    studentName = stName,
                    relatedId = rec.id,
                    relatedItemId = rec.id,
                    referenceId = rec.id,
                    relatedType = "quran",
                    date = rec.date.ifBlank { "2026-08-20" },
                    time = "17:45",
                    sender = "حلقة ربيعة بن كعب الأسلمي",
                    senderId = "system",
                    createdAt = rec.createdAt
                )
                output.add(notif)
            }
        }
    }

    /**
     * Generates notifications for outstanding students (Attendance rate >= 90%).
     */
    private fun generateAchievementAlerts(
        allStudents: List<Student>,
        isTeacher: Boolean,
        activeStudentId: String?,
        output: MutableList<Notification>
    ) {
        val augustEntries = August2026DataManager.augustEntries
        val augustGroupedByStudent = augustEntries.groupBy { it.studentId }

        for ((studentId, records) in augustGroupedByStudent) {
            val total = records.size
            if (total == 0) continue
            val presentCount = records.count { it.attendanceStatus == AttendanceStatus.PRESENT }
            val rate = (presentCount.toDouble() / total.toDouble()) * 100.0

            if (rate >= 90.0) {
                val studentName = records.firstOrNull()?.studentName ?: "طالب"
                val rateFormatted = String.format(Locale.US, "%.1f", rate)

                // 1. Teacher Notification
                val teacherNotifId = "smart_achieve_teacher_${studentId}_2026_08"
                val teacherNotif = Notification(
                    id = teacherNotifId,
                    notificationId = teacherNotifId,
                    recipientId = "teacher",
                    recipientRole = "teacher",
                    title = "🟢 إنجاز وتفوق استثنائي: $studentName",
                    body = "حقق الطالب نسبة التزام بحضور الحلقة بلغت $rateFormatted% خلال شهر أغسطس 2026 مع أداء متميز في التسميع.",
                    content = "حقق الطالب نسبة التزام بحضور الحلقة بلغت $rateFormatted% خلال شهر أغسطس 2026 مع أداء متميز في التسميع.",
                    message = "إنجاز وتفوق: $studentName ($rateFormatted%)",
                    type = NotificationType.SPECIAL_ACHIEVEMENT,
                    priority = "NORMAL",
                    sectionId = "quran",
                    studentId = studentId,
                    studentName = studentName,
                    relatedId = studentId,
                    relatedItemId = studentId,
                    referenceId = studentId,
                    relatedType = "student",
                    date = "2026-08-31",
                    time = "20:00",
                    sender = "نظام التميز والأوسمة",
                    senderId = "system",
                    createdAt = parseDateToMillis("2026-08-31")
                )
                output.add(teacherNotif)

                // 2. Student Notification
                val studentNotifId = "smart_achieve_student_${studentId}_2026_08"
                val studentNotif = Notification(
                    id = studentNotifId,
                    notificationId = studentNotifId,
                    recipientId = studentId,
                    recipientRole = "student",
                    userId = studentId,
                    targetUserId = studentId,
                    title = "🎉 تهانينا يا بطل! إنجاز مميز",
                    body = "بارك الله في همتك! حققت نسبة حضور وتفوق بلغت $rateFormatted% في حلقة القرآن لشهر أغسطس. استمر في التألق!",
                    content = "بارك الله في همتك! حققت نسبة حضور وتفوق بلغت $rateFormatted% في حلقة القرآن لشهر أغسطس. استمر في التألق!",
                    message = "وسام التميز الشهري: نسبة التزام $rateFormatted%",
                    type = NotificationType.SPECIAL_ACHIEVEMENT,
                    priority = "HIGH",
                    sectionId = "quran",
                    studentId = studentId,
                    studentName = studentName,
                    relatedId = studentId,
                    relatedItemId = studentId,
                    referenceId = studentId,
                    relatedType = "student",
                    date = "2026-08-31",
                    time = "20:00",
                    sender = "حلقة ربيعة بن كعب الأسلمي",
                    senderId = "system",
                    createdAt = parseDateToMillis("2026-08-31")
                )
                output.add(studentNotif)
            }
        }
    }

    /**
     * Generates Monthly Report Ready alerts for Quran and School sections.
     */
    private fun generateMonthlyReportAlerts(output: MutableList<Notification>) {
        // Quran Section Report Alert
        val quranReportId = "smart_report_quran_2026_08"
        val quranNotif = Notification(
            id = quranReportId,
            notificationId = quranReportId,
            recipientId = "teacher",
            recipientRole = "teacher",
            title = "📑 التقرير الشهري جاهز: حلقة ربيعة بن كعب الأسلمي",
            body = "تم تجهيز واعتماد التقرير الشهري لشهر أغسطس 2026 لجميع طلاب حلقة القرآن (7 طلاب). يمكنك الآن استعراض الإحصائيات الشاملة وتصدير التقرير كملف PDF معتمد.",
            content = "تم تجهيز واعتماد التقرير الشهري لشهر أغسطس 2026 لجميع طلاب حلقة القرآن. متاح للعرض والتصدير.",
            message = "التقرير الشهري لحلقة القرآن جاهز (أغسطس 2026)",
            type = NotificationType.MONTHLY_REPORT,
            priority = "HIGH",
            sectionId = "quran",
            relatedId = "class_quran_rabiah",
            relatedItemId = "2026-08",
            referenceId = "2026-08",
            relatedType = "report",
            date = "2026-08-31",
            time = "21:00",
            sender = "نظام التقارير الشهرية",
            senderId = "system",
            createdAt = parseDateToMillis("2026-08-31")
        )
        output.add(quranNotif)

        // School Section Report Alert
        val schoolReportId = "smart_report_school_2026_08"
        val schoolNotif = Notification(
            id = schoolReportId,
            notificationId = schoolReportId,
            recipientId = "teacher",
            recipientRole = "teacher",
            title = "📑 التقرير الشهري جاهز: المدرسة الحكومية",
            body = "تم تجهيز تقرير شهر أغسطس 2026 الشامل لطالبات المدرسة الحكومية (حنان، أصيل، غدير، رغد، ريم، جود). جاهز للمراجعة والطباعة.",
            content = "تم تجهيز تقرير شهر أغسطس 2026 لطالبات المدرسة الحكومية. جاهز للمراجعة والطباعة.",
            message = "التقرير الشهري للمدرسة الحكومية جاهز (أغسطس 2026)",
            type = NotificationType.MONTHLY_REPORT,
            priority = "HIGH",
            sectionId = "school",
            relatedId = "class_school_main",
            relatedItemId = "2026-08",
            referenceId = "2026-08",
            relatedType = "report",
            date = "2026-08-31",
            time = "21:05",
            sender = "نظام التقارير الشهرية",
            senderId = "system",
            createdAt = parseDateToMillis("2026-08-31")
        )
        output.add(schoolNotif)
    }

    /**
     * Generates Exam results and exam reminder alerts.
     */
    private suspend fun generateExamSmartAlerts(
        repository: AppRepository,
        allStudents: List<Student>,
        isTeacher: Boolean,
        activeStudentId: String?,
        output: MutableList<Notification>
    ) {
        val exams = repository.getExams().firstOrNull() ?: emptyList()
        val allSubmissions = repository.getAllExamSubmissions().firstOrNull() ?: emptyList()

        for (exam in exams) {
            val examSectionId = if (exam.isQuranExam) "quran" else "school"
            val submissionsForExam = allSubmissions.filter { it.examId == exam.id }

            // 1. Exam Results
            for (sub in submissionsForExam) {
                // Teacher Alert: Exam submitted
                val teacherSubNotifId = "smart_exam_sub_${exam.id}_${sub.studentId}"
                val teacherSubNotif = Notification(
                    id = teacherSubNotifId,
                    notificationId = teacherSubNotifId,
                    recipientId = "teacher",
                    recipientRole = "teacher",
                    title = "🎯 تسليم اختبار: ${sub.studentName}",
                    body = "أتم الطالب اختبار \"${exam.title}\" وحصل على درجة ${sub.score} من ${exam.effectiveMaxScore} (${sub.percentage.toInt()}%).",
                    content = "أتم الطالب اختبار \"${exam.title}\" وحصل على درجة ${sub.score} من ${exam.effectiveMaxScore}.",
                    message = "تسليم اختبار: ${sub.studentName} في ${exam.title}",
                    type = NotificationType.EXAM_RESULT,
                    priority = "NORMAL",
                    sectionId = examSectionId,
                    studentId = sub.studentId,
                    studentName = sub.studentName,
                    relatedId = exam.id,
                    relatedItemId = exam.id,
                    referenceId = exam.id,
                    relatedType = "exam",
                    date = "2026-08-25",
                    time = "14:00",
                    sender = "نظام الاختبارات الإلكترونية",
                    senderId = "system",
                    createdAt = if (sub.submittedAt > 0) sub.submittedAt else parseDateToMillis("2026-08-25")
                )
                output.add(teacherSubNotif)

                // Student Alert: Exam Result Ready
                val studentResNotifId = "smart_exam_res_${exam.id}_${sub.studentId}"
                val studentResNotif = Notification(
                    id = studentResNotifId,
                    notificationId = studentResNotifId,
                    recipientId = sub.studentId,
                    recipientRole = "student",
                    userId = sub.studentId,
                    targetUserId = sub.studentId,
                    title = "🎯 ظهرت نتيجة اختبارك: ${exam.title}",
                    body = "حصلت على ${sub.score} من ${exam.effectiveMaxScore} (${sub.percentage.toInt()}%) في اختبار \"${exam.title}\". اضغط للاطلاع على تفاصيل الإجابات.",
                    content = "حصلت على ${sub.score} من ${exam.effectiveMaxScore} (${sub.percentage.toInt()}%) في اختبار ${exam.title}.",
                    message = "نتيجة اختبار: ${exam.title}",
                    type = NotificationType.EXAM_RESULT,
                    priority = "HIGH",
                    sectionId = examSectionId,
                    studentId = sub.studentId,
                    studentName = sub.studentName,
                    relatedId = exam.id,
                    relatedItemId = exam.id,
                    referenceId = exam.id,
                    relatedType = "exam",
                    date = "2026-08-25",
                    time = "14:05",
                    sender = "أستاذ المادة",
                    senderId = exam.teacherId,
                    createdAt = if (sub.submittedAt > 0) sub.submittedAt else parseDateToMillis("2026-08-25")
                )
                output.add(studentResNotif)
            }

            // 2. Exam Reminders (📅 تذكير اختبار)
            val candidateStudents = if (exam.isQuranExam) {
                allStudents.filter { it.isQuranStudent }
            } else {
                allStudents.filter { !it.isQuranStudent }
            }

            for (st in candidateStudents) {
                val hasSubmitted = submissionsForExam.any { it.studentId == st.id }
                if (!hasSubmitted) {
                    val remindNotifId = "smart_exam_remind_${exam.id}_${st.id}"
                    val remindNotif = Notification(
                        id = remindNotifId,
                        notificationId = remindNotifId,
                        recipientId = st.id,
                        recipientRole = "student",
                        userId = st.id,
                        targetUserId = st.id,
                        title = "📅 تذكير باختبار: ${exam.title}",
                        body = "موعد الاختبار: ${exam.date.ifBlank { "قريباً" }}. نرجو الاستعداد والمراجعة الجيدة.",
                        content = "موعد اختبار ${exam.title}: ${exam.date}.",
                        message = "تذكير باختبار: ${exam.title}",
                        type = NotificationType.EXAM_REMINDER,
                        priority = "HIGH",
                        sectionId = examSectionId,
                        studentId = st.id,
                        studentName = st.name,
                        relatedId = exam.id,
                        relatedItemId = exam.id,
                        referenceId = exam.id,
                        relatedType = "exam",
                        date = exam.date.ifBlank { "2026-08-26" },
                        time = "09:00",
                        sender = "لجنة الاختبارات",
                        senderId = exam.teacherId,
                        createdAt = parseDateToMillis(exam.date.ifBlank { "2026-08-26" })
                    )
                    output.add(remindNotif)
                }
            }
        }
    }

    /**
     * Generates Assignment notifications & Overdue reminders.
     */
    private suspend fun generateAssignmentSmartAlerts(
        repository: AppRepository,
        allStudents: List<Student>,
        isTeacher: Boolean,
        activeStudentId: String?,
        output: MutableList<Notification>
    ) {
        val assignments = repository.getAssignments().firstOrNull() ?: emptyList()

        for (assign in assignments) {
            val assignSectionId = if (assign.isQuranAssignment) "quran" else "school"
            val targetStudents = if (assign.studentIds.isNotEmpty()) {
                allStudents.filter { assign.studentIds.contains(it.id) }
            } else if (assign.classId.isNotBlank()) {
                allStudents.filter { it.classId == assign.classId || it.classRoom == assign.classRoom }
            } else if (assign.isQuranAssignment) {
                allStudents.filter { it.isQuranStudent }
            } else {
                allStudents.filter { !it.isQuranStudent }
            }

            for (st in targetStudents) {
                // 1. Assignment alert / reminder
                val notifId = "smart_assign_${assign.id}_${st.id}"
                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = st.id,
                    recipientRole = "student",
                    userId = st.id,
                    targetUserId = st.id,
                    title = "📚 تذكير بواجب: ${assign.title}",
                    body = "تم إسناد واجب جديد في مادة ${assign.subject}. موعد التسليم: ${assign.dueDate.ifBlank { "قريباً" }}. يرجى الحل والتسليم في الموعد.",
                    content = "تم إسناد واجب جديد في مادة ${assign.subject}. موعد التسليم: ${assign.dueDate}.",
                    message = "واجب جديد: ${assign.title}",
                    type = NotificationType.ASSIGNMENT_REMINDER,
                    priority = "NORMAL",
                    sectionId = assignSectionId,
                    studentId = st.id,
                    studentName = st.name,
                    relatedId = assign.id,
                    relatedItemId = assign.id,
                    referenceId = assign.id,
                    relatedType = "assignment",
                    date = assign.startDate.ifBlank { "2026-08-20" },
                    time = "10:00",
                    sender = "أستاذ المادة",
                    senderId = assign.teacherId,
                    createdAt = if (assign.createdAt > 0) assign.createdAt else parseDateToMillis("2026-08-20")
                )
                output.add(notif)

                // 2. Overdue Alert if due date passed
                if (assign.dueDate.isNotBlank() && assign.dueDate < "2026-08-25") {
                    val overdueNotifId = "smart_assign_overdue_${assign.id}_${st.id}"
                    val overdueNotif = Notification(
                        id = overdueNotifId,
                        notificationId = overdueNotifId,
                        recipientId = st.id,
                        recipientRole = "student",
                        userId = st.id,
                        targetUserId = st.id,
                        title = "⚠️ واجب متأخر: ${assign.title}",
                        body = "تنبيه: لقد انقضى موعد تسليم واجب \"${assign.title}\" (الموعد: ${assign.dueDate}). يُرجى سرعة التسليم لاستكمال التقييم.",
                        content = "انقضى موعد تسليم واجب ${assign.title}.",
                        message = "واجب متأخر: ${assign.title}",
                        type = NotificationType.ASSIGNMENT_REMINDER,
                        priority = "HIGH",
                        sectionId = assignSectionId,
                        studentId = st.id,
                        studentName = st.name,
                        relatedId = assign.id,
                        relatedItemId = assign.id,
                        referenceId = assign.id,
                        relatedType = "assignment",
                        date = assign.dueDate,
                        time = "23:59",
                        sender = "نظام المتابعة الأكاديمية",
                        senderId = assign.teacherId,
                        createdAt = parseDateToMillis(assign.dueDate)
                    )
                    output.add(overdueNotif)
                }
            }
        }
    }

    /**
     * Generates Follow-up reminders (📋 تذكير متابعة) for students needing support.
     */
    private fun generateFollowUpReminders(
        allStudents: List<Student>,
        output: MutableList<Notification>
    ) {
        val augustEntries = August2026DataManager.augustEntries
        val grouped = augustEntries.groupBy { it.studentId }

        for ((studentId, records) in grouped) {
            val absentCount = records.count { it.attendanceStatus == AttendanceStatus.ABSENT }
            if (absentCount >= 3) {
                val studentName = records.firstOrNull()?.studentName ?: "طالب"
                val notifId = "smart_followup_${studentId}_2026_08"
                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = "teacher",
                    recipientRole = "teacher",
                    title = "📋 تذكير متابعة: $studentName",
                    body = "يُرجى التواصل مع ولي أمر الطالب $studentName للاطمئنان عليه ومتابعة أسباب تكرار الغياب ($absentCount أيام) خلال شهر أغسطس.",
                    content = "تذكير بمتابعة ولي أمر الطالب $studentName.",
                    message = "متابعة ولي أمر: $studentName",
                    type = NotificationType.STUDENT_FOLLOWUP_ALERT,
                    priority = "HIGH",
                    sectionId = "quran",
                    studentId = studentId,
                    studentName = studentName,
                    relatedId = studentId,
                    relatedItemId = studentId,
                    referenceId = studentId,
                    relatedType = "student",
                    date = "2026-08-31",
                    time = "18:30",
                    sender = "مساعد الإدارة المدرسية",
                    senderId = "system",
                    createdAt = parseDateToMillis("2026-08-31")
                )
                output.add(notif)
            }
        }
    }

    /**
     * Generates Announcement notifications for students based on target section/students.
     */
    private suspend fun generateAnnouncementSmartAlerts(
        repository: AppRepository,
        allStudents: List<Student>,
        isTeacher: Boolean,
        activeStudentId: String?,
        output: MutableList<Notification>
    ) {
        val announcements = repository.getAnnouncements().firstOrNull() ?: emptyList()

        for (ann in announcements) {
            val targetStudents = when (ann.targetType) {
                AnnouncementTargetType.ALL_STUDENTS -> {
                    if (ann.sectionId == "quran") {
                        allStudents.filter { it.isQuranStudent }
                    } else if (ann.sectionId == "school") {
                        allStudents.filter { !it.isQuranStudent }
                    } else {
                        allStudents
                    }
                }
                AnnouncementTargetType.SPECIFIC_CLASS -> {
                    val cId = ann.classId.ifBlank { ann.targetId ?: "" }
                    allStudents.filter { it.classId == cId || it.classRoom == cId }
                }
                AnnouncementTargetType.SPECIFIC_STUDENT -> {
                    val sId = ann.studentId.ifBlank { ann.targetId ?: "" }
                    allStudents.filter { it.id == sId }
                }
            }

            for (st in targetStudents) {
                val notifId = "smart_ann_${ann.id}_${st.id}"
                val notif = Notification(
                    id = notifId,
                    notificationId = notifId,
                    recipientId = st.id,
                    recipientRole = "student",
                    userId = st.id,
                    targetUserId = st.id,
                    title = "📢 إعلان جديد: ${ann.title}",
                    body = ann.effectiveBody,
                    content = ann.effectiveBody,
                    message = "إعلان: ${ann.title}",
                    type = NotificationType.NEW_ANNOUNCEMENT,
                    priority = if (ann.priority == "URGENT") "HIGH" else "NORMAL",
                    sectionId = ann.sectionId,
                    studentId = st.id,
                    studentName = st.name,
                    relatedId = ann.id,
                    relatedItemId = ann.id,
                    referenceId = ann.id,
                    relatedType = "announcement",
                    date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(if (ann.createdAt > 0) ann.createdAt else System.currentTimeMillis())),
                    time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(if (ann.createdAt > 0) ann.createdAt else System.currentTimeMillis())),
                    sender = "إدارة المركز / المعلم",
                    senderId = ann.teacherId,
                    createdAt = if (ann.createdAt > 0) ann.createdAt else System.currentTimeMillis()
                )
                output.add(notif)
            }
        }
    }

    private fun parseDateToMillis(dateStr: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            sdf.parse(dateStr)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }
}
