package com.example.data.repository

import com.example.data.source.FirestoreAttendanceDataSource
import com.example.data.source.FirestoreAuditLogDataSource
import com.example.data.source.FirestoreClassDataSource
import com.example.data.source.FirestoreExamDataSource
import com.example.data.source.FirestoreNotificationDataSource
import com.example.data.source.FirestoreQuranDataSource
import com.example.data.source.FirestoreStudentDataSource
import com.example.domain.model.Announcement
import com.example.domain.model.AnnouncementTargetType
import com.example.domain.model.Assignment
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.ClassRoom
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.MemorizationPlanStatus
import com.example.domain.model.Notification
import com.example.domain.model.NotificationSettings
import com.example.domain.model.NotificationType
import com.example.domain.model.Question
import com.example.domain.model.QuranMemorizationPlan
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.Student
import com.example.domain.model.Submission
import com.example.domain.model.ExamStatus
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.util.UUID

class FirestoreAppRepository(
    private val studentDataSource: FirestoreStudentDataSource = FirestoreStudentDataSource(),
    private val classDataSource: FirestoreClassDataSource = FirestoreClassDataSource(),
    private val assignmentDataSource: FirestoreAssignmentDataSource = FirestoreAssignmentDataSource(),
    private val examDataSource: FirestoreExamDataSource = FirestoreExamDataSource(),
    private val attendanceDataSource: FirestoreAttendanceDataSource = FirestoreAttendanceDataSource(),
    private val notificationDataSource: FirestoreNotificationDataSource = FirestoreNotificationDataSource(),
    private val quranDataSource: FirestoreQuranDataSource = FirestoreQuranDataSource(),
    private val reportDataSource: com.example.data.source.FirestoreReportDataSource = com.example.data.source.FirestoreReportDataSource(),
    private val settingsDataSource: com.example.data.source.FirestoreSettingsDataSource = com.example.data.source.FirestoreSettingsDataSource(),
    private val scheduleDataSource: com.example.data.source.FirestoreScheduleDataSource = com.example.data.source.FirestoreScheduleDataSource(),
    private val auditDataSource: FirestoreAuditLogDataSource = FirestoreAuditLogDataSource(),
    private val directMessageDataSource: com.example.data.source.FirestoreDirectMessageDataSource = com.example.data.source.FirestoreDirectMessageDataSource()
) : AppRepository {

    override fun getStudents(): Flow<List<Student>> = studentDataSource.getStudents()

    override fun getStudentById(id: String): Flow<Student?> = studentDataSource.getStudentById(id)

    override suspend fun addStudent(student: Student) {
        studentDataSource.addStudent(student)
        auditDataSource.logAction("ADD_STUDENT", student.id, student.name, "تمت إضافة الطالب: ${student.name}")
    }

    override suspend fun updateStudent(student: Student) {
        studentDataSource.updateStudent(student)
        auditDataSource.logAction("UPDATE_STUDENT", student.id, student.name, "تم تعديل بيانات الطالب: ${student.name}")
    }

    override suspend fun deleteStudent(id: String) {
        studentDataSource.deleteStudent(id)
        auditDataSource.logAction("DELETE_STUDENT", id, "", "تم حذف الطالب (ID: $id)")
    }

    override fun getClassRooms(): Flow<List<ClassRoom>> = classDataSource.getClassRooms()

    override fun getClassRoomById(id: String): Flow<ClassRoom?> = classDataSource.getClassRoomById(id)

    override suspend fun addClassRoom(classRoom: ClassRoom) {
        classDataSource.addClassRoom(classRoom)
    }

    override suspend fun updateClassRoom(classRoom: ClassRoom) {
        classDataSource.updateClassRoom(classRoom)
    }

    override suspend fun deleteClassRoom(id: String) {
        classDataSource.deleteClassRoom(id)
    }

    override fun getAssignments(): Flow<List<Assignment>> = assignmentDataSource.getAssignments()

    override fun getAssignmentById(id: String): Flow<Assignment?> = assignmentDataSource.getAssignmentById(id)

    override suspend fun addAssignment(assignment: Assignment) {
        assignmentDataSource.addAssignment(assignment)
        auditDataSource.logAction("ADD_ASSIGNMENT", assignment.id, assignment.title, "تم إنشاء واجب جديد: ${assignment.title}")
    }

    override suspend fun updateAssignment(assignment: Assignment) {
        assignmentDataSource.updateAssignment(assignment)
    }

    override suspend fun deleteAssignment(id: String) {
        assignmentDataSource.deleteAssignment(id)
    }

    override fun getSubmissionsForAssignment(assignmentId: String): Flow<List<Submission>> = 
        assignmentDataSource.getSubmissionsForAssignment(assignmentId)

    override fun getStudentSubmission(assignmentId: String, studentId: String): Flow<Submission?> = 
        assignmentDataSource.getStudentSubmission(assignmentId, studentId)

    override fun getStudentSubmissions(studentId: String): Flow<List<Submission>> = 
        assignmentDataSource.getStudentSubmissions(studentId)

    override fun getAllSubmissions(): Flow<List<Submission>> = 
        assignmentDataSource.getAllSubmissions()

    override suspend fun updateSubmission(submission: Submission) {
        assignmentDataSource.updateSubmission(submission)
        auditDataSource.logAction("GRADE_ASSIGNMENT", submission.studentId, submission.studentName, "تم تصحيح واجب للطالب: ${submission.studentName}")
    }

    override suspend fun addSubmission(submission: Submission) {
        assignmentDataSource.addSubmission(submission)
    }

    override fun getExams(): Flow<List<Exam>> = examDataSource.getExams()

    override fun getExamById(id: String): Flow<Exam?> = examDataSource.getExamById(id)

    override suspend fun getExamByAccessCode(code: String): Exam? = examDataSource.getExamByAccessCode(code)

    override suspend fun isAccessCodeUnique(code: String, excludeExamId: String): Boolean = 
        examDataSource.isAccessCodeUnique(code, excludeExamId)

    override suspend fun addExam(exam: Exam) {
        examDataSource.addExam(exam)
        auditDataSource.logAction("ADD_EXAM", exam.id, exam.title, "تم إنشاء اختبار جديد: ${exam.title}")
    }

    override suspend fun updateExam(exam: Exam) {
        examDataSource.updateExam(exam)
        auditDataSource.logAction("UPDATE_EXAM", exam.id, exam.title, "تم تعديل الاختبار: ${exam.title}")
    }

    override suspend fun deleteExam(id: String) {
        examDataSource.deleteExam(id)
    }

    override suspend fun duplicateExam(examId: String, newTitle: String?): String {
        if (examId.isBlank()) return ""
        val originalExam = examDataSource.getExamById(examId).firstOrNull() ?: return ""
        val newExamId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val newCode = com.example.domain.util.ExamCodeGenerator.generateUniqueCode(this, newExamId)
        val clonedTitle = if (!newTitle.isNullOrBlank()) newTitle else "نسخة من ${originalExam.title}"

        val clonedExam = originalExam.copy(
            id = newExamId,
            title = clonedTitle,
            status = ExamStatus.DRAFT,
            accessCode = newCode,
            isAccessCodeEnabled = true,
            createdAt = now,
            updatedAt = now
        )

        addExam(clonedExam)

        val originalQuestions = examDataSource.getQuestionsForExam(examId).firstOrNull() ?: emptyList()
        if (originalQuestions.isNotEmpty()) {
            val clonedQuestions = originalQuestions.map { q ->
                q.copy(
                    id = UUID.randomUUID().toString(),
                    examId = newExamId
                )
            }
            updateQuestions(clonedQuestions)
        }

        return newExamId
    }

    override fun getQuestionsForExam(examId: String): Flow<List<Question>> = 
        examDataSource.getQuestionsForExam(examId)

    override suspend fun addQuestion(question: Question) {
        examDataSource.addQuestion(question)
    }

    override suspend fun updateQuestion(question: Question) {
        examDataSource.updateQuestion(question)
    }

    override suspend fun updateQuestions(questions: List<Question>) {
        examDataSource.updateQuestions(questions)
    }

    override suspend fun deleteQuestion(id: String) {
        examDataSource.deleteQuestion(id)
    }

    override fun getQuestionBank(): Flow<List<com.example.domain.model.QuestionBankItem>> =
        examDataSource.getQuestionBank()

    override suspend fun addQuestionBankItem(item: com.example.domain.model.QuestionBankItem) {
        examDataSource.addQuestionBankItem(item)
    }

    override suspend fun updateQuestionBankItem(item: com.example.domain.model.QuestionBankItem) {
        examDataSource.updateQuestionBankItem(item)
    }

    override suspend fun deleteQuestionBankItem(id: String) {
        examDataSource.deleteQuestionBankItem(id)
    }

    override suspend fun addMultipleQuestionBankItems(items: List<com.example.domain.model.QuestionBankItem>) {
        examDataSource.addMultipleQuestionBankItems(items)
    }

    override fun getExamSubmissions(examId: String): Flow<List<ExamSubmission>> = 
        examDataSource.getExamSubmissions(examId)

    override fun getStudentExamSubmissions(studentId: String): Flow<List<ExamSubmission>> = 
        examDataSource.getStudentExamSubmissions(studentId)

    override fun getAllExamSubmissions(): Flow<List<ExamSubmission>> = 
        examDataSource.getAllExamSubmissions()

    override suspend fun saveExamSubmission(submission: ExamSubmission) {
        examDataSource.saveExamSubmission(submission)
    }

    override fun getAttendanceRecords(classRoomId: String, date: String): Flow<List<AttendanceRecord>> = 
        attendanceDataSource.getAttendanceRecords(classRoomId, date)
    
    override fun getAttendanceByClass(classRoomId: String): Flow<List<AttendanceRecord>> = 
        attendanceDataSource.getAttendanceByClass(classRoomId)

    override fun getStudentAttendance(studentId: String): Flow<List<AttendanceRecord>> = 
        attendanceDataSource.getStudentAttendance(studentId)
    
    override fun getAllAttendanceRecords(): Flow<List<AttendanceRecord>> = 
        attendanceDataSource.getAllAttendanceRecords()
    
    override suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {
        attendanceDataSource.saveAttendanceRecords(records)
        if (records.isNotEmpty()) auditDataSource.logAction("UPDATE_ATTENDANCE", records.first().classId, records.first().date, "تم تسجيل/تحديث حضور لتاريخ ${records.first().date}")
    }

    override fun getNotifications(userId: String?): Flow<List<Notification>> = 
        notificationDataSource.getNotifications(userId)

    override suspend fun markNotificationAsRead(id: String) {
        notificationDataSource.markNotificationAsRead(id)
    }

    override suspend fun markAllNotificationsAsRead(userId: String?) {
        notificationDataSource.markAllNotificationsAsRead(userId)
    }

    override suspend fun addNotification(notification: Notification) {
        notificationDataSource.addNotification(notification)
    }

    override suspend fun deleteNotification(id: String) {
        notificationDataSource.deleteNotification(id)
    }

    override suspend fun deleteAllReadNotifications(userId: String?) {
        notificationDataSource.deleteAllReadNotifications(userId)
    }

    override suspend fun sendTargetedNotification(
        title: String,
        body: String,
        type: NotificationType,
        targetType: AnnouncementTargetType,
        targetId: String?,
        relatedType: String,
        relatedItemId: String,
        senderName: String,
        sectionId: String
    ) {
        val now = System.currentTimeMillis()
        val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        val notif = Notification(
            id = java.util.UUID.randomUUID().toString(),
            title = title,
            content = body,
            body = body,
            message = title,
            type = type,
            sectionId = sectionId,
            date = sdfDate.format(java.util.Date(now)),
            time = sdfTime.format(java.util.Date(now)),
            sender = senderName,
            recipientId = targetId ?: "",
            targetId = targetId,
            relatedItemId = relatedItemId,
            relatedType = relatedType,
            createdAt = now
        )
        addNotification(notif)
    }

    override fun getNotificationSettings(userId: String): Flow<NotificationSettings> = 
        notificationDataSource.getNotificationSettings(userId)

    override suspend fun saveNotificationSettings(userId: String, settings: NotificationSettings) {
        notificationDataSource.saveNotificationSettings(userId, settings)
    }

    override fun getAnnouncements(teacherId: String?, studentId: String?, classId: String?): Flow<List<Announcement>> = 
        notificationDataSource.getAnnouncements(teacherId, studentId, classId)

    override fun getAnnouncementById(id: String): Flow<Announcement?> = 
        notificationDataSource.getAnnouncementById(id)

    override suspend fun addAnnouncement(announcement: Announcement) {
        notificationDataSource.addAnnouncement(announcement)
    }

    override suspend fun updateAnnouncement(announcement: Announcement) {
        notificationDataSource.updateAnnouncement(announcement)
    }

    override suspend fun deleteAnnouncement(id: String) {
        notificationDataSource.deleteAnnouncement(id)
    }

    override suspend fun markAnnouncementAsRead(announcementId: String, studentId: String) {
        notificationDataSource.markAnnouncementAsRead(announcementId, studentId)
    }

    override fun getQuranRecitations(teacherId: String?, studentId: String?, classId: String?): Flow<List<QuranRecitationRecord>> =
        quranDataSource.getRecitations(teacherId, studentId, classId)

    override fun getStudentQuranRecitations(studentId: String): Flow<List<QuranRecitationRecord>> =
        quranDataSource.getStudentRecitations(studentId)

    override fun getQuranRecitationById(id: String): Flow<QuranRecitationRecord?> =
        quranDataSource.getRecitationById(id)

    override suspend fun saveQuranRecitation(record: QuranRecitationRecord) {
        quranDataSource.saveRecitationRecord(record)
    }

    override suspend fun deleteQuranRecitation(id: String) {
        quranDataSource.deleteRecitationRecord(id)
    }

    override fun getQuranMemorizationPlans(teacherId: String?, studentId: String?, classId: String?): Flow<List<QuranMemorizationPlan>> =
        quranDataSource.getMemorizationPlans(teacherId, studentId, classId)

    override fun getStudentQuranPlans(studentId: String): Flow<List<QuranMemorizationPlan>> =
        quranDataSource.getStudentPlans(studentId)

    override suspend fun saveQuranMemorizationPlan(plan: QuranMemorizationPlan) {
        quranDataSource.saveMemorizationPlan(plan)
    }

    override suspend fun deleteQuranMemorizationPlan(id: String) {
        quranDataSource.deleteMemorizationPlan(id)
    }

    override suspend fun updateQuranPlanStatus(planId: String, status: MemorizationPlanStatus) {
        quranDataSource.updatePlanStatus(planId, status)
    }

    override fun getSavedReports(teacherId: String?): Flow<List<com.example.domain.model.SavedReport>> =
        reportDataSource.getSavedReports(teacherId)

    override suspend fun saveReport(report: com.example.domain.model.SavedReport) {
        reportDataSource.saveReport(report)
    }

    override suspend fun deleteSavedReport(id: String) {
        reportDataSource.deleteSavedReport(id)
    }

    override fun getInstitutionSettings(): Flow<com.example.domain.model.InstitutionSettings> =
        settingsDataSource.getInstitutionSettings()

    override suspend fun saveInstitutionSettings(settings: com.example.domain.model.InstitutionSettings) {
        settingsDataSource.saveInstitutionSettings(settings)
    }

    override fun getUserProfile(userId: String): Flow<com.example.domain.model.AppUser?> =
        settingsDataSource.getUserProfile(userId)

    override suspend fun updateUserProfile(user: com.example.domain.model.AppUser) {
        settingsDataSource.updateUserProfile(user)
    }

    override fun getAllUsers(teacherId: String): Flow<List<com.example.domain.model.AppUser>> =
        settingsDataSource.getAllUsers(teacherId)

    override suspend fun setUserActiveStatus(userId: String, isActive: Boolean) {
        settingsDataSource.setUserActiveStatus(userId, isActive)
    }

    override fun getStudentNotes(studentId: String): Flow<List<com.example.domain.model.StudentNote>> =
        studentDataSource.getStudentNotes(studentId)

    override suspend fun addStudentNote(note: com.example.domain.model.StudentNote) {
        studentDataSource.addStudentNote(note)
    }

    override suspend fun updateStudentNote(note: com.example.domain.model.StudentNote) {
        studentDataSource.updateStudentNote(note)
    }

    override suspend fun deleteStudentNote(noteId: String) {
        studentDataSource.deleteStudentNote(noteId)
    }

    override fun getScheduleEvents(
        teacherId: String?,
        classId: String?,
        studentId: String?,
        startDate: String?,
        endDate: String?
    ): Flow<List<com.example.domain.model.ScheduleEvent>> =
        scheduleDataSource.getScheduleEvents(teacherId, classId, studentId, startDate, endDate)

    override fun getScheduleEventById(id: String): Flow<com.example.domain.model.ScheduleEvent?> =
        scheduleDataSource.getScheduleEventById(id)

    override suspend fun addScheduleEvent(event: com.example.domain.model.ScheduleEvent) {
        scheduleDataSource.addScheduleEvent(event)
    }

    override suspend fun updateScheduleEvent(event: com.example.domain.model.ScheduleEvent) {
        scheduleDataSource.updateScheduleEvent(event)
    }

    override suspend fun cancelScheduleEvent(id: String, reason: String) {
        scheduleDataSource.cancelScheduleEvent(id, reason)
    }

    override suspend fun deleteScheduleEvent(id: String) {
        scheduleDataSource.deleteScheduleEvent(id)
    }

    override fun getConversations(sectionId: String, teacherId: String): Flow<List<com.example.domain.model.ConversationSummary>> {
        return kotlinx.coroutines.flow.combine(
            directMessageDataSource.getMessages(sectionId),
            studentDataSource.getStudents()
        ) { messages, students ->
            val grouped = messages.groupBy { it.conversationId }
            grouped.map { (convId, msgList) ->
                val sortedMsgs = msgList.sortedBy { it.createdAt }
                val lastMsg = sortedMsgs.lastOrNull()
                val studentId = lastMsg?.studentId ?: ""
                val student = students.find { it.id == studentId }
                val studentName = lastMsg?.studentName ?: student?.name ?: "طالب"
                val studentGrade = student?.grade ?: student?.classRoom ?: ""
                val unreadForTeacher = msgList.count { !it.isRead && it.recipientRole == "TEACHER" }
                val unreadForStudent = msgList.count { !it.isRead && (it.recipientRole == "STUDENT" || it.recipientRole == "PARENT") }
                val isPinned = msgList.any { it.isPinned }
                val isArchived = msgList.all { it.isArchived }

                com.example.domain.model.ConversationSummary(
                    conversationId = convId,
                    sectionId = lastMsg?.sectionId ?: sectionId,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade,
                    lastMessageText = lastMsg?.body ?: "",
                    lastMessageSenderId = lastMsg?.senderId ?: "",
                    lastMessageTime = lastMsg?.createdAt ?: 0L,
                    lastMessageCategory = lastMsg?.category ?: com.example.domain.model.MessageCategory.GENERAL,
                    unreadCountForTeacher = unreadForTeacher,
                    unreadCountForStudent = unreadForStudent,
                    isPinned = isPinned,
                    isArchived = isArchived,
                    totalMessagesCount = msgList.size
                )
            }.sortedWith(
                compareByDescending<com.example.domain.model.ConversationSummary> { it.isPinned }
                    .thenByDescending { it.lastMessageTime }
            )
        }
    }

    override fun getMessagesForConversation(conversationId: String): Flow<List<com.example.domain.model.DirectMessage>> {
        return directMessageDataSource.getMessages("").map { list ->
            list.filter { it.conversationId == conversationId }.sortedBy { it.createdAt }
        }
    }

    override fun getMessagesForStudent(studentId: String, sectionId: String): Flow<List<com.example.domain.model.DirectMessage>> {
        return directMessageDataSource.getMessages(sectionId).map { list ->
            list.filter { it.studentId == studentId }.sortedBy { it.createdAt }
        }
    }

    override suspend fun sendMessage(message: com.example.domain.model.DirectMessage): String {
        val msgId = if (message.id.isNotBlank()) message.id else java.util.UUID.randomUUID().toString()
        val finalMsg = message.copy(
            id = msgId,
            createdAt = if (message.createdAt > 0L) message.createdAt else System.currentTimeMillis()
        )
        directMessageDataSource.saveMessage(finalMsg)
        return msgId
    }

    override suspend fun markMessagesAsRead(conversationId: String, readByRole: String) {
        directMessageDataSource.markMessagesAsRead(conversationId, readByRole)
    }

    override suspend fun togglePinConversation(conversationId: String, isPinned: Boolean) {
        directMessageDataSource.togglePinConversation(conversationId, isPinned)
    }

    override suspend fun toggleArchiveConversation(conversationId: String, isArchived: Boolean) {
        directMessageDataSource.toggleArchiveConversation(conversationId, isArchived)
    }

    override suspend fun deleteMessage(messageId: String) {
        directMessageDataSource.deleteMessage(messageId)
    }

    override fun getSmartTemplates(sectionId: String): List<com.example.domain.model.SmartMessageTemplate> {
        return com.example.domain.model.SmartMessageTemplatesProvider.getTemplates(sectionId)
    }

    override suspend fun purgeAllTeacherLocalData(teacherId: String) {
        // FirestoreAppRepository relies directly on Firestore remote data
    }
}



