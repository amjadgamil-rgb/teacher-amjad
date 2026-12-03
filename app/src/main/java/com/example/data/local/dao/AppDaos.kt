package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    fun getStudentById(id: String): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentByIdDirect(id: String): StudentEntity?

    @Query("SELECT * FROM students ORDER BY name ASC")
    suspend fun getAllStudentsDirect(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE classId = :classId OR classRoom = :classId")
    suspend fun getStudentsByClassDirect(classId: String): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: String)

    @Query("DELETE FROM students WHERE classId = :classId OR classRoom = :classId")
    suspend fun deleteStudentsByClass(classId: String)

    @Query("DELETE FROM students WHERE name = :name AND (studentType = 'quran' OR classId = 'class_quran_rabiah' OR classRoom LIKE '%ربيعة%')")
    suspend fun deleteQuranStudentByName(name: String)

    @Query("SELECT * FROM student_notes WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getNotesForStudent(studentId: String): Flow<List<StudentNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentNote(note: StudentNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentNotes(notes: List<StudentNoteEntity>)

    @Query("DELETE FROM student_notes WHERE id = :id")
    suspend fun deleteStudentNoteById(id: String)

    @Query("DELETE FROM students")
    suspend fun clearAllStudents()

    @Query("DELETE FROM student_notes")
    suspend fun clearAllStudentNotes()
}

@Dao
interface ClassRoomDao {
    @Query("SELECT * FROM classrooms ORDER BY name ASC")
    fun getAllClassRooms(): Flow<List<ClassRoomEntity>>

    @Query("SELECT * FROM classrooms WHERE id = :id LIMIT 1")
    fun getClassRoomById(id: String): Flow<ClassRoomEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassRoom(classRoom: ClassRoomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassRooms(classRooms: List<ClassRoomEntity>)

    @Query("DELETE FROM classrooms WHERE id = :id")
    suspend fun deleteClassRoomById(id: String)

    @Query("DELETE FROM classrooms")
    suspend fun clearAllClassRooms()
}

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM assignments ORDER BY createdAt DESC")
    fun getAllAssignments(): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments WHERE id = :id LIMIT 1")
    fun getAssignmentById(id: String): Flow<AssignmentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(assignment: AssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignments(assignments: List<AssignmentEntity>)

    @Query("DELETE FROM assignments WHERE id = :id")
    suspend fun deleteAssignmentById(id: String)
}

@Dao
interface SubmissionDao {
    @Query("SELECT * FROM submissions WHERE assignmentId = :assignmentId")
    fun getSubmissionsForAssignment(assignmentId: String): Flow<List<SubmissionEntity>>

    @Query("SELECT * FROM submissions WHERE assignmentId = :assignmentId AND studentId = :studentId LIMIT 1")
    fun getStudentSubmission(assignmentId: String, studentId: String): Flow<SubmissionEntity?>

    @Query("SELECT * FROM submissions WHERE studentId = :studentId")
    fun getStudentSubmissions(studentId: String): Flow<List<SubmissionEntity>>

    @Query("SELECT * FROM submissions")
    fun getAllSubmissions(): Flow<List<SubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmission(submission: SubmissionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmissions(submissions: List<SubmissionEntity>)

    @Query("DELETE FROM submissions WHERE id = :id")
    suspend fun deleteSubmissionById(id: String)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY createdAt DESC")
    fun getAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    fun getExamById(id: String): Flow<ExamEntity?>

    @Query("SELECT * FROM exams WHERE accessCode = :code LIMIT 1")
    suspend fun getExamByAccessCodeDirect(code: String): ExamEntity?

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamByIdDirect(id: String): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<ExamEntity>)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExamById(id: String)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE examId = :examId ORDER BY `order` ASC")
    fun getQuestionsForExam(examId: String): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE examId = :examId ORDER BY `order` ASC")
    suspend fun getQuestionsForExamDirect(examId: String): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: QuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestionById(id: String)

    @Query("DELETE FROM questions WHERE examId = :examId")
    suspend fun deleteQuestionsForExam(examId: String)
}

@Dao
interface QuestionBankDao {
    @Query("SELECT * FROM question_bank ORDER BY createdAt DESC")
    fun getQuestionBank(): Flow<List<QuestionBankEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestionBankItem(item: QuestionBankEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestionBankItems(items: List<QuestionBankEntity>)

    @Query("DELETE FROM question_bank WHERE id = :id")
    suspend fun deleteQuestionBankItemById(id: String)
}

@Dao
interface ExamSubmissionDao {
    @Query("SELECT * FROM exam_submissions WHERE examId = :examId")
    fun getExamSubmissions(examId: String): Flow<List<ExamSubmissionEntity>>

    @Query("SELECT * FROM exam_submissions WHERE studentId = :studentId OR uid = :studentId")
    fun getStudentExamSubmissions(studentId: String): Flow<List<ExamSubmissionEntity>>

    @Query("SELECT * FROM exam_submissions")
    fun getAllExamSubmissions(): Flow<List<ExamSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamSubmission(submission: ExamSubmissionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamSubmissions(submissions: List<ExamSubmissionEntity>)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records WHERE date = :date AND (classId = :classRoomId OR classRoomId = :classRoomId OR :classRoomId = '')")
    fun getAttendanceRecords(classRoomId: String, date: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE classId = :classRoomId OR classRoomId = :classRoomId OR :classRoomId = ''")
    fun getAttendanceByClass(classRoomId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId")
    fun getStudentAttendance(studentId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY date DESC")
    fun getAllAttendanceRecords(): Flow<List<AttendanceEntity>>

    @Query("SELECT COUNT(*) FROM attendance_records")
    suspend fun getAttendanceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceRecord(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceRecords(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteAttendanceRecordById(id: String)

    @Query("DELETE FROM attendance_records")
    suspend fun clearAllAttendanceRecords()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE (:userId IS NULL OR userId = :userId OR targetUserId = :userId OR recipientId = :userId OR userId = '' OR targetUserId = '') ORDER BY createdAt DESC")
    fun getNotifications(userId: String?): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE (:userId IS NULL OR userId = :userId OR targetUserId = :userId OR recipientId = :userId)")
    suspend fun markAllNotificationsAsRead(userId: String?)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: String)

    @Query("DELETE FROM notifications WHERE isRead = 1 AND (:userId IS NULL OR userId = :userId OR targetUserId = :userId OR recipientId = :userId)")
    suspend fun deleteAllReadNotifications(userId: String?)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun getAllAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE id = :id LIMIT 1")
    fun getAnnouncementById(id: String): Flow<AnnouncementEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(announcements: List<AnnouncementEntity>)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: String)
}

@Dao
interface QuranDao {
    @Query("SELECT * FROM quran_recitations ORDER BY createdAt DESC")
    fun getAllRecitations(): Flow<List<QuranRecitationEntity>>

    @Query("SELECT COUNT(*) FROM quran_recitations")
    suspend fun getRecitationsCount(): Int

    @Query("SELECT * FROM quran_recitations WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getStudentRecitations(studentId: String): Flow<List<QuranRecitationEntity>>

    @Query("SELECT * FROM quran_recitations WHERE id = :id LIMIT 1")
    fun getRecitationById(id: String): Flow<QuranRecitationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecitation(recitation: QuranRecitationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecitations(recitations: List<QuranRecitationEntity>)

    @Query("DELETE FROM quran_recitations WHERE id = :id")
    suspend fun deleteRecitationById(id: String)

    @Query("DELETE FROM quran_recitations")
    suspend fun clearAllRecitations()

    @Query("SELECT * FROM quran_plans ORDER BY createdAt DESC")
    fun getAllPlans(): Flow<List<QuranPlanEntity>>

    @Query("SELECT * FROM quran_plans WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getStudentPlans(studentId: String): Flow<List<QuranPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: QuranPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<QuranPlanEntity>)

    @Query("DELETE FROM quran_plans WHERE id = :id")
    suspend fun deletePlanById(id: String)

    @Query("DELETE FROM quran_plans")
    suspend fun clearAllPlans()

    @Query("UPDATE quran_plans SET status = :status, updatedAt = :now WHERE id = :planId")
    suspend fun updatePlanStatus(planId: String, status: String, now: Long = System.currentTimeMillis())
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM saved_reports ORDER BY createdAt DESC")
    fun getSavedReports(): Flow<List<SavedReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: SavedReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReports(reports: List<SavedReportEntity>)

    @Query("DELETE FROM saved_reports WHERE id = :id")
    suspend fun deleteReportById(id: String)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedule_events ORDER BY startAt ASC")
    fun getAllScheduleEvents(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedule_events WHERE id = :id LIMIT 1")
    fun getScheduleEventById(id: String): Flow<ScheduleEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleEvent(event: ScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleEvents(events: List<ScheduleEntity>)

    @Query("UPDATE schedule_events SET isCancelled = 1, cancellationReason = :reason, updatedAt = :now WHERE id = :id")
    suspend fun cancelScheduleEvent(id: String, reason: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM schedule_events WHERE id = :id")
    suspend fun deleteScheduleEventById(id: String)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM institution_settings WHERE id = 'general' LIMIT 1")
    fun getInstitutionSettings(): Flow<InstitutionSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstitutionSettings(settings: InstitutionSettingsEntity)

    @Query("SELECT * FROM app_users WHERE id = :userId OR uid = :userId LIMIT 1")
    fun getUserProfile(userId: String): Flow<AppUserEntity?>

    @Query("SELECT * FROM app_users")
    fun getAllUsers(): Flow<List<AppUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: AppUserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<AppUserEntity>)

    @Query("UPDATE app_users SET isActive = :isActive, updatedAt = :now WHERE id = :userId OR uid = :userId")
    suspend fun setUserActiveStatus(userId: String, isActive: Boolean, now: Long = System.currentTimeMillis())
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE status IN ('PENDING', 'FAILED', 'SYNCING') ORDER BY timestamp ASC")
    fun getPendingOperations(): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE status IN ('PENDING', 'FAILED', 'SYNCING') ORDER BY timestamp ASC")
    suspend fun getPendingOperationsDirect(): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status IN ('PENDING', 'FAILED', 'SYNCING')")
    fun getPendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(operation: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, retryCount = retryCount + 1, lastError = :error WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, error: String? = null)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun deleteOperation(id: String)

    @Query("DELETE FROM sync_queue WHERE status = 'SYNCED'")
    suspend fun clearSynced()
}
