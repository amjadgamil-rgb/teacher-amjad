package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.util.Calendar

fun fastParseEpoch(dateStr: String, timeStr: String = "23:59"): Long {
    if (dateStr.length < 10) return 0L
    return try {
        val y = dateStr.substring(0, 4).toIntOrNull() ?: return 0L
        val m = dateStr.substring(5, 7).toIntOrNull() ?: return 0L
        val d = dateStr.substring(8, 10).toIntOrNull() ?: return 0L
        val h = if (timeStr.length >= 2) timeStr.substring(0, 2).toIntOrNull() ?: 23 else 23
        val min = if (timeStr.length >= 5) timeStr.substring(3, 5).toIntOrNull() ?: 59 else 59
        
        val cal = Calendar.getInstance()
        cal.set(y, m - 1, d, h, min, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    } catch (e: Exception) {
        0L
    }
}

@Immutable
data class Student(
    val id: String = "",
    val name: String = "",
    val grade: String = "",
    val classRoom: String = "",
    val parentName: String = "",
    val phone: String = "",
    val email: String = "",
    val notes: String = "",
    val averageScore: Double = 0.0,
    val status: StudentStatus = StudentStatus.ACTIVE,
    val avatarUrl: String? = null,
    val uid: String? = null,
    val studentNumber: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val studentType: String = "school", // "quran" or "school"
    val createdAt: Long = 0L
) {
    val isQuranStudent: Boolean
        get() = studentType.equals("quran", ignoreCase = true) ||
                classRoom.contains("حلقة", ignoreCase = true) ||
                classRoom.contains("ربيعة", ignoreCase = true) ||
                grade.contains("حلقة", ignoreCase = true) ||
                grade.contains("قرآن", ignoreCase = true)

    val isSchoolStudent: Boolean get() = !isQuranStudent

    val sectionDisplayName: String
        get() = if (isQuranStudent) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"

    val studentTypeLabel: String
        get() = if (isQuranStudent) "طالب حلقة تحفيظ" else "طالب مدرسة حكومية"
}

enum class StudentStatus(val title: String) {
    ACTIVE("نشط"),
    INACTIVE("غير نشط"),
    SUSPENDED("موقوف")
}

@Immutable
data class StudentNote(
    val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val teacherName: String = "الأستاذ أمجد",
    val text: String = "",
    val content: String = "",
    val date: String = "",
    val time: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val effectiveText: String get() = text.ifBlank { content }
}

@Immutable
data class ClassRoom(
    val id: String = "",
    val name: String = "",
    val grade: String = "",
    val description: String = "",
    val studentCount: Int = 0,
    val averageScore: Double = 0.0,
    val teacherId: String = "",
    val teacherName: String = "الأستاذ أمجد",
    val academicYear: String = "1447/1448 هـ",
    val status: ClassStatus = ClassStatus.ACTIVE,
    val createdAt: Long = 0L
)

enum class ClassStatus(val title: String) {
    ACTIVE("نشط"),
    INACTIVE("غير نشط")
}

enum class SubmissionType(val title: String, val description: String) {
    TEXT("إجابة نصية فقط", "يكتب الطالب الإجابة مباشرة داخل التطبيق"),
    FILE("رفع ملف", "يرفع الطالب ملف للحل (مستند، PDF، إلخ)"),
    IMAGE("رفع صورة", "يرفع الطالب صورة من المعرض أو يصور الحل بالكاميرا"),
    TEXT_AND_FILE("إجابة نصية + مرفق (صورة أو ملف)", "يتيح للطالب كتابة نص وإرفاق ملفات أو صور")
}

@Immutable
data class Assignment(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val instructions: String = "",
    val subject: String = "",
    val grade: String = "",
    val classRoom: String = "",
    val classId: String = "",
    val sectionId: String = "", // "quran" or "school"
    val assignmentType: String = "واجب دراسي", // "حفظ", "مراجعة", "واجب كتابي", "واجب دراسي", "أخرى"
    val teacherId: String = "",
    val studentIds: List<String> = emptyList(),
    val startDate: String = "",
    val startTime: String = "",
    val dueDate: String = "",
    val dueTime: String = "23:59",
    val startAt: String = "",
    val dueAt: String = "",
    val status: AssignmentStatus = AssignmentStatus.DRAFT,
    val submissionType: SubmissionType = SubmissionType.TEXT_AND_FILE,
    val maxScore: Int = 100,
    val totalScore: Int = 100,
    val totalStudents: Int = 0,
    val submittedCount: Int = 0,
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachments: List<String> = emptyList(),
    val preventLateSubmission: Boolean = false,
    val allowResubmission: Boolean = false,
    val reminderOption: String = "NONE", // "NONE", "BEFORE_24H", "BEFORE_12H", "BEFORE_1H"
    val publishedAt: Long = 0L,
    val dueTimestamp: Long = 0L,
    val startTimestamp: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isQuranAssignment: Boolean
        get() = sectionId == "quran" || sectionId == "QURAN_CIRCLE" ||
                subject.contains("قرآن") || subject.contains("تجويد") || subject.contains("حلقة") ||
                classRoom.contains("حلقة") || classRoom.contains("ربيعة") ||
                assignmentType == "حفظ" || assignmentType == "مراجعة"

    val isSchoolAssignment: Boolean
        get() = !isQuranAssignment

    val sectionDisplayName: String
        get() = if (isQuranAssignment) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"

    val assignmentTypeDisplay: String
        get() = assignmentType.ifBlank { "واجب دراسي" }

    val completionRate: Double get() = if (totalStudents > 0) submittedCount.toDouble() / totalStudents.toDouble() else 0.0
    val isPublished: Boolean get() = status == AssignmentStatus.PUBLISHED || status == AssignmentStatus.ACTIVE
    val isDraft: Boolean get() = status == AssignmentStatus.DRAFT
    val isClosed: Boolean get() = status == AssignmentStatus.CLOSED || status == AssignmentStatus.COMPLETED
    val effectiveMaxScore: Int get() = if (maxScore > 0) maxScore else totalScore

    val allowsText: Boolean get() = submissionType == SubmissionType.TEXT || submissionType == SubmissionType.TEXT_AND_FILE
    val allowsFile: Boolean get() = submissionType == SubmissionType.FILE || submissionType == SubmissionType.TEXT_AND_FILE
    val allowsImage: Boolean get() = submissionType == SubmissionType.IMAGE || submissionType == SubmissionType.TEXT_AND_FILE

    val effectiveDueTimestamp: Long
        get() {
            if (dueTimestamp > 0L) return dueTimestamp
            if (dueDate.isBlank()) return 0L
            return fastParseEpoch(dueDate, dueTime)
        }

    val isExpired: Boolean get() {
        if (isClosed) return false
        val due = effectiveDueTimestamp
        return if (due > 0L) System.currentTimeMillis() > due else false
    }
    
    val isExpiringSoon: Boolean get() {
        if (isClosed || isDraft) return false
        val due = effectiveDueTimestamp
        if (due <= 0L) return false
        val diff = due - System.currentTimeMillis()
        return diff in 0..(24 * 60 * 60 * 1000L)
    }
}

enum class AssignmentStatus {
    DRAFT, PUBLISHED, ACTIVE, CLOSED, COMPLETED
}

@Immutable
data class Submission(
    val id: String = "",
    val assignmentId: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val studentName: String = "",
    val answer: String = "",
    val textAnswer: String = "",
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachments: List<String> = emptyList(),
    val fileType: String = "",
    val status: SubmissionStatus = SubmissionStatus.NOT_SUBMITTED,
    val isLate: Boolean = false,
    val score: Int? = null,
    val shortRating: String = "", // ممتاز، جيد جداً، جيد، مقبول، يحتاج متابعة
    val notes: String = "",
    val feedback: String = "",
    val teacherFeedback: String = "",
    val submittedAt: Long = 0L,
    val gradedAt: Long = 0L
) {
    val effectiveAnswer: String get() = answer.ifBlank { textAnswer }
    val effectiveFeedback: String get() = feedback.ifBlank { teacherFeedback.ifBlank { notes } }
}

enum class SubmissionStatus {
    NOT_STARTED, NOT_SUBMITTED, IN_PROGRESS, SUBMITTED, LATE, GRADED
}

enum class ExamContext(
    val id: String,
    val title: String,
    val shortName: String,
    val iconEmoji: String
) {
    QURAN_CIRCLE(
        id = "quran",
        title = "حلقة ربيعة بن كعب الأسلمي",
        shortName = "حلقة ربيعة",
        iconEmoji = "🕌"
    ),
    SCHOOL(
        id = "school",
        title = "المدرسة الحكومية",
        shortName = "المدرسة الحكومية",
        iconEmoji = "🏫"
    ),
    ALL(
        id = "all",
        title = "جميع الأقسام",
        shortName = "الكل",
        iconEmoji = "📋"
    );

    val isQuran: Boolean get() = this == QURAN_CIRCLE
    val isSchool: Boolean get() = this == SCHOOL

    companion object {
        fun fromId(id: String?): ExamContext {
            return when {
                id.isNullOrBlank() || id.equals("all", ignoreCase = true) -> ALL
                id.equals("quran", ignoreCase = true) || id.contains("حلقة") || id.contains("ربيعة") -> QURAN_CIRCLE
                else -> SCHOOL
            }
        }
    }
}

@Immutable
data class Exam(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val grade: String = "",
    val classRoom: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val studentType: String = "school", // "quran" or "school"
    val examContext: String = "", // "quran" or "school"
    val date: String = "",
    val startDate: String = "",
    val startTime: String = "08:00",
    val endDate: String = "",
    val endTime: String = "09:00",
    val durationMinutes: Int = 30,
    val totalQuestions: Int = 0,
    val maxScore: Int = 0,
    val totalScore: Int = 0,
    val status: ExamStatus = ExamStatus.DRAFT,
    val studentsCount: Int = 30,
    val allowReview: Boolean = true,
    val allowedAttempts: Int = 1,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val accessCode: String = "",
    val isAccessCodeEnabled: Boolean = true
) {
    val effectiveMaxScore: Int get() = if (totalScore > 0) totalScore else if (maxScore > 0) maxScore else 100
    val effectiveExamContext: ExamContext
        get() = if (examContext.isNotBlank()) ExamContext.fromId(examContext)
                else if (isQuranExam) ExamContext.QURAN_CIRCLE
                else ExamContext.SCHOOL

    val isQuranExam: Boolean
        get() = examContext.equals("quran", ignoreCase = true) ||
                studentType.equals("quran", ignoreCase = true) ||
                subject.contains("قرآن", ignoreCase = true) ||
                subject.contains("تجويد", ignoreCase = true) ||
                classRoom.contains("حلقة", ignoreCase = true) ||
                classRoom.contains("ربيعة", ignoreCase = true) ||
                grade.contains("حلقة", ignoreCase = true)
    val isSchoolExam: Boolean get() = !isQuranExam
    val isOralExam: Boolean get() = isQuranExam || title.contains("شفهي") || description.contains("شفهي")
    val sectionBadge: String get() = if (isQuranExam) "🕌 حلقة ربيعة" else "🏫 مدرسة حكومية"
}

enum class ExamStatus {
    DRAFT, PUBLISHED, CLOSED, UPCOMING, IN_PROGRESS, COMPLETED
}

@Immutable
data class Question(
    val id: String = "",
    val examId: String = "",
    val text: String = "",
    val type: QuestionType = QuestionType.MULTIPLE_CHOICE,
    val points: Int = 1,
    val options: List<String> = emptyList(), // For MULTIPLE_CHOICE
    val correctAnswer: String = "", // Holds correct option, or True/False, or empty for essay
    val order: Int = 0,
    val instructions: String = "" // Optional instructions for essay or complex questions
) {
    val questionText: String get() = text
    val isEssay: Boolean get() = type == QuestionType.ESSAY || type == QuestionType.SHORT_ANSWER
}

enum class QuestionType {
    MULTIPLE_CHOICE, TRUE_FALSE, SHORT_ANSWER, ESSAY
}

enum class QuestionDifficulty {
    EASY, MEDIUM, HARD
}

@Immutable
data class QuestionBankItem(
    val id: String = "",
    val teacherId: String = "",
    val text: String = "",
    val type: QuestionType = QuestionType.MULTIPLE_CHOICE,
    val points: Int = 1,
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val subject: String = "",
    val grade: String = "",
    val topic: String = "",
    val difficulty: QuestionDifficulty = QuestionDifficulty.MEDIUM,
    val createdAt: Long = 0L
)

@Immutable
data class ExamSubmission(
    val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val studentId: String = "",
    val uid: String = "",
    val teacherId: String = "",
    val studentName: String = "",
    val studentType: String = "school",
    val examContext: String = "",
    val score: Int = 0,
    val percentage: Double = 0.0,
    val status: ExamSubmissionStatus = ExamSubmissionStatus.NOT_TAKEN,
    val answers: Map<String, String> = emptyMap(),
    val questionScores: Map<String, Int> = emptyMap(),
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val unansweredCount: Int = 0,
    val attempts: Int = 1,
    val needsGrading: Boolean = false,
    val manualGradingRequired: Boolean = false,
    val gradingStatus: String = "AUTO_GRADED",
    val teacherNotes: String = "",
    val teacherFeedback: String = "",
    val tabSwitches: Int = 0,
    val startedAt: Long = 0L,
    val submittedAt: Long = 0L,
    val gradedAt: Long = 0L,
    val examCode: String = ""
) {
    val maxScore: Int get() = if (percentage > 0.0) ((score * 100) / percentage).toInt().coerceAtLeast(score) else if (score > 0) score else 100
    val isPendingGrading: Boolean get() = manualGradingRequired || needsGrading || gradingStatus == "NEEDS_GRADING" || gradingStatus == "يحتاج تصحيح"
    val isFullyGraded: Boolean get() = !isPendingGrading
    val effectiveTeacherNotes: String get() = teacherNotes.ifBlank { teacherFeedback }
    val isQuranSubmission: Boolean get() = studentType.equals("quran", ignoreCase = true) || examContext.equals("quran", ignoreCase = true)
    val isSchoolSubmission: Boolean get() = !isQuranSubmission
    val sectionBadge: String get() = if (isQuranSubmission) "🕌 حلقة ربيعة" else "🏫 مدرسة حكومية"
}

enum class ExamSubmissionStatus {
    NOT_TAKEN, IN_PROGRESS, COMPLETED, EXHAUSTED
}

enum class AttendanceStatus {
    PRESENT, ABSENT, LATE, EXCUSED
}

enum class UserRole(val title: String) {
    TEACHER("أستاذ / معلم"),
    STUDENT("طالب"),
    ADMIN("مسؤول نظام"),
    UNASSIGNED("غير محدد")
}

@Immutable
data class AppUser(
    val id: String = "",
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
    val role: UserRole = UserRole.STUDENT,
    val isActive: Boolean = true,
    val isTeacher: Boolean = false,
    val classId: String = "",
    val className: String = "",
    val studentNumber: String = "",
    val notes: String = "",
    val teacherId: String = "",
    val studentType: String = "school", // "quran" or "school"
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val effectiveUid: String get() = uid.ifBlank { id }
    val isTeacherOrAdmin: Boolean get() = role == UserRole.TEACHER || role == UserRole.ADMIN || isTeacher
    val isQuranStudent: Boolean
        get() = studentType.equals("quran", ignoreCase = true) ||
                className.contains("حلقة", ignoreCase = true) ||
                className.contains("ربيعة", ignoreCase = true)
    val isSchoolStudent: Boolean get() = !isQuranStudent && !isTeacherOrAdmin
}

@Immutable
data class InstitutionSettings(
    val id: String = "general",
    val schoolName: String = "التعليم المدرسي",
    val circleName: String = "حلقة ربيعة بن كعب الأسلمي",
    val academicYear: String = "1447/1448 هـ",
    val teacherName: String = "الأستاذ أمجد",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val logoUrl: String = "",
    val updatedAt: Long = 0L
)

@Immutable
data class AttendanceRecord(
    val id: String = "",
    val attendanceId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val classRoomId: String = "",
    val teacherId: String = "",
    val studentType: String = "school", // "quran" or "school"
    val date: String = "",
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val checkInTime: String = "",
    val note: String = "",
    val notes: String = "",
    val modifiedBy: String = "",
    val previousStatus: AttendanceStatus? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isQuranAttendance: Boolean
        get() = studentType.equals("quran", ignoreCase = true) ||
                classRoomId.contains("حلقة", ignoreCase = true) ||
                classRoomId.contains("ربيعة", ignoreCase = true) ||
                classId.contains("حلقة", ignoreCase = true) ||
                classId.contains("ربيعة", ignoreCase = true)
}

enum class NotificationType {
    // Standard Canonical Types
    ASSIGNMENT,
    EXAM,
    ATTENDANCE,
    RECITATION,
    REMINDER,
    RESULT,
    SYSTEM,

    // Specific Domain Subtypes
    NEW_EXAM,
    NEW_ASSIGNMENT,
    NEW_ANNOUNCEMENT,
    EXAM_RESULT,
    EXAM_REMINDER,
    ASSIGNMENT_REMINDER,
    ADMINISTRATIVE,
    QURAN_RECITATION,
    QURAN_PLAN_REMINDER,
    QURAN_ACHIEVEMENT,
    SUBMISSION_RECEIVED,
    STUDENT_FOLLOWUP_ALERT,

    // Smart Alert Types
    RECURRENT_ABSENCE,
    LOW_ACTIVITY,
    SPECIAL_ACHIEVEMENT,
    MONTHLY_REPORT,
    FOLLOW_UP
}

@Immutable
data class Notification(
    val id: String = "",
    val notificationId: String = "",
    val recipientId: String = "",
    val recipientRole: String = "", // "teacher", "student"
    val title: String = "",
    val content: String = "",
    val message: String = "",
    val body: String = "",
    val type: NotificationType = NotificationType.NEW_ANNOUNCEMENT,
    val date: String = "",
    val time: String = "",
    val sender: String = "",
    val senderId: String = "",
    val teacherId: String = "",
    val userId: String = "",
    val targetUserId: String = "", // Target user who receives this notification
    val studentId: String = "",
    val studentName: String = "",
    val sectionId: String = "", // "quran", "school", "all"
    val priority: String = "NORMAL", // "HIGH", "MEDIUM", "LOW", "URGENT", "NORMAL"
    val isRead: Boolean = false,
    val targetId: String? = null, // Class ID or specific id related to target type
    val relatedId: String? = null,
    val relatedItemId: String? = null, // Exam ID, Assignment ID, etc.
    val referenceId: String = "",
    val relatedType: String = "", // "announcement", "exam", "assignment", "attendance", "quran", "student", "result", "report"
    val expiresAt: Long = 0L,
    val createdAt: Long = 0L
) {
    val displayBody: String get() = body.ifBlank { content.ifBlank { message } }
    val effectiveRecipientId: String get() = recipientId.ifBlank { targetUserId.ifBlank { userId } }
    val effectiveReferenceId: String get() = referenceId.ifBlank { relatedItemId ?: relatedId ?: "" }
}

enum class AnnouncementTargetType {
    ALL_STUDENTS, SPECIFIC_CLASS, SPECIFIC_STUDENT
}

enum class AnnouncementStatus {
    DRAFT, PUBLISHED
}

@Immutable
data class Announcement(
    val id: String = "",
    val announcementId: String = "",
    val title: String = "",
    val body: String = "",
    val content: String = "",
    val sectionId: String = "quran", // "quran" or "school"
    val targetType: AnnouncementTargetType = AnnouncementTargetType.ALL_STUDENTS,
    val targetStudents: List<String> = emptyList(), // Specific student IDs
    val targetId: String? = null, // Class ID or Student ID
    val classId: String = "",
    val studentId: String = "",
    val priority: String = "NORMAL", // "NORMAL" ("عادي"), "IMPORTANT" ("مهم"), "URGENT" ("عاجل")
    val type: String = "عام", // e.g. "عام", "تذكير", "هام", "إداري", "واجب", "اختبار"
    val date: String = "",
    val time: String = "",
    val createdBy: String = "",
    val teacherId: String = "",
    val isPinned: Boolean = false,
    val status: AnnouncementStatus = AnnouncementStatus.PUBLISHED,
    val expiryDate: String = "",
    val expiresAt: Long = 0L,
    val publishedAt: Long = 0L,
    val readByStudentIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val effectiveBody: String get() = body.ifBlank { content }

    val isQuranAnnouncement: Boolean
        get() = sectionId.equals("quran", ignoreCase = true) ||
                sectionId.equals("QURAN_CIRCLE", ignoreCase = true) ||
                sectionId.contains("حلقة") || sectionId.contains("ربيعة")

    val isSchoolAnnouncement: Boolean
        get() = !isQuranAnnouncement

    val sectionDisplayName: String
        get() = if (isQuranAnnouncement) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"

    val isUrgent: Boolean
        get() = priority.equals("URGENT", ignoreCase = true) || priority == "عاجل"

    val isImportant: Boolean
        get() = priority.equals("IMPORTANT", ignoreCase = true) || priority == "مهم"

    val isNormal: Boolean
        get() = !isUrgent && !isImportant

    val priorityDisplayName: String
        get() = when {
            isUrgent -> "عاجل"
            isImportant -> "مهم"
            else -> "عادي"
        }

    fun isReadBy(studentId: String): Boolean {
        if (studentId.isBlank()) return false
        return readByStudentIds.contains(studentId)
    }

    val readCount: Int get() = readByStudentIds.size
}

@Immutable
data class NotificationSettings(
    val assignmentsEnabled: Boolean = true,
    val examsEnabled: Boolean = true,
    val attendanceEnabled: Boolean = true,
    val quranEnabled: Boolean = true,
    val announcementsEnabled: Boolean = true,
    val recurrentAbsenceEnabled: Boolean = true,
    val lowActivityEnabled: Boolean = true,
    val achievementsEnabled: Boolean = true,
    val reportsEnabled: Boolean = true,
    val doNotDisturb: Boolean = false,
    val absenceThresholdDays: Int = 3
)

@Immutable
data class Result(
    val examId: String,
    val studentId: String,
    val studentName: String,
    val score: Int,
    val maxScore: Int
) {
    val percentage: Double get() = if (maxScore > 0) (score.toDouble() / maxScore.toDouble()) * 100.0 else 0.0
}

enum class RecitationType(val displayName: String) {
    NEW_MEMORIZATION("حفظ جديد"),
    REVISION("مراجعة"),
    CONSOLIDATION("تثبيت")
}

enum class PerformanceLevel(val displayName: String) {
    EXCELLENT("ممتاز"),
    VERY_GOOD("جيد جداً"),
    GOOD("جيد"),
    ACCEPTABLE("مقبول"),
    NEEDS_FOLLOW_UP("يحتاج إلى مراجعة");

    companion object {
        fun fromScore(score: Int): PerformanceLevel {
            val clamped = score.coerceIn(0, 100)
            return when {
                clamped >= 90 -> EXCELLENT
                clamped >= 80 -> VERY_GOOD
                clamped >= 70 -> GOOD
                clamped >= 60 -> ACCEPTABLE
                else -> NEEDS_FOLLOW_UP
            }
        }
    }
}

enum class QuranErrorCategory(val displayName: String) {
    MEMORIZATION("خطأ في الحفظ"),
    FORGETTING("نسيان"),
    PROMPTING("تلقين"),
    TAJWEED("خطأ تجويدي"),
    PRONUNCIATION("خطأ في النطق"),
    MAD("خطأ في المد"),
    GHUNNAH("خطأ في الغنة"),
    MAKHARIJ("خطأ في مخارج الحروف"),
    TASHKEEL("خطأ في التشكيل"),
    WAQF("خطأ في الوقف والابتداء"),
    OTHER("خطأ آخر")
}

@Immutable
data class QuranDetailedError(
    val id: String = "",
    val ayah: Int = 1,
    val errorType: String = "خطأ في الحفظ",
    val description: String = "",
    val note: String = ""
)

@Immutable
data class RecitationErrorBreakdown(
    val memorizationErrors: Int = 0,
    val tajweedErrors: Int = 0,
    val tashkeelErrors: Int = 0,
    val waqfErrors: Int = 0,
    val recitationErrors: Int = 0,
    val pronunciationErrors: Int = 0,
    val forgettingErrors: Int = 0,
    val promptingErrors: Int = 0,
    val madErrors: Int = 0,
    val ghunnahErrors: Int = 0,
    val otherErrors: Int = 0
) {
    val totalErrors: Int get() = memorizationErrors + tajweedErrors + tashkeelErrors + waqfErrors +
            recitationErrors + pronunciationErrors + forgettingErrors + promptingErrors + madErrors + ghunnahErrors + otherErrors
}

@Immutable
data class QuranRecitationRecord(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val juz: Int = 1,
    val surahNumber: Int = 1,
    val surahName: String = "",
    val surah: String = "",
    val fromAyah: Int = 1,
    val toAyah: Int = 1,
    val type: RecitationType = RecitationType.NEW_MEMORIZATION,
    val date: String = "",
    val score: Int = 100,
    val performanceLevel: PerformanceLevel = PerformanceLevel.EXCELLENT,
    val memorizationErrors: Int = 0,
    val tajweedErrors: Int = 0,
    val recitationErrors: Int = 0,
    val waqfErrors: Int = 0,
    val errorBreakdown: RecitationErrorBreakdown = RecitationErrorBreakdown(),
    val detailedErrors: List<QuranDetailedError> = emptyList(),
    val totalErrors: Int = 0,
    val notes: String = "",
    val teacherNotes: String = "",
    val planId: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val effectiveSurahName: String get() = surahName.ifBlank { surah.ifBlank { "سورة" } }
    val effectiveNotes: String get() = teacherNotes.ifBlank { notes }
    val ayahsCount: Int get() = (toAyah - fromAyah + 1).coerceAtLeast(1)
    val percentage: Double get() = score.toDouble()
}

enum class MemorizationPlanStatus(val displayName: String) {
    NOT_STARTED("لم تبدأ"),
    IN_PROGRESS("جارية"),
    COMPLETED("مكتملة"),
    DELAYED("متأخرة"),
    PAUSED("متوقفة")
}

@Immutable
data class QuranMemorizationPlan(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val surahNumber: Int = 1,
    val surahName: String = "",
    val fromAyah: Int = 1,
    val toAyah: Int = 1,
    val startDate: String = "",
    val expectedDate: String = "",
    val completedDate: String? = null,
    val weeklyGoal: String = "", // e.g. "5 آيات أسبوعياً" or "نصف وجه"
    val monthlyGoal: String = "", // e.g. "20 آية شهرياً" or "وجهين"
    val targetAyahsCount: Int = 0,
    val type: RecitationType = RecitationType.NEW_MEMORIZATION,
    val status: MemorizationPlanStatus = MemorizationPlanStatus.NOT_STARTED,
    val teacherNotes: String = "",
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val ayahsCount: Int get() = if (targetAyahsCount > 0) targetAyahsCount else (toAyah - fromAyah + 1).coerceAtLeast(1)
    val effectiveNotes: String get() = teacherNotes.ifBlank { notes }
}

enum class ReportType(val title: String) {
    STUDENT("تقرير طالب"),
    CLASS("تقرير فصل"),
    ATTENDANCE("تقرير الحضور"),
    ASSIGNMENTS("تقرير الواجبات"),
    EXAMS("تقرير الاختبارات"),
    QURAN("تقرير القرآن والتسميع"),
    ACADEMIC("التقرير الأكاديمي الشامل")
}

@Immutable
data class SavedReport(
    val id: String = "",
    val teacherId: String = "",
    val title: String = "",
    val type: ReportType = ReportType.ACADEMIC,
    val targetId: String = "",
    val targetName: String = "",
    val period: String = "",
    val summaryText: String = "",
    val overallScore: Float = 0f,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class ScheduleEventType(val displayName: String, val iconName: String) {
    QURAN_CIRCLE("حلقة حفظ", "MenuBook"),
    REVISION("مراجعة", "AutoStories"),
    RECITATION("تسميع", "RecordVoiceOver"),
    EXAM("اختبار", "Quiz"),
    ASSIGNMENT("واجب", "Assignment"),
    ACTIVITY("نشاط", "SportsEsports"),
    OTHER("موعد آخر", "EventNote")
}

enum class ScheduleStatus(val displayName: String) {
    UPCOMING("قادم"),
    ONGOING("جارٍ الآن"),
    COMPLETED("منتهٍ"),
    CANCELLED("ملغى")
}

@Immutable
data class ScheduleEvent(
    val id: String = "",
    val teacherId: String = "",
    val teacherName: String = "الأستاذ أمجد",
    val title: String = "",
    val description: String = "",
    val type: ScheduleEventType = ScheduleEventType.QURAN_CIRCLE,
    val classId: String = "",
    val className: String = "",
    val studentIds: List<String> = emptyList(),
    val date: String = "", // "yyyy-MM-dd"
    val startTime: String = "16:00", // "HH:mm"
    val endTime: String = "17:00", // "HH:mm"
    val startAt: Long = 0L,
    val endAt: Long = 0L,
    val visibleToStudents: Boolean = true,
    val reminderEnabled: Boolean = true,
    val reminderMinutes: Int = 30, // 10, 30, 60, 1440 (1 day)
    val relatedType: String = "", // "exam", "assignment", "quran", ""
    val relatedId: String = "", // linked examId or assignmentId
    val relatedTitle: String = "",
    val isCancelled: Boolean = false,
    val cancellationReason: String = "",
    val locationOrLink: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun calculateStatus(now: Long = System.currentTimeMillis()): ScheduleStatus {
        if (isCancelled) return ScheduleStatus.CANCELLED
        val effectiveStart = if (startAt > 0L) startAt else parseToEpoch(date, startTime)
        val effectiveEnd = if (endAt > 0L) endAt else parseToEpoch(date, endTime)
        
        return when {
            now < effectiveStart -> ScheduleStatus.UPCOMING
            now in effectiveStart..effectiveEnd -> ScheduleStatus.ONGOING
            else -> ScheduleStatus.COMPLETED
        }
    }

    val computedStatus: ScheduleStatus get() = calculateStatus()

    companion object {
        fun parseToEpoch(dateStr: String, timeStr: String): Long {
            if (dateStr.isBlank()) return System.currentTimeMillis()
            val effectiveTime = timeStr.ifBlank { "00:00" }
            val epoch = fastParseEpoch(dateStr, effectiveTime)
            return if (epoch > 0L) epoch else System.currentTimeMillis()
        }
    }
}

// =========================================================================
// 📨 مركز التواصل والرسائل (TEACHER COMMUNICATION CENTER MODELS)
// =========================================================================

enum class MessageCategory(val displayName: String, val iconEmoji: String) {
    GENERAL("عام", "💬"),
    ATTENDANCE_ALERT("تنبيه غياب ومواظبة", "🚨"),
    QURAN_PROGRESS("متابعة قرآن وتسميع", "📖"),
    EXAM_RESULT("نتيجة اختبار وتقييم", "📝"),
    ASSIGNMENT_REMINDER("تذكير بواجب دراسي", "📚"),
    COMMENDATION("شكر وتقدير وتميز", "🌟"),
    BEHAVIORAL("ملاحظة سلوكية وتربوية", "📌"),
    URGENT_ADMINISTRATIVE("إداري عاجل", "⚡");

    companion object {
        fun fromString(value: String): MessageCategory {
            return try {
                valueOf(value.uppercase())
            } catch (e: Exception) {
                GENERAL
            }
        }
    }
}

enum class MessagePriority(val displayName: String) {
    NORMAL("عادي"),
    IMPORTANT("مهم"),
    URGENT("عاجل");

    companion object {
        fun fromString(value: String): MessagePriority {
            return try {
                valueOf(value.uppercase())
            } catch (e: Exception) {
                NORMAL
            }
        }
    }
}

@Immutable
data class DirectMessage(
    val id: String = "",
    val conversationId: String = "",
    val sectionId: String = "quran", // "quran" or "school"
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "TEACHER", // "TEACHER", "STUDENT", "PARENT"
    val recipientId: String = "",
    val recipientName: String = "",
    val recipientRole: String = "STUDENT", // "STUDENT", "PARENT", "TEACHER"
    val studentId: String = "",
    val studentName: String = "",
    val title: String = "",
    val body: String = "",
    val category: MessageCategory = MessageCategory.GENERAL,
    val priority: MessagePriority = MessagePriority.NORMAL,
    val relatedType: String = "", // "exam", "report", "recitation", "attendance", "assignment", ""
    val relatedId: String = "",
    val relatedTitle: String = "",
    val isRead: Boolean = false,
    val readAt: Long = 0L,
    val isStarred: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val date: String = "",
    val time: String = "",
    val createdAt: Long = 0L
) {
    val isFromTeacher: Boolean get() = senderRole.equals("TEACHER", ignoreCase = true)
    val isFromStudentOrParent: Boolean get() = !isFromTeacher
}

@Immutable
data class ConversationSummary(
    val conversationId: String = "",
    val sectionId: String = "quran", // "quran" or "school"
    val studentId: String = "",
    val studentName: String = "",
    val studentGrade: String = "",
    val studentAvatarUrl: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageTime: Long = 0L,
    val lastMessageCategory: MessageCategory = MessageCategory.GENERAL,
    val unreadCountForTeacher: Int = 0,
    val unreadCountForStudent: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val totalMessagesCount: Int = 0
)

@Immutable
data class SmartMessageTemplate(
    val id: String,
    val title: String,
    val category: MessageCategory,
    val templateBody: String,
    val defaultPriority: MessagePriority = MessagePriority.NORMAL,
    val applicableSection: String = "all" // "quran", "school", "all"
)




