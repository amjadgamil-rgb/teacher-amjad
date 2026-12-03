package com.example.domain.repository

import com.example.domain.model.Assignment
import com.example.domain.model.ClassRoom
import com.example.domain.model.Exam
import com.example.domain.model.Student
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    fun getStudents(): Flow<List<Student>>
    fun getStudentsFlow(): Flow<List<Student>> = getStudents()
    fun getStudentById(id: String): Flow<Student?>
    suspend fun addStudent(student: Student)
    suspend fun updateStudent(student: Student)
    suspend fun deleteStudent(id: String)
    
    fun getClassRooms(): Flow<List<ClassRoom>>
    fun getClassRoomById(id: String): Flow<ClassRoom?>
    suspend fun addClassRoom(classRoom: ClassRoom)
    suspend fun updateClassRoom(classRoom: ClassRoom)
    suspend fun deleteClassRoom(id: String)
    
    fun getAssignments(): Flow<List<Assignment>>
    fun getAssignmentById(id: String): Flow<Assignment?>
    suspend fun addAssignment(assignment: Assignment)
    suspend fun updateAssignment(assignment: Assignment)
    suspend fun deleteAssignment(id: String)

    fun getSubmissionsForAssignment(assignmentId: String): Flow<List<com.example.domain.model.Submission>>
    fun getStudentSubmission(assignmentId: String, studentId: String): Flow<com.example.domain.model.Submission?>
    fun getStudentSubmissions(studentId: String): Flow<List<com.example.domain.model.Submission>>
    fun getAllSubmissions(): Flow<List<com.example.domain.model.Submission>>
    suspend fun updateSubmission(submission: com.example.domain.model.Submission)
    suspend fun addSubmission(submission: com.example.domain.model.Submission)
    
    fun getExams(): Flow<List<Exam>>
    fun getExamById(id: String): Flow<Exam?>
    suspend fun getExamByAccessCode(code: String): Exam?
    suspend fun isAccessCodeUnique(code: String, excludeExamId: String = ""): Boolean
    suspend fun addExam(exam: Exam)
    suspend fun updateExam(exam: Exam)
    suspend fun deleteExam(id: String)
    suspend fun duplicateExam(examId: String, newTitle: String? = null): String
    
    fun getQuestionsForExam(examId: String): Flow<List<com.example.domain.model.Question>>
    suspend fun addQuestion(question: com.example.domain.model.Question)
    suspend fun updateQuestion(question: com.example.domain.model.Question)
    suspend fun deleteQuestion(id: String)
    suspend fun updateQuestions(questions: List<com.example.domain.model.Question>)

    // Question Bank
    fun getQuestionBank(): Flow<List<com.example.domain.model.QuestionBankItem>>
    suspend fun addQuestionBankItem(item: com.example.domain.model.QuestionBankItem)
    suspend fun updateQuestionBankItem(item: com.example.domain.model.QuestionBankItem)
    suspend fun deleteQuestionBankItem(id: String)
    suspend fun addMultipleQuestionBankItems(items: List<com.example.domain.model.QuestionBankItem>)

    fun getExamSubmissions(examId: String): Flow<List<com.example.domain.model.ExamSubmission>>
    fun getStudentExamSubmissions(studentId: String): Flow<List<com.example.domain.model.ExamSubmission>>
    fun getAllExamSubmissions(): Flow<List<com.example.domain.model.ExamSubmission>>
    suspend fun saveExamSubmission(submission: com.example.domain.model.ExamSubmission)

    fun getAttendanceRecords(classRoomId: String, date: String): Flow<List<com.example.domain.model.AttendanceRecord>>
    fun getAttendanceByClass(classRoomId: String): Flow<List<com.example.domain.model.AttendanceRecord>>
    fun getStudentAttendance(studentId: String): Flow<List<com.example.domain.model.AttendanceRecord>>
    fun getAllAttendanceRecords(): Flow<List<com.example.domain.model.AttendanceRecord>>
    suspend fun saveAttendanceRecords(records: List<com.example.domain.model.AttendanceRecord>)

    fun getNotifications(userId: String? = null): Flow<List<com.example.domain.model.Notification>>
    suspend fun markNotificationAsRead(id: String)
    suspend fun markAllNotificationsAsRead(userId: String? = null)
    suspend fun addNotification(notification: com.example.domain.model.Notification)
    suspend fun deleteNotification(id: String)
    suspend fun deleteAllReadNotifications(userId: String? = null)
    suspend fun sendTargetedNotification(
        title: String,
        body: String,
        type: com.example.domain.model.NotificationType,
        targetType: com.example.domain.model.AnnouncementTargetType,
        targetId: String? = null,
        relatedType: String = "",
        relatedItemId: String = "",
        senderName: String = "الأستاذ",
        sectionId: String = "quran"
    )
    fun getNotificationSettings(userId: String = ""): Flow<com.example.domain.model.NotificationSettings>
    suspend fun saveNotificationSettings(userId: String = "", settings: com.example.domain.model.NotificationSettings)

    fun getAnnouncements(teacherId: String? = null, studentId: String? = null, classId: String? = null): Flow<List<com.example.domain.model.Announcement>>
    fun getAnnouncementById(id: String): Flow<com.example.domain.model.Announcement?>
    suspend fun addAnnouncement(announcement: com.example.domain.model.Announcement)
    suspend fun updateAnnouncement(announcement: com.example.domain.model.Announcement)
    suspend fun deleteAnnouncement(id: String)
    suspend fun markAnnouncementAsRead(announcementId: String, studentId: String)

    fun getQuranRecitations(teacherId: String? = null, studentId: String? = null, classId: String? = null): Flow<List<com.example.domain.model.QuranRecitationRecord>>
    fun getStudentQuranRecitations(studentId: String): Flow<List<com.example.domain.model.QuranRecitationRecord>>
    fun getQuranRecitationById(id: String): Flow<com.example.domain.model.QuranRecitationRecord?>
    suspend fun saveQuranRecitation(record: com.example.domain.model.QuranRecitationRecord)
    suspend fun deleteQuranRecitation(id: String)

    fun getQuranMemorizationPlans(teacherId: String? = null, studentId: String? = null, classId: String? = null): Flow<List<com.example.domain.model.QuranMemorizationPlan>>
    fun getStudentQuranPlans(studentId: String): Flow<List<com.example.domain.model.QuranMemorizationPlan>>
    suspend fun saveQuranMemorizationPlan(plan: com.example.domain.model.QuranMemorizationPlan)
    suspend fun deleteQuranMemorizationPlan(id: String)
    suspend fun updateQuranPlanStatus(planId: String, status: com.example.domain.model.MemorizationPlanStatus)

    // Saved Reports History
    fun getSavedReports(teacherId: String? = null): Flow<List<com.example.domain.model.SavedReport>>
    suspend fun saveReport(report: com.example.domain.model.SavedReport)
    suspend fun deleteSavedReport(id: String)

    // Institution and User Management Settings
    fun getInstitutionSettings(): Flow<com.example.domain.model.InstitutionSettings>
    suspend fun saveInstitutionSettings(settings: com.example.domain.model.InstitutionSettings)
    fun getUserProfile(userId: String = ""): Flow<com.example.domain.model.AppUser?>
    suspend fun updateUserProfile(user: com.example.domain.model.AppUser)
    fun getAllUsers(teacherId: String = ""): Flow<List<com.example.domain.model.AppUser>>
    suspend fun setUserActiveStatus(userId: String, isActive: Boolean)

    // Student Notes
    fun getStudentNotes(studentId: String): Flow<List<com.example.domain.model.StudentNote>>
    suspend fun addStudentNote(note: com.example.domain.model.StudentNote)
    suspend fun updateStudentNote(note: com.example.domain.model.StudentNote)
    suspend fun deleteStudentNote(noteId: String)

    // Schedule & Daily Tasks
    fun getScheduleEvents(
        teacherId: String? = null,
        classId: String? = null,
        studentId: String? = null,
        startDate: String? = null,
        endDate: String? = null
    ): Flow<List<com.example.domain.model.ScheduleEvent>>
    fun getScheduleEventById(id: String): Flow<com.example.domain.model.ScheduleEvent?>
    suspend fun addScheduleEvent(event: com.example.domain.model.ScheduleEvent)
    suspend fun updateScheduleEvent(event: com.example.domain.model.ScheduleEvent)
    suspend fun cancelScheduleEvent(id: String, reason: String = "")
    suspend fun deleteScheduleEvent(id: String)

    // ================= Communication Center (مركز التواصل والرسائل) =================
    fun getConversations(sectionId: String, teacherId: String = ""): Flow<List<com.example.domain.model.ConversationSummary>>
    fun getMessagesForConversation(conversationId: String): Flow<List<com.example.domain.model.DirectMessage>>
    fun getMessagesForStudent(studentId: String, sectionId: String): Flow<List<com.example.domain.model.DirectMessage>>
    suspend fun sendMessage(message: com.example.domain.model.DirectMessage): String
    suspend fun markMessagesAsRead(conversationId: String, readByRole: String)
    suspend fun togglePinConversation(conversationId: String, isPinned: Boolean)
    suspend fun toggleArchiveConversation(conversationId: String, isArchived: Boolean)
    suspend fun deleteMessage(messageId: String)
    fun getSmartTemplates(sectionId: String): List<com.example.domain.model.SmartMessageTemplate>
    suspend fun purgeAllTeacherLocalData(teacherId: String)
}


