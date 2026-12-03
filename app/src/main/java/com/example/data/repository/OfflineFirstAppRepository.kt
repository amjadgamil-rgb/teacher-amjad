package com.example.data.repository

import android.util.Log
import com.example.data.local.AmjadAppDatabase
import com.example.data.local.entity.*
import com.example.data.source.FirestoreAuditLogDataSource
import com.example.data.source.FirestoreExamDataSource
import com.example.data.source.FirestoreNotificationDataSource
import com.example.data.sync.SyncManager
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.util.ExamCodeGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class OfflineFirstAppRepository(
    private val database: AmjadAppDatabase,
    private val syncManager: SyncManager,
    private val auditDataSource: FirestoreAuditLogDataSource = FirestoreAuditLogDataSource(),
    private val examDataSource: FirestoreExamDataSource = FirestoreExamDataSource(),
    private val notificationDataSource: FirestoreNotificationDataSource = FirestoreNotificationDataSource(),
    private val directMessageDataSource: com.example.data.source.FirestoreDirectMessageDataSource = com.example.data.source.FirestoreDirectMessageDataSource()
) : AppRepository {

    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

    // ================= HOT SHARED STREAMS FOR ZERO-LATENCY TAB SWITCHING =================
    private val sharedStudentsFlow: Flow<List<Student>> =
        database.studentDao().getAllStudents()
            .distinctUntilChanged()
            .map { list -> list.filter { !it.id.startsWith("std_quran_") }.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedClassRoomsFlow: Flow<List<ClassRoom>> =
        database.classRoomDao().getAllClassRooms()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedAssignmentsFlow: Flow<List<Assignment>> =
        database.assignmentDao().getAllAssignments()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedSubmissionsFlow: Flow<List<Submission>> =
        database.submissionDao().getAllSubmissions()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedExamsFlow: Flow<List<Exam>> =
        database.examDao().getAllExams()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedQuestionBankFlow: Flow<List<QuestionBankItem>> =
        database.questionBankDao().getQuestionBank()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedExamSubmissionsFlow: Flow<List<ExamSubmission>> =
        database.examSubmissionDao().getAllExamSubmissions()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedAttendanceFlow: Flow<List<AttendanceRecord>> =
        database.attendanceDao().getAllAttendanceRecords()
            .distinctUntilChanged()
            .map { list ->
                list.filter { !it.studentId.startsWith("std_quran_") }
                    .map { it.toDomain() }
                    .distinctBy { "${it.studentId}_${it.date}" }
            }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedAnnouncementsFlow: Flow<List<Announcement>> =
        database.announcementDao().getAllAnnouncements()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedQuranRecitationsFlow: Flow<List<QuranRecitationRecord>> =
        database.quranDao().getAllRecitations()
            .distinctUntilChanged()
            .map { list -> list.filter { !it.studentId.startsWith("std_quran_") }.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedQuranPlansFlow: Flow<List<QuranMemorizationPlan>> =
        database.quranDao().getAllPlans()
            .distinctUntilChanged()
            .map { list -> list.filter { !it.studentId.startsWith("std_quran_") }.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedSavedReportsFlow: Flow<List<SavedReport>> =
        database.reportDao().getSavedReports()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    private val sharedInstitutionSettingsFlow: Flow<InstitutionSettings> =
        database.settingsDao().getInstitutionSettings()
            .distinctUntilChanged()
            .map { it?.toDomain() ?: InstitutionSettings() }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(60_000), replay = 1)

    @Volatile
    private var isExamRemoteListenerStarted = false

    // ================= STUDENTS =================
    override fun getStudents(): Flow<List<Student>> = sharedStudentsFlow

    override fun getStudentById(id: String): Flow<Student?> =
        database.studentDao().getStudentById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun addStudent(student: Student) {
        val studentId = if (student.id.isNotBlank()) student.id else UUID.randomUUID().toString()
        val finalStudent = student.copy(
            id = studentId,
            createdAt = if (student.createdAt > 0L) student.createdAt else System.currentTimeMillis()
        )
        val entity = StudentEntity.fromDomain(finalStudent)
        database.studentDao().insertStudent(entity)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "STUDENT",
            operation = "UPSERT",
            entityId = studentId,
            payloadJson = studentToJson(finalStudent),
            description = "إضافة طالب: ${finalStudent.name}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try { auditDataSource.logAction("ADD_STUDENT", finalStudent.id, finalStudent.name, "تمت إضافة الطالب: ${finalStudent.name}") } catch (e: Exception) {}
        }
    }

    override suspend fun updateStudent(student: Student) {
        if (student.id.isBlank()) return
        val entity = StudentEntity.fromDomain(student)
        database.studentDao().insertStudent(entity)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "STUDENT",
            operation = "UPSERT",
            entityId = student.id,
            payloadJson = studentToJson(student),
            description = "تعديل بيانات الطالب: ${student.name}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try { auditDataSource.logAction("UPDATE_STUDENT", student.id, student.name, "تم تعديل بيانات الطالب: ${student.name}") } catch (e: Exception) {}
        }
    }

    override suspend fun deleteStudent(id: String) {
        if (id.isBlank()) return
        database.studentDao().deleteStudentById(id)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "STUDENT",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف طالب (ID: $id)"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try { auditDataSource.logAction("DELETE_STUDENT", id, "", "تم حذف الطالب (ID: $id)") } catch (e: Exception) {}
        }
    }

    // ================= STUDENT NOTES =================
    override fun getStudentNotes(studentId: String): Flow<List<StudentNote>> =
        database.studentDao().getNotesForStudent(studentId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun addStudentNote(note: StudentNote) {
        val noteId = if (note.id.isNotBlank()) note.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        val finalNote = note.copy(
            id = noteId,
            date = note.date.ifBlank { sdfDate.format(java.util.Date(now)) },
            time = note.time.ifBlank { sdfTime.format(java.util.Date(now)) },
            createdAt = if (note.createdAt > 0L) note.createdAt else now,
            updatedAt = now
        )
        database.studentDao().insertStudentNote(StudentNoteEntity.fromDomain(finalNote))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "STUDENT_NOTE",
            operation = "UPSERT",
            entityId = noteId,
            payloadJson = studentNoteToJson(finalNote),
            description = "إضافة ملاحظة للطالب"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateStudentNote(note: StudentNote) {
        if (note.id.isBlank()) return
        val finalNote = note.copy(updatedAt = System.currentTimeMillis())
        database.studentDao().insertStudentNote(StudentNoteEntity.fromDomain(finalNote))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "STUDENT_NOTE",
            operation = "UPSERT",
            entityId = note.id,
            payloadJson = studentNoteToJson(finalNote),
            description = "تعديل ملاحظة الطالب"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteStudentNote(noteId: String) {
        if (noteId.isBlank()) return
        database.studentDao().deleteStudentNoteById(noteId)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "STUDENT_NOTE",
            operation = "DELETE",
            entityId = noteId,
            payloadJson = "",
            description = "حذف ملاحظة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= CLASSROOMS =================
    override fun getClassRooms(): Flow<List<ClassRoom>> = sharedClassRoomsFlow

    override fun getClassRoomById(id: String): Flow<ClassRoom?> =
        database.classRoomDao().getClassRoomById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun addClassRoom(classRoom: ClassRoom) {
        val cid = if (classRoom.id.isNotBlank()) classRoom.id else UUID.randomUUID().toString()
        val finalClass = classRoom.copy(
            id = cid,
            createdAt = if (classRoom.createdAt > 0L) classRoom.createdAt else System.currentTimeMillis()
        )
        database.classRoomDao().insertClassRoom(ClassRoomEntity.fromDomain(finalClass))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "CLASS",
            operation = "UPSERT",
            entityId = cid,
            payloadJson = classRoomToJson(finalClass),
            description = "إضافة فصل: ${finalClass.name}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateClassRoom(classRoom: ClassRoom) {
        if (classRoom.id.isBlank()) return
        database.classRoomDao().insertClassRoom(ClassRoomEntity.fromDomain(classRoom))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "CLASS",
            operation = "UPSERT",
            entityId = classRoom.id,
            payloadJson = classRoomToJson(classRoom),
            description = "تعديل فصل: ${classRoom.name}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteClassRoom(id: String) {
        if (id.isBlank()) return
        database.classRoomDao().deleteClassRoomById(id)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "CLASS",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف فصل"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= ASSIGNMENTS =================
    override fun getAssignments(): Flow<List<Assignment>> = sharedAssignmentsFlow

    override fun getAssignmentById(id: String): Flow<Assignment?> =
        database.assignmentDao().getAssignmentById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun addAssignment(assignment: Assignment) {
        val aid = if (assignment.id.isNotBlank()) assignment.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val finalAssignment = assignment.copy(
            id = aid,
            createdAt = if (assignment.createdAt > 0L) assignment.createdAt else now,
            updatedAt = now
        )
        database.assignmentDao().insertAssignment(AssignmentEntity.fromDomain(finalAssignment))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ASSIGNMENT",
            operation = "UPSERT",
            entityId = aid,
            payloadJson = assignmentToJson(finalAssignment),
            description = "إنشاء واجب: ${finalAssignment.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()

        scope.launch {
            try {
                auditDataSource.logAction("ADD_ASSIGNMENT", aid, finalAssignment.title, "تم إنشاء واجب جديد: ${finalAssignment.title}")
            } catch (e: Exception) {}

            try {
                val targetStudents = if (finalAssignment.classId.isNotBlank()) {
                    database.studentDao().getStudentsByClassDirect(finalAssignment.classId)
                } else {
                    database.studentDao().getAllStudentsDirect()
                }
                val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val dStr = sdfDate.format(java.util.Date(now))
                val tStr = sdfTime.format(java.util.Date(now))

                for (student in targetStudents) {
                    val nid = "notif_assign_${aid}_${student.id}"
                    val notif = Notification(
                        id = nid,
                        notificationId = nid,
                        recipientId = student.id,
                        recipientRole = "student",
                        title = "واجب جديد: ${finalAssignment.title}",
                        body = "تم إضافة واجب جديد في مادة ${finalAssignment.subject.ifBlank { "التربية الإسلامية" }}",
                        content = "تم إضافة واجب جديد في مادة ${finalAssignment.subject.ifBlank { "التربية الإسلامية" }}",
                        message = "واجب جديد: ${finalAssignment.title}",
                        type = NotificationType.ASSIGNMENT,
                        date = dStr,
                        time = tStr,
                        sender = "الأستاذ",
                        senderId = finalAssignment.teacherId,
                        userId = student.id,
                        targetUserId = student.id,
                        isRead = false,
                        targetId = finalAssignment.classId,
                        relatedItemId = aid,
                        referenceId = aid,
                        relatedType = "assignment",
                        createdAt = now
                    )
                    addNotification(notif)
                }
            } catch (e: Exception) {}
        }
    }

    override suspend fun updateAssignment(assignment: Assignment) {
        if (assignment.id.isBlank()) return
        val finalAssignment = assignment.copy(updatedAt = System.currentTimeMillis())
        database.assignmentDao().insertAssignment(AssignmentEntity.fromDomain(finalAssignment))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ASSIGNMENT",
            operation = "UPSERT",
            entityId = assignment.id,
            payloadJson = assignmentToJson(finalAssignment),
            description = "تعديل واجب: ${assignment.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteAssignment(id: String) {
        if (id.isBlank()) return
        database.assignmentDao().deleteAssignmentById(id)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ASSIGNMENT",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف واجب"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= SUBMISSIONS =================
    override fun getSubmissionsForAssignment(assignmentId: String): Flow<List<Submission>> =
        database.submissionDao().getSubmissionsForAssignment(assignmentId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun getStudentSubmission(assignmentId: String, studentId: String): Flow<Submission?> =
        database.submissionDao().getStudentSubmission(assignmentId, studentId)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override fun getStudentSubmissions(studentId: String): Flow<List<Submission>> =
        database.submissionDao().getStudentSubmissions(studentId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun getAllSubmissions(): Flow<List<Submission>> = sharedSubmissionsFlow

    override suspend fun addSubmission(submission: Submission) {
        val sid = if (submission.id.isNotBlank()) submission.id else UUID.randomUUID().toString()
        val finalSubmission = submission.copy(
            id = sid,
            submittedAt = if (submission.submittedAt > 0L) submission.submittedAt else System.currentTimeMillis()
        )
        database.submissionDao().insertSubmission(SubmissionEntity.fromDomain(finalSubmission))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SUBMISSION",
            operation = "UPSERT",
            entityId = sid,
            payloadJson = submissionToJson(finalSubmission),
            description = "تسليم واجب: ${finalSubmission.studentName}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateSubmission(submission: Submission) {
        if (submission.id.isBlank()) return
        database.submissionDao().insertSubmission(SubmissionEntity.fromDomain(submission))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SUBMISSION",
            operation = "UPSERT",
            entityId = submission.id,
            payloadJson = submissionToJson(submission),
            description = "تصحيح واجب: ${submission.studentName}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try { auditDataSource.logAction("GRADE_ASSIGNMENT", submission.studentId, submission.studentName, "تم تصحيح واجب للطالب: ${submission.studentName}") } catch (e: Exception) {}

            try {
                if (submission.studentId.isNotBlank()) {
                    val now = System.currentTimeMillis()
                    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val nid = "notif_grade_sub_${submission.id}_${submission.gradedAt.takeIf { it > 0 } ?: now}"
                    val scoreText = if (submission.score != null) "${submission.score} درجة" else submission.shortRating.ifBlank { "تم التقييم" }
                    val notif = Notification(
                        id = nid,
                        notificationId = nid,
                        recipientId = submission.studentId,
                        recipientRole = "student",
                        title = "تم تقييم الواجب",
                        body = "تم تصحيح واجبك بنجاح. النتيجة: $scoreText",
                        content = "تم تصحيح واجبك بنجاح. النتيجة: $scoreText",
                        message = "تم تقييم الواجب",
                        type = NotificationType.RESULT,
                        date = sdfDate.format(java.util.Date(now)),
                        time = sdfTime.format(java.util.Date(now)),
                        sender = "الأستاذ",
                        senderId = submission.teacherId,
                        userId = submission.studentId,
                        targetUserId = submission.studentId,
                        isRead = false,
                        relatedItemId = submission.assignmentId,
                        referenceId = submission.assignmentId,
                        relatedType = "assignment",
                        createdAt = now
                    )
                    addNotification(notif)
                }
            } catch (e: Exception) {}
        }
    }

    // ================= EXAMS =================
    override fun getExams(): Flow<List<Exam>> {
        if (!isExamRemoteListenerStarted) {
            isExamRemoteListenerStarted = true
            scope.launch {
                try {
                    examDataSource.getExams().collect { list ->
                        if (list.isNotEmpty()) {
                            database.examDao().insertExams(list.map { ExamEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) {}
            }
        }
        return sharedExamsFlow
    }

    override fun getExamById(id: String): Flow<Exam?> {
        if (id.isNotBlank()) {
            scope.launch {
                try {
                    examDataSource.getExamById(id).firstOrNull()?.let { exam ->
                        database.examDao().insertExam(ExamEntity.fromDomain(exam))
                    }
                } catch (e: Exception) {}
            }
        }
        return database.examDao().getExamById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun getExamByAccessCode(code: String): Exam? {
        val clean = code.trim()
        if (clean.isBlank()) return null
        
        // 1. Check local Room first
        val local = database.examDao().getExamByAccessCodeDirect(clean)?.toDomain()
        if (local != null) return local

        // 2. Fallback to Firestore
        val remote = examDataSource.getExamByAccessCode(clean)
        if (remote != null) {
            database.examDao().insertExam(ExamEntity.fromDomain(remote))
        }
        return remote
    }

    override suspend fun isAccessCodeUnique(code: String, excludeExamId: String): Boolean {
        val clean = code.trim()
        if (clean.isBlank()) return false
        val localExam = database.examDao().getExamByAccessCodeDirect(clean)?.toDomain()
        if (localExam != null && localExam.id != excludeExamId && localExam.status != ExamStatus.CLOSED) {
            return false
        }
        return examDataSource.isAccessCodeUnique(clean, excludeExamId)
    }

    override suspend fun addExam(exam: Exam) {
        val eid = if (exam.id.isNotBlank()) exam.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val finalExam = exam.copy(
            id = eid,
            createdAt = if (exam.createdAt > 0L) exam.createdAt else now,
            updatedAt = now
        )
        database.examDao().insertExam(ExamEntity.fromDomain(finalExam))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "EXAM",
            operation = "UPSERT",
            entityId = eid,
            payloadJson = examToJson(finalExam),
            description = "إنشاء اختبار: ${finalExam.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try { auditDataSource.logAction("ADD_EXAM", eid, finalExam.title, "تم إنشاء اختبار جديد: ${finalExam.title}") } catch (e: Exception) {}

            if (finalExam.status == ExamStatus.PUBLISHED) {
                try {
                    val targetStudents = if (finalExam.classId.isNotBlank()) {
                        database.studentDao().getStudentsByClassDirect(finalExam.classId)
                    } else {
                        database.studentDao().getAllStudentsDirect()
                    }
                    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val dStr = sdfDate.format(java.util.Date(now))
                    val tStr = sdfTime.format(java.util.Date(now))

                    for (student in targetStudents) {
                        val nid = "notif_exam_${eid}_${student.id}"
                        val notif = Notification(
                            id = nid,
                            notificationId = nid,
                            recipientId = student.id,
                            recipientRole = "student",
                            title = "اختبار جديد: ${finalExam.title}",
                            body = "تم نشر اختبار جديد ويمكنك البدء الآن في مادة ${finalExam.subject.ifBlank { "التربية الإسلامية" }}",
                            content = "تم نشر اختبار جديد ويمكنك البدء الآن",
                            message = "اختبار جديد: ${finalExam.title}",
                            type = NotificationType.EXAM,
                            date = dStr,
                            time = tStr,
                            sender = "الأستاذ",
                            senderId = finalExam.teacherId,
                            userId = student.id,
                            targetUserId = student.id,
                            isRead = false,
                            targetId = finalExam.classId,
                            relatedItemId = eid,
                            referenceId = eid,
                            relatedType = "exam",
                            createdAt = now
                        )
                        addNotification(notif)
                    }
                } catch (e: Exception) {}
            }
        }
    }

    override suspend fun updateExam(exam: Exam) {
        if (exam.id.isBlank()) return
        val finalExam = exam.copy(updatedAt = System.currentTimeMillis())
        database.examDao().insertExam(ExamEntity.fromDomain(finalExam))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "EXAM",
            operation = "UPSERT",
            entityId = exam.id,
            payloadJson = examToJson(finalExam),
            description = "تعديل اختبار: ${exam.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try { auditDataSource.logAction("UPDATE_EXAM", exam.id, exam.title, "تم تعديل الاختبار: ${exam.title}") } catch (e: Exception) {}

            if (finalExam.status == ExamStatus.PUBLISHED) {
                try {
                    val targetStudents = if (finalExam.classId.isNotBlank()) {
                        database.studentDao().getStudentsByClassDirect(finalExam.classId)
                    } else {
                        database.studentDao().getAllStudentsDirect()
                    }
                    val now = System.currentTimeMillis()
                    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val dStr = sdfDate.format(java.util.Date(now))
                    val tStr = sdfTime.format(java.util.Date(now))

                    for (student in targetStudents) {
                        val nid = "notif_exam_${finalExam.id}_${student.id}"
                        val notif = Notification(
                            id = nid,
                            notificationId = nid,
                            recipientId = student.id,
                            recipientRole = "student",
                            title = "اختبار متاح: ${finalExam.title}",
                            body = "تم نشر اختبار جديد وجاهز للإجابة",
                            content = "تم نشر اختبار جديد وجاهز للإجابة",
                            message = "اختبار متاح: ${finalExam.title}",
                            type = NotificationType.EXAM,
                            date = dStr,
                            time = tStr,
                            sender = "الأستاذ",
                            senderId = finalExam.teacherId,
                            userId = student.id,
                            targetUserId = student.id,
                            isRead = false,
                            targetId = finalExam.classId,
                            relatedItemId = finalExam.id,
                            referenceId = finalExam.id,
                            relatedType = "exam",
                            createdAt = now
                        )
                        addNotification(notif)
                    }
                } catch (e: Exception) {}
            }
        }
    }

    override suspend fun deleteExam(id: String) {
        if (id.isBlank()) return
        database.examDao().deleteExamById(id)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "EXAM",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف اختبار"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun duplicateExam(examId: String, newTitle: String?): String {
        if (examId.isBlank()) return ""
        val originalExam = database.examDao().getExamByIdDirect(examId)?.toDomain()
            ?: examDataSource.getExamById(examId).firstOrNull()
            ?: return ""

        val newExamId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val newCode = ExamCodeGenerator.generateUniqueCode(this, newExamId)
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

        // Duplicate questions
        val originalQuestions = try {
            database.questionDao().getQuestionsForExamDirect(examId).map { it.toDomain() }
                .ifEmpty { examDataSource.getQuestionsForExam(examId).firstOrNull() ?: emptyList() }
        } catch (e: Exception) {
            emptyList()
        }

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

    // ================= QUESTIONS =================
    override fun getQuestionsForExam(examId: String): Flow<List<Question>> {
        if (examId.isNotBlank()) {
            scope.launch {
                try {
                    examDataSource.getQuestionsForExam(examId).firstOrNull()?.let { list ->
                        if (list.isNotEmpty()) {
                            database.questionDao().insertQuestions(list.map { QuestionEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) {}
            }
        }
        return database.questionDao().getQuestionsForExam(examId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun addQuestion(question: Question) {
        val qid = if (question.id.isNotBlank()) question.id else UUID.randomUUID().toString()
        val finalQ = question.copy(id = qid)
        database.questionDao().insertQuestion(QuestionEntity.fromDomain(finalQ))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QUESTION",
            operation = "UPSERT",
            entityId = qid,
            payloadJson = questionToJson(finalQ),
            description = "إضافة سؤال اختبار"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateQuestion(question: Question) {
        if (question.id.isBlank()) return
        database.questionDao().insertQuestion(QuestionEntity.fromDomain(question))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QUESTION",
            operation = "UPSERT",
            entityId = question.id,
            payloadJson = questionToJson(question),
            description = "تعديل سؤال اختبار"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateQuestions(questions: List<Question>) {
        if (questions.isEmpty()) return
        database.questionDao().insertQuestions(questions.map { QuestionEntity.fromDomain(it) })
        questions.forEach { q ->
            val syncOp = SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = "QUESTION",
                operation = "UPSERT",
                entityId = q.id,
                payloadJson = questionToJson(q),
                description = "تحديث أسئلة اختبار"
            )
            database.syncQueueDao().enqueue(syncOp)
        }
        syncManager.triggerSync()
    }

    override suspend fun deleteQuestion(id: String) {
        if (id.isBlank()) return
        database.questionDao().deleteQuestionById(id)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QUESTION",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف سؤال"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= QUESTION BANK =================
    override fun getQuestionBank(): Flow<List<QuestionBankItem>> = sharedQuestionBankFlow

    override suspend fun addQuestionBankItem(item: QuestionBankItem) {
        val qid = if (item.id.isNotBlank()) item.id else UUID.randomUUID().toString()
        val finalItem = item.copy(id = qid, createdAt = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis())
        database.questionBankDao().insertQuestionBankItem(QuestionBankEntity.fromDomain(finalItem))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QUESTION_BANK",
            operation = "UPSERT",
            entityId = qid,
            payloadJson = questionBankItemToJson(finalItem),
            description = "إضافة لبنك الأسئلة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateQuestionBankItem(item: QuestionBankItem) {
        if (item.id.isBlank()) return
        database.questionBankDao().insertQuestionBankItem(QuestionBankEntity.fromDomain(item))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QUESTION_BANK",
            operation = "UPSERT",
            entityId = item.id,
            payloadJson = questionBankItemToJson(item),
            description = "تعديل بنك الأسئلة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteQuestionBankItem(id: String) {
        if (id.isBlank()) return
        database.questionBankDao().deleteQuestionBankItemById(id)

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QUESTION_BANK",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف من بنك الأسئلة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun addMultipleQuestionBankItems(items: List<QuestionBankItem>) {
        if (items.isEmpty()) return
        val mapped = items.map {
            val qid = if (it.id.isNotBlank()) it.id else UUID.randomUUID().toString()
            it.copy(id = qid, createdAt = if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis())
        }
        database.questionBankDao().insertQuestionBankItems(mapped.map { QuestionBankEntity.fromDomain(it) })
        mapped.forEach { item ->
            val syncOp = SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = "QUESTION_BANK",
                operation = "UPSERT",
                entityId = item.id,
                payloadJson = questionBankItemToJson(item),
                description = "إضافة متعددة لبنك الأسئلة"
            )
            database.syncQueueDao().enqueue(syncOp)
        }
        syncManager.triggerSync()
    }

    // ================= EXAM SUBMISSIONS =================
    override fun getExamSubmissions(examId: String): Flow<List<ExamSubmission>> =
        database.examSubmissionDao().getExamSubmissions(examId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun getStudentExamSubmissions(studentId: String): Flow<List<ExamSubmission>> =
        database.examSubmissionDao().getStudentExamSubmissions(studentId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun getAllExamSubmissions(): Flow<List<ExamSubmission>> = sharedExamSubmissionsFlow

    override suspend fun saveExamSubmission(submission: ExamSubmission) {
        val sid = if (submission.id.isNotBlank()) submission.id else UUID.randomUUID().toString()
        val finalSubmission = submission.copy(
            id = sid,
            submittedAt = if (submission.submittedAt > 0L) submission.submittedAt else System.currentTimeMillis()
        )
        database.examSubmissionDao().insertExamSubmission(ExamSubmissionEntity.fromDomain(finalSubmission))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "EXAM_SUBMISSION",
            operation = "UPSERT",
            entityId = sid,
            payloadJson = examSubmissionToJson(finalSubmission),
            description = "تسليم اختبار للطالب: ${finalSubmission.studentName}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()

        if (finalSubmission.studentId.isNotBlank()) {
            scope.launch {
                try {
                    val now = System.currentTimeMillis()
                    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val nid = "notif_exam_res_${finalSubmission.examId}_${finalSubmission.studentId}"
                    val notif = Notification(
                        id = nid,
                        notificationId = nid,
                        recipientId = finalSubmission.studentId,
                        recipientRole = "student",
                        title = "ظهرت نتيجة الاختبار",
                        body = "حصلت على ${finalSubmission.score} من ${finalSubmission.maxScore} (${finalSubmission.percentage.toInt()}%) في ${finalSubmission.examTitle}",
                        content = "حصلت على ${finalSubmission.score} من ${finalSubmission.maxScore} (${finalSubmission.percentage.toInt()}%)",
                        message = "نتيجة اختبار: ${finalSubmission.examTitle}",
                        type = NotificationType.RESULT,
                        date = sdfDate.format(java.util.Date(now)),
                        time = sdfTime.format(java.util.Date(now)),
                        sender = "نظام الاختبارات",
                        senderId = finalSubmission.teacherId,
                        userId = finalSubmission.studentId,
                        targetUserId = finalSubmission.studentId,
                        isRead = false,
                        relatedItemId = finalSubmission.examId,
                        referenceId = finalSubmission.examId,
                        relatedType = "result",
                        createdAt = now
                    )
                    addNotification(notif)
                } catch (e: Exception) {}
            }
        }
    }

    // ================= ATTENDANCE =================
    override fun getAttendanceRecords(classRoomId: String, date: String): Flow<List<AttendanceRecord>> =
        database.attendanceDao().getAttendanceRecords(classRoomId, date)
            .distinctUntilChanged()
            .map { list ->
                list.filter { !it.studentId.startsWith("std_quran_") }
                    .map { it.toDomain() }
                    .distinctBy { "${it.studentId}_${it.date}" }
            }
            .flowOn(Dispatchers.Default)

    override fun getAttendanceByClass(classRoomId: String): Flow<List<AttendanceRecord>> =
        database.attendanceDao().getAttendanceByClass(classRoomId)
            .distinctUntilChanged()
            .map { list ->
                list.filter { !it.studentId.startsWith("std_quran_") }
                    .map { it.toDomain() }
                    .distinctBy { "${it.studentId}_${it.date}" }
            }
            .flowOn(Dispatchers.Default)

    override fun getStudentAttendance(studentId: String): Flow<List<AttendanceRecord>> =
        database.attendanceDao().getStudentAttendance(studentId)
            .distinctUntilChanged()
            .map { list ->
                list.filter { !it.studentId.startsWith("std_quran_") }
                    .map { it.toDomain() }
                    .distinctBy { "${it.studentId}_${it.date}" }
            }
            .flowOn(Dispatchers.Default)

    override fun getAllAttendanceRecords(): Flow<List<AttendanceRecord>> = sharedAttendanceFlow

    override suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {
        if (records.isEmpty()) return
        val now = System.currentTimeMillis()
        val finalRecords = records.map { r ->
            val id = "${r.studentId}_${r.date}"
            r.copy(
                id = id,
                attendanceId = id,
                classId = r.classId.ifBlank { r.classRoomId },
                classRoomId = r.classRoomId.ifBlank { r.classId },
                createdAt = if (r.createdAt > 0L) r.createdAt else now,
                updatedAt = now
            )
        }
        database.attendanceDao().insertAttendanceRecords(finalRecords.map { AttendanceEntity.fromDomain(it) })

        val dateStr = finalRecords.first().date
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ATTENDANCE_BATCH",
            operation = "SAVE_BATCH",
            entityId = "attendance_$dateStr",
            payloadJson = attendanceListToJson(finalRecords),
            description = "تسجيل حضور تاريخ: $dateStr"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
        scope.launch {
            try {
                if (records.isNotEmpty()) auditDataSource.logAction("UPDATE_ATTENDANCE", records.first().classId, records.first().date, "تم تسجيل/تحديث حضور لتاريخ ${records.first().date}")
            } catch (e: Exception) {}

            try {
                val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val dStr = sdfDate.format(java.util.Date(now))
                val tStr = sdfTime.format(java.util.Date(now))

                for (r in finalRecords) {
                    if (r.studentId.isBlank()) continue
                    val nid = "notif_att_${r.studentId}_${r.date}"
                    val (statusTitle, statusBody) = when (r.status) {
                        AttendanceStatus.PRESENT -> "تم تسجيل حضورك اليوم" to "تم تسجيل حضورك بنجاح بتاريخ ${r.date}"
                        AttendanceStatus.ABSENT -> "تنبيه غياب" to "تم تسجيل غياب عن الحصة بتاريخ ${r.date}"
                        AttendanceStatus.LATE -> "تنبيه تأخر" to "تم تسجيل حضورك متأخراً بتاريخ ${r.date}"
                        AttendanceStatus.EXCUSED -> "تسجيل عذر غياب" to "تم تسجيل غيابك بعذر مقبول بتاريخ ${r.date}"
                    }
                    val notif = Notification(
                        id = nid,
                        notificationId = nid,
                        recipientId = r.studentId,
                        recipientRole = "student",
                        title = statusTitle,
                        body = statusBody,
                        content = statusBody,
                        message = statusTitle,
                        type = NotificationType.ATTENDANCE,
                        date = r.date.ifBlank { dStr },
                        time = tStr,
                        sender = "نظام الحضور",
                        senderId = r.teacherId,
                        userId = r.studentId,
                        targetUserId = r.studentId,
                        isRead = false,
                        relatedItemId = r.classId,
                        referenceId = r.classId,
                        relatedType = "attendance",
                        createdAt = now
                    )
                    addNotification(notif)
                }
            } catch (e: Exception) {}
        }
    }

    // ================= NOTIFICATIONS =================
    override fun getNotifications(userId: String?): Flow<List<Notification>> =
        database.notificationDao().getNotifications(userId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun markNotificationAsRead(id: String) {
        database.notificationDao().markNotificationAsRead(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "NOTIFICATION",
            operation = "MARK_READ",
            entityId = id,
            payloadJson = "",
            description = "تحديد الإشعار كمقروء"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun markAllNotificationsAsRead(userId: String?) {
        database.notificationDao().markAllNotificationsAsRead(userId)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "NOTIFICATION",
            operation = "MARK_ALL_READ",
            entityId = userId ?: "",
            payloadJson = "",
            description = "تحديد جميع الإشعارات كمقروءة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun addNotification(notification: Notification) {
        val nid = if (notification.id.isNotBlank()) notification.id else UUID.randomUUID().toString()
        val finalN = notification.copy(
            id = nid,
            notificationId = nid,
            createdAt = if (notification.createdAt > 0L) notification.createdAt else System.currentTimeMillis()
        )
        database.notificationDao().insertNotification(NotificationEntity.fromDomain(finalN))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "NOTIFICATION",
            operation = "UPSERT",
            entityId = nid,
            payloadJson = notificationToJson(finalN),
            description = "إرسال إشعار: ${finalN.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteNotification(id: String) {
        database.notificationDao().deleteNotificationById(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "NOTIFICATION",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف إشعار"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteAllReadNotifications(userId: String?) {
        database.notificationDao().deleteAllReadNotifications(userId)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "NOTIFICATION",
            operation = "DELETE_ALL_READ",
            entityId = userId ?: "",
            payloadJson = "",
            description = "حذف جميع الإشعارات المقروءة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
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
        val dateStr = sdfDate.format(java.util.Date(now))
        val timeStr = sdfTime.format(java.util.Date(now))

        val targetStudentIds = mutableSetOf<String>()

        try {
            when (targetType) {
                AnnouncementTargetType.ALL_STUDENTS -> {
                    val allStudents = database.studentDao().getAllStudentsDirect()
                    allStudents.forEach {
                        targetStudentIds.add(it.id)
                    }
                }
                AnnouncementTargetType.SPECIFIC_CLASS -> {
                    val classId = targetId ?: ""
                    if (classId.isNotBlank()) {
                        val classStudents = database.studentDao().getStudentsByClassDirect(classId)
                        classStudents.forEach {
                            targetStudentIds.add(it.id)
                        }
                    }
                }
                AnnouncementTargetType.SPECIFIC_STUDENT -> {
                    val studentId = targetId ?: ""
                    if (studentId.isNotBlank()) {
                        targetStudentIds.add(studentId)
                    }
                }
            }

            for (recipient in targetStudentIds) {
                val nid = UUID.randomUUID().toString()
                val notif = Notification(
                    id = nid,
                    notificationId = nid,
                    recipientId = recipient,
                    recipientRole = "student",
                    sectionId = sectionId,
                    title = title,
                    content = body,
                    message = title,
                    body = body,
                    type = type,
                    date = dateStr,
                    time = timeStr,
                    sender = senderName,
                    senderId = "teacher",
                    userId = recipient,
                    targetUserId = recipient,
                    isRead = false,
                    targetId = targetId,
                    relatedItemId = relatedItemId,
                    referenceId = relatedItemId,
                    relatedType = relatedType,
                    createdAt = now
                )
                addNotification(notif)
            }
        } catch (e: Exception) {}
    }

    private val localNotificationSettings = kotlinx.coroutines.flow.MutableStateFlow(NotificationSettings())

    override fun getNotificationSettings(userId: String): Flow<NotificationSettings> {
        scope.launch {
            try {
                notificationDataSource.getNotificationSettings(userId).collect { remote ->
                    localNotificationSettings.value = remote
                }
            } catch (e: Exception) {}
        }
        return localNotificationSettings
    }

    override suspend fun saveNotificationSettings(userId: String, settings: NotificationSettings) {
        localNotificationSettings.value = settings
        try {
            notificationDataSource.saveNotificationSettings(userId, settings)
        } catch (e: Exception) {}
    }

    // ================= ANNOUNCEMENTS =================
    override fun getAnnouncements(teacherId: String?, studentId: String?, classId: String?): Flow<List<Announcement>> =
        sharedAnnouncementsFlow

    override fun getAnnouncementById(id: String): Flow<Announcement?> =
        database.announcementDao().getAnnouncementById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun addAnnouncement(announcement: Announcement) {
        val aid = if (announcement.id.isNotBlank()) announcement.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val finalA = announcement.copy(
            id = aid,
            announcementId = aid,
            createdAt = if (announcement.createdAt > 0L) announcement.createdAt else now,
            updatedAt = now
        )
        database.announcementDao().insertAnnouncement(AnnouncementEntity.fromDomain(finalA))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ANNOUNCEMENT",
            operation = "UPSERT",
            entityId = aid,
            payloadJson = announcementToJson(finalA),
            description = "إضافة إعلان: ${finalA.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateAnnouncement(announcement: Announcement) {
        if (announcement.id.isBlank()) return
        val finalA = announcement.copy(updatedAt = System.currentTimeMillis())
        database.announcementDao().insertAnnouncement(AnnouncementEntity.fromDomain(finalA))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ANNOUNCEMENT",
            operation = "UPSERT",
            entityId = announcement.id,
            payloadJson = announcementToJson(finalA),
            description = "تعديل إعلان: ${announcement.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteAnnouncement(id: String) {
        database.announcementDao().deleteAnnouncementById(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ANNOUNCEMENT",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف إعلان"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun markAnnouncementAsRead(announcementId: String, studentId: String) {
        if (announcementId.isBlank() || studentId.isBlank()) return
        try {
            val entity = database.announcementDao().getAllAnnouncements().firstOrNull()?.find { it.id == announcementId }
            if (entity != null) {
                val existing = entity.readByStudentIds.toMutableSet()
                if (!existing.contains(studentId)) {
                    existing.add(studentId)
                    val updated = entity.copy(readByStudentIds = existing.toList(), updatedAt = System.currentTimeMillis())
                    database.announcementDao().insertAnnouncement(updated)
                }
            }
            notificationDataSource.markAnnouncementAsRead(announcementId, studentId)
        } catch (e: Exception) {
            android.util.Log.e("OfflineFirstAppRepo", "markAnnouncementAsRead error", e)
        }
    }

    // ================= QURAN RECITATIONS =================
    override fun getQuranRecitations(teacherId: String?, studentId: String?, classId: String?): Flow<List<QuranRecitationRecord>> =
        sharedQuranRecitationsFlow

    override fun getStudentQuranRecitations(studentId: String): Flow<List<QuranRecitationRecord>> =
        database.quranDao().getStudentRecitations(studentId)
            .distinctUntilChanged()
            .map { list -> list.filter { !it.studentId.startsWith("std_quran_") }.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun getQuranRecitationById(id: String): Flow<QuranRecitationRecord?> =
        database.quranDao().getRecitationById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun saveQuranRecitation(record: QuranRecitationRecord) {
        val rid = if (record.id.isNotBlank()) record.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val finalRecord = record.copy(
            id = rid,
            createdAt = if (record.createdAt > 0L) record.createdAt else now,
            updatedAt = now
        )
        database.quranDao().insertRecitation(QuranRecitationEntity.fromDomain(finalRecord))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QURAN_RECITATION",
            operation = "UPSERT",
            entityId = rid,
            payloadJson = quranRecitationToJson(finalRecord),
            description = "تسميع قرآن للطالب: ${finalRecord.studentName}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()

        if (finalRecord.studentId.isNotBlank()) {
            scope.launch {
                try {
                    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val nid = "notif_recit_${finalRecord.id}"
                    val notif = Notification(
                        id = nid,
                        notificationId = nid,
                        recipientId = finalRecord.studentId,
                        recipientRole = "student",
                        title = "تم تسجيل التسميع",
                        body = "تم تسجيل تسميع سورة ${finalRecord.surahName} (${finalRecord.type.displayName}) - التقييم: ${finalRecord.performanceLevel.displayName} (${finalRecord.score}%)",
                        content = "تم رصد تسميعك لسورة ${finalRecord.surahName} بنجاح",
                        message = "تم تسجيل التسميع: ${finalRecord.surahName}",
                        type = NotificationType.RECITATION,
                        date = finalRecord.date.ifBlank { sdfDate.format(java.util.Date(now)) },
                        time = sdfTime.format(java.util.Date(now)),
                        sender = "الأستاذ",
                        senderId = finalRecord.teacherId,
                        userId = finalRecord.studentId,
                        targetUserId = finalRecord.studentId,
                        isRead = false,
                        relatedItemId = finalRecord.id,
                        referenceId = finalRecord.id,
                        relatedType = "quran",
                        createdAt = now
                    )
                    addNotification(notif)
                } catch (e: Exception) {}
            }
        }
    }

    override suspend fun deleteQuranRecitation(id: String) {
        database.quranDao().deleteRecitationById(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QURAN_RECITATION",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف سجل تسميع"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= QURAN PLANS =================
    override fun getQuranMemorizationPlans(teacherId: String?, studentId: String?, classId: String?): Flow<List<QuranMemorizationPlan>> =
        sharedQuranPlansFlow

    override fun getStudentQuranPlans(studentId: String): Flow<List<QuranMemorizationPlan>> =
        database.quranDao().getStudentPlans(studentId)
            .distinctUntilChanged()
            .map { list -> list.filter { !it.studentId.startsWith("std_quran_") }.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun saveQuranMemorizationPlan(plan: QuranMemorizationPlan) {
        val pid = if (plan.id.isNotBlank()) plan.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val finalPlan = plan.copy(
            id = pid,
            createdAt = if (plan.createdAt > 0L) plan.createdAt else now,
            updatedAt = now
        )
        database.quranDao().insertPlan(QuranPlanEntity.fromDomain(finalPlan))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QURAN_PLAN",
            operation = "UPSERT",
            entityId = pid,
            payloadJson = quranPlanToJson(finalPlan),
            description = "خطة حفظ للطالب: ${finalPlan.studentName}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteQuranMemorizationPlan(id: String) {
        database.quranDao().deletePlanById(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QURAN_PLAN",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف خطة حفظ"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateQuranPlanStatus(planId: String, status: MemorizationPlanStatus) {
        database.quranDao().updatePlanStatus(planId, status.name)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "QURAN_PLAN",
            operation = "UPDATE_STATUS",
            entityId = planId,
            payloadJson = status.name,
            description = "تحديث حالة خطة الحفظ إلى ${status.displayName}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= SAVED REPORTS =================
    override fun getSavedReports(teacherId: String?): Flow<List<SavedReport>> = sharedSavedReportsFlow

    override suspend fun saveReport(report: SavedReport) {
        val rid = if (report.id.isNotBlank()) report.id else UUID.randomUUID().toString()
        val finalReport = report.copy(
            id = rid,
            createdAt = if (report.createdAt > 0L) report.createdAt else System.currentTimeMillis()
        )
        database.reportDao().insertReport(SavedReportEntity.fromDomain(finalReport))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SAVED_REPORT",
            operation = "UPSERT",
            entityId = rid,
            payloadJson = savedReportToJson(finalReport),
            description = "حفظ تقرير: ${finalReport.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteSavedReport(id: String) {
        database.reportDao().deleteReportById(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SAVED_REPORT",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف تقرير"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= INSTITUTION & USERS =================
    override fun getInstitutionSettings(): Flow<InstitutionSettings> = sharedInstitutionSettingsFlow

    override suspend fun saveInstitutionSettings(settings: InstitutionSettings) {
        val finalSettings = settings.copy(updatedAt = System.currentTimeMillis())
        database.settingsDao().insertInstitutionSettings(InstitutionSettingsEntity.fromDomain(finalSettings))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SETTINGS",
            operation = "UPSERT",
            entityId = "general",
            payloadJson = institutionSettingsToJson(finalSettings),
            description = "تحديث بيانات المؤسسة"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override fun getUserProfile(userId: String): Flow<AppUser?> =
        database.settingsDao().getUserProfile(userId)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun updateUserProfile(user: AppUser) {
        val finalUser = user.copy(updatedAt = System.currentTimeMillis())
        database.settingsDao().insertUser(AppUserEntity.fromDomain(finalUser))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "USER",
            operation = "UPSERT",
            entityId = user.id,
            payloadJson = userToJson(finalUser),
            description = "تعديل ملف المستخدم: ${user.name}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override fun getAllUsers(teacherId: String): Flow<List<AppUser>> =
        database.settingsDao().getAllUsers()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun setUserActiveStatus(userId: String, isActive: Boolean) {
        database.settingsDao().setUserActiveStatus(userId, isActive)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "USER_STATUS",
            operation = "UPDATE_STATUS",
            entityId = userId,
            payloadJson = isActive.toString(),
            description = "تحديث حالة الحساب إلى ${if (isActive) "نشط" else "معطل"}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= SCHEDULE EVENTS =================
    override fun getScheduleEvents(
        teacherId: String?,
        classId: String?,
        studentId: String?,
        startDate: String?,
        endDate: String?
    ): Flow<List<ScheduleEvent>> =
        database.scheduleDao().getAllScheduleEvents()
            .distinctUntilChanged()
            .map { list ->
                list.map { it.toDomain() }.filter { event ->
                    val matchTeacher = teacherId.isNullOrBlank() || event.teacherId.isBlank() || event.teacherId == teacherId
                    val matchClass = classId.isNullOrBlank() || event.classId.isBlank() || event.classId == classId
                    val matchStudent = studentId.isNullOrBlank() || event.studentIds.isEmpty() || event.studentIds.contains(studentId)
                    matchTeacher && matchClass && matchStudent
                }
            }
            .flowOn(Dispatchers.Default)

    override fun getScheduleEventById(id: String): Flow<ScheduleEvent?> =
        database.scheduleDao().getScheduleEventById(id)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun addScheduleEvent(event: ScheduleEvent) {
        val eid = if (event.id.isNotBlank()) event.id else UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val finalE = event.copy(
            id = eid,
            createdAt = if (event.createdAt > 0L) event.createdAt else now,
            updatedAt = now
        )
        database.scheduleDao().insertScheduleEvent(ScheduleEntity.fromDomain(finalE))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SCHEDULE",
            operation = "UPSERT",
            entityId = eid,
            payloadJson = scheduleToJson(finalE),
            description = "إضافة موعد في الجدول: ${finalE.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun updateScheduleEvent(event: ScheduleEvent) {
        if (event.id.isBlank()) return
        val finalE = event.copy(updatedAt = System.currentTimeMillis())
        database.scheduleDao().insertScheduleEvent(ScheduleEntity.fromDomain(finalE))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SCHEDULE",
            operation = "UPSERT",
            entityId = event.id,
            payloadJson = scheduleToJson(finalE),
            description = "تعديل موعد في الجدول: ${event.title}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun cancelScheduleEvent(id: String, reason: String) {
        database.scheduleDao().cancelScheduleEvent(id, reason)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SCHEDULE",
            operation = "CANCEL",
            entityId = id,
            payloadJson = reason,
            description = "إلغاء موعد في الجدول"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override suspend fun deleteScheduleEvent(id: String) {
        database.scheduleDao().deleteScheduleEventById(id)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SCHEDULE",
            operation = "DELETE",
            entityId = id,
            payloadJson = "",
            description = "حذف موعد من الجدول"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    // ================= Communication Center (مركز التواصل والرسائل) =================
    override fun getConversations(sectionId: String, teacherId: String): Flow<List<ConversationSummary>> {
        return kotlinx.coroutines.flow.combine(
            database.directMessageDao().getMessagesBySection(sectionId).distinctUntilChanged(),
            sharedStudentsFlow
        ) { messageEntities, students ->
            val messages = messageEntities.map { it.toDomain() }
            val grouped = messages.groupBy { it.conversationId }

            grouped.map { (convId, msgList) ->
                val sortedMsgs = msgList.sortedBy { it.createdAt }
                val lastMsg = sortedMsgs.lastOrNull()
                val studentId = lastMsg?.studentId ?: ""
                val student = students.find { it.id == studentId }
                val studentName = lastMsg?.studentName?.ifBlank { student?.name } ?: student?.name ?: "طالب"
                val studentGrade = student?.grade ?: student?.classRoom ?: ""
                val unreadForTeacher = msgList.count { !it.isRead && it.recipientRole.equals("TEACHER", ignoreCase = true) }
                val unreadForStudent = msgList.count { !it.isRead && (it.recipientRole.equals("STUDENT", ignoreCase = true) || it.recipientRole.equals("PARENT", ignoreCase = true)) }
                val isPinned = msgList.any { it.isPinned }
                val isArchived = msgList.all { it.isArchived }

                ConversationSummary(
                    conversationId = convId,
                    sectionId = lastMsg?.sectionId ?: sectionId,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade,
                    lastMessageText = lastMsg?.body ?: "",
                    lastMessageSenderId = lastMsg?.senderId ?: "",
                    lastMessageTime = lastMsg?.createdAt ?: 0L,
                    lastMessageCategory = lastMsg?.category ?: MessageCategory.GENERAL,
                    unreadCountForTeacher = unreadForTeacher,
                    unreadCountForStudent = unreadForStudent,
                    isPinned = isPinned,
                    isArchived = isArchived,
                    totalMessagesCount = msgList.size
                )
            }.sortedWith(
                compareByDescending<ConversationSummary> { it.isPinned }
                    .thenByDescending { it.lastMessageTime }
            )
        }.flowOn(Dispatchers.Default)
    }

    override fun getMessagesForConversation(conversationId: String): Flow<List<DirectMessage>> =
        database.directMessageDao().getMessagesByConversation(conversationId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun getMessagesForStudent(studentId: String, sectionId: String): Flow<List<DirectMessage>> =
        database.directMessageDao().getMessagesForStudent(studentId, sectionId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun sendMessage(message: DirectMessage): String {
        val msgId = if (message.id.isNotBlank()) message.id else UUID.randomUUID().toString()
        val finalMsg = message.copy(
            id = msgId,
            createdAt = if (message.createdAt > 0L) message.createdAt else System.currentTimeMillis()
        )
        database.directMessageDao().insertMessage(DirectMessageEntity.fromDomain(finalMsg))

        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "DIRECT_MESSAGE",
            operation = "UPSERT",
            entityId = msgId,
            payloadJson = directMessageToJson(finalMsg),
            description = "إرسال رسالة إلى: ${finalMsg.recipientName.ifBlank { finalMsg.studentName }}"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()

        // Also add targeted notification and audit log
        scope.launch {
            try {
                val now = finalMsg.createdAt
                val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val nid = "notif_msg_${finalMsg.id}"
                val recipientId = finalMsg.recipientId.ifBlank { finalMsg.studentId }
                val notif = Notification(
                    id = nid,
                    notificationId = nid,
                    recipientId = recipientId,
                    recipientRole = finalMsg.recipientRole.lowercase(),
                    sectionId = finalMsg.sectionId,
                    title = finalMsg.title.ifBlank { "رسالة جديدة من ${finalMsg.senderName}" },
                    body = finalMsg.body,
                    content = finalMsg.body,
                    message = finalMsg.body,
                    type = NotificationType.ADMINISTRATIVE,
                    date = finalMsg.date.ifBlank { sdfDate.format(java.util.Date(now)) },
                    time = finalMsg.time.ifBlank { sdfTime.format(java.util.Date(now)) },
                    sender = finalMsg.senderName,
                    senderId = finalMsg.senderId,
                    userId = recipientId,
                    targetUserId = recipientId,
                    isRead = false,
                    relatedItemId = finalMsg.conversationId,
                    referenceId = finalMsg.id,
                    relatedType = "direct_message",
                    createdAt = now
                )
                addNotification(notif)
            } catch (e: Exception) {}
            try {
                auditDataSource.logAction(
                    "SEND_MESSAGE",
                    finalMsg.id,
                    finalMsg.studentName,
                    "إرسال رسالة [${finalMsg.category.displayName}] إلى ${finalMsg.studentName}"
                )
            } catch (e: Exception) {}
        }
        return msgId
    }

    override suspend fun markMessagesAsRead(conversationId: String, readByRole: String) {
        database.directMessageDao().markConversationAsRead(conversationId, readByRole)
        scope.launch {
            try { directMessageDataSource.markMessagesAsRead(conversationId, readByRole) } catch (e: Exception) {}
        }
    }

    override suspend fun togglePinConversation(conversationId: String, isPinned: Boolean) {
        database.directMessageDao().togglePinConversation(conversationId, isPinned)
        scope.launch {
            try { directMessageDataSource.togglePinConversation(conversationId, isPinned) } catch (e: Exception) {}
        }
    }

    override suspend fun toggleArchiveConversation(conversationId: String, isArchived: Boolean) {
        database.directMessageDao().toggleArchiveConversation(conversationId, isArchived)
        scope.launch {
            try { directMessageDataSource.toggleArchiveConversation(conversationId, isArchived) } catch (e: Exception) {}
        }
    }

    override suspend fun deleteMessage(messageId: String) {
        database.directMessageDao().deleteMessageById(messageId)
        val syncOp = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "DIRECT_MESSAGE",
            operation = "DELETE",
            entityId = messageId,
            payloadJson = "",
            description = "حذف رسالة: $messageId"
        )
        database.syncQueueDao().enqueue(syncOp)
        syncManager.triggerSync()
    }

    override fun getSmartTemplates(sectionId: String): List<SmartMessageTemplate> {
        return SmartMessageTemplatesProvider.getTemplates(sectionId)
    }

    override suspend fun purgeAllTeacherLocalData(teacherId: String) {
        try {
            database.studentDao().clearAllStudents()
            database.studentDao().clearAllStudentNotes()
            database.classRoomDao().clearAllClassRooms()
            database.attendanceDao().clearAllAttendanceRecords()
            database.quranDao().clearAllRecitations()
            database.quranDao().clearAllPlans()
        } catch (e: Exception) {
            Log.e("OfflineFirstRepo", "Error clearing local teacher data", e)
        }
    }

    // ================= JSON SERIALIZERS =================
    private fun studentToJson(s: Student): String = JSONObject().apply {
        put("id", s.id)
        put("name", s.name)
        put("grade", s.grade)
        put("classRoom", s.classRoom)
        put("parentName", s.parentName)
        put("phone", s.phone)
        put("email", s.email)
        put("notes", s.notes)
        put("averageScore", s.averageScore)
        put("status", s.status.name)
        put("avatarUrl", s.avatarUrl ?: "")
        put("uid", s.uid ?: "")
        put("studentNumber", s.studentNumber)
        put("classId", s.classId)
        put("teacherId", s.teacherId)
        put("createdAt", s.createdAt)
    }.toString()

    private fun studentNoteToJson(n: StudentNote): String = JSONObject().apply {
        put("id", n.id)
        put("studentId", n.studentId)
        put("teacherId", n.teacherId)
        put("teacherName", n.teacherName)
        put("text", n.text)
        put("content", n.content)
        put("date", n.date)
        put("time", n.time)
        put("createdAt", n.createdAt)
        put("updatedAt", n.updatedAt)
    }.toString()

    private fun classRoomToJson(c: ClassRoom): String = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("grade", c.grade)
        put("description", c.description)
        put("studentCount", c.studentCount)
        put("averageScore", c.averageScore)
        put("teacherId", c.teacherId)
        put("teacherName", c.teacherName)
        put("academicYear", c.academicYear)
        put("status", c.status.name)
        put("createdAt", c.createdAt)
    }.toString()

    private fun assignmentToJson(a: Assignment): String = JSONObject().apply {
        put("id", a.id)
        put("title", a.title)
        put("description", a.description)
        put("instructions", a.instructions)
        put("subject", a.subject)
        put("grade", a.grade)
        put("classRoom", a.classRoom)
        put("classId", a.classId)
        put("teacherId", a.teacherId)
        put("startDate", a.startDate)
        put("startTime", a.startTime)
        put("dueDate", a.dueDate)
        put("dueTime", a.dueTime)
        put("startAt", a.startAt)
        put("dueAt", a.dueAt)
        put("status", a.status.name)
        put("submissionType", a.submissionType.name)
        put("maxScore", a.maxScore)
        put("totalScore", a.totalScore)
        put("totalStudents", a.totalStudents)
        put("submittedCount", a.submittedCount)
        put("attachmentUrl", a.attachmentUrl)
        put("attachmentName", a.attachmentName)
        put("preventLateSubmission", a.preventLateSubmission)
        put("allowResubmission", a.allowResubmission)
        put("reminderOption", a.reminderOption)
        put("publishedAt", a.publishedAt)
        put("createdAt", a.createdAt)
        put("updatedAt", a.updatedAt)
    }.toString()

    private fun submissionToJson(s: Submission): String = JSONObject().apply {
        put("id", s.id)
        put("assignmentId", s.assignmentId)
        put("studentId", s.studentId)
        put("teacherId", s.teacherId)
        put("classId", s.classId)
        put("studentName", s.studentName)
        put("answer", s.answer)
        put("textAnswer", s.textAnswer)
        put("attachmentUrl", s.attachmentUrl)
        put("attachmentName", s.attachmentName)
        put("fileType", s.fileType)
        put("status", s.status.name)
        put("isLate", s.isLate)
        put("score", s.score ?: -1)
        put("shortRating", s.shortRating)
        put("notes", s.notes)
        put("feedback", s.feedback)
        put("teacherFeedback", s.teacherFeedback)
        put("submittedAt", s.submittedAt)
        put("gradedAt", s.gradedAt)
    }.toString()

    private fun examToJson(e: Exam): String = JSONObject().apply {
        put("id", e.id)
        put("title", e.title)
        put("description", e.description)
        put("subject", e.subject)
        put("grade", e.grade)
        put("classRoom", e.classRoom)
        put("classId", e.classId)
        put("teacherId", e.teacherId)
        put("date", e.date)
        put("startDate", e.startDate)
        put("startTime", e.startTime)
        put("endDate", e.endDate)
        put("endTime", e.endTime)
        put("durationMinutes", e.durationMinutes)
        put("totalQuestions", e.totalQuestions)
        put("maxScore", e.maxScore)
        put("totalScore", e.totalScore)
        put("status", e.status.name)
        put("studentsCount", e.studentsCount)
        put("allowReview", e.allowReview)
        put("allowedAttempts", e.allowedAttempts)
        put("createdAt", e.createdAt)
        put("updatedAt", e.updatedAt)
        put("accessCode", e.accessCode)
        put("isAccessCodeEnabled", e.isAccessCodeEnabled)
    }.toString()

    private fun questionToJson(q: Question): String = JSONObject().apply {
        put("id", q.id)
        put("examId", q.examId)
        put("text", q.text)
        put("type", q.type.name)
        put("points", q.points)
        val opts = JSONArray()
        q.options.forEach { opts.put(it) }
        put("options", opts)
        put("correctAnswer", q.correctAnswer)
        put("order", q.order)
    }.toString()

    private fun questionBankItemToJson(item: QuestionBankItem): String = JSONObject().apply {
        put("id", item.id)
        put("teacherId", item.teacherId)
        put("text", item.text)
        put("type", item.type.name)
        put("points", item.points)
        val opts = JSONArray()
        item.options.forEach { opts.put(it) }
        put("options", opts)
        put("correctAnswer", item.correctAnswer)
        put("subject", item.subject)
        put("grade", item.grade)
        put("topic", item.topic)
        put("difficulty", item.difficulty.name)
        put("createdAt", item.createdAt)
    }.toString()

    private fun examSubmissionToJson(s: ExamSubmission): String = JSONObject().apply {
        put("id", s.id)
        put("examId", s.examId)
        put("examTitle", s.examTitle)
        put("studentId", s.studentId)
        put("uid", s.uid.ifBlank { s.studentId })
        put("teacherId", s.teacherId)
        put("studentName", s.studentName)
        put("score", s.score)
        put("percentage", s.percentage)
        put("status", s.status.name)
        val ansObj = JSONObject()
        s.answers.forEach { (k, v) -> ansObj.put(k, v) }
        put("answers", ansObj)
        val qsObj = JSONObject()
        s.questionScores.forEach { (k, v) -> qsObj.put(k, v) }
        put("questionScores", qsObj)
        put("correctCount", s.correctCount)
        put("wrongCount", s.wrongCount)
        put("unansweredCount", s.unansweredCount)
        put("attempts", s.attempts)
        put("needsGrading", s.needsGrading || s.manualGradingRequired)
        put("manualGradingRequired", s.manualGradingRequired || s.needsGrading)
        put("gradingStatus", s.gradingStatus)
        put("teacherNotes", s.teacherNotes.ifBlank { s.teacherFeedback })
        put("teacherFeedback", s.teacherFeedback.ifBlank { s.teacherNotes })
        put("tabSwitches", s.tabSwitches)
        put("startedAt", s.startedAt)
        put("submittedAt", s.submittedAt)
        put("gradedAt", s.gradedAt)
        put("examCode", s.examCode)
    }.toString()

    private fun attendanceListToJson(records: List<AttendanceRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("attendanceId", r.attendanceId)
                put("studentId", r.studentId)
                put("studentName", r.studentName)
                put("classId", r.classId)
                put("classRoomId", r.classRoomId)
                put("teacherId", r.teacherId)
                put("date", r.date)
                put("status", r.status.name)
                put("checkInTime", r.checkInTime)
                put("note", r.note)
                put("notes", r.notes)
                put("modifiedBy", r.modifiedBy)
                put("createdAt", r.createdAt)
                put("updatedAt", r.updatedAt)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun notificationToJson(n: Notification): String = JSONObject().apply {
        put("id", n.id)
        put("title", n.title)
        put("content", n.content)
        put("message", n.message)
        put("body", n.body)
        put("type", n.type.name)
        put("date", n.date)
        put("time", n.time)
        put("sender", n.sender)
        put("senderId", n.senderId)
        put("userId", n.userId)
        put("targetUserId", n.targetUserId)
        put("recipientId", n.recipientId)
        put("recipientRole", n.recipientRole)
        put("studentId", n.studentId)
        put("studentName", n.studentName)
        put("sectionId", n.sectionId)
        put("priority", n.priority)
        put("relatedId", n.relatedId ?: "")
        put("relatedItemId", n.relatedItemId ?: "")
        put("referenceId", n.referenceId)
        put("relatedType", n.relatedType)
        put("createdAt", n.createdAt)
    }.toString()

    private fun announcementToJson(a: Announcement): String = JSONObject().apply {
        put("id", a.id)
        put("announcementId", a.announcementId)
        put("title", a.title)
        put("body", a.effectiveBody)
        put("content", a.effectiveBody)
        put("sectionId", a.sectionId)
        put("priority", a.priority)
        put("type", a.type)
        put("targetType", a.targetType.name)
        val studentsArr = org.json.JSONArray()
        a.targetStudents.forEach { studentsArr.put(it) }
        put("targetStudents", studentsArr)
        put("date", a.date)
        put("time", a.time)
        put("classId", a.classId)
        put("studentId", a.studentId)
        put("teacherId", a.teacherId)
        put("createdBy", a.createdBy)
        put("isPinned", a.isPinned)
        put("status", a.status.name)
        put("publishedAt", a.publishedAt)
        val readArr = org.json.JSONArray()
        a.readByStudentIds.forEach { readArr.put(it) }
        put("readByStudentIds", readArr)
        put("createdAt", a.createdAt)
        put("updatedAt", a.updatedAt)
    }.toString()

    private fun quranRecitationToJson(r: QuranRecitationRecord): String = JSONObject().apply {
        put("id", r.id)
        put("studentId", r.studentId)
        put("studentName", r.studentName)
        put("classId", r.classId)
        put("teacherId", r.teacherId)
        put("juz", r.juz)
        put("surahNumber", r.surahNumber)
        put("surahName", r.surahName)
        put("surah", r.surah)
        put("fromAyah", r.fromAyah)
        put("toAyah", r.toAyah)
        put("type", r.type.name)
        put("date", r.date)
        put("score", r.score)
        put("notes", r.notes)
        put("createdAt", r.createdAt)
    }.toString()

    private fun quranPlanToJson(p: QuranMemorizationPlan): String = JSONObject().apply {
        put("id", p.id)
        put("studentId", p.studentId)
        put("studentName", p.studentName)
        put("classId", p.classId)
        put("teacherId", p.teacherId)
        put("surahNumber", p.surahNumber)
        put("surahName", p.surahName)
        put("fromAyah", p.fromAyah)
        put("toAyah", p.toAyah)
        put("startDate", p.startDate)
        put("expectedDate", p.expectedDate)
        put("status", p.status.name)
        put("createdAt", p.createdAt)
    }.toString()

    private fun savedReportToJson(r: SavedReport): String = JSONObject().apply {
        put("id", r.id)
        put("teacherId", r.teacherId)
        put("title", r.title)
        put("targetId", r.targetId)
        put("targetName", r.targetName)
        put("period", r.period)
        put("summaryText", r.summaryText)
        put("overallScore", r.overallScore)
        put("notes", r.notes)
        put("createdAt", r.createdAt)
    }.toString()

    private fun scheduleToJson(e: ScheduleEvent): String = JSONObject().apply {
        put("id", e.id)
        put("teacherId", e.teacherId)
        put("title", e.title)
        put("description", e.description)
        put("classId", e.classId)
        put("className", e.className)
        put("date", e.date)
        put("startTime", e.startTime)
        put("endTime", e.endTime)
        put("startAt", e.startAt)
        put("endAt", e.endAt)
        put("createdAt", e.createdAt)
    }.toString()

    private fun institutionSettingsToJson(s: InstitutionSettings): String = JSONObject().apply {
        put("id", s.id)
        put("schoolName", s.schoolName)
        put("circleName", s.circleName)
        put("academicYear", s.academicYear)
        put("teacherName", s.teacherName)
        put("phone", s.phone)
        put("email", s.email)
        put("address", s.address)
    }.toString()

    private fun userToJson(u: AppUser): String = JSONObject().apply {
        put("id", u.id)
        put("uid", u.uid)
        put("name", u.name)
        put("email", u.email)
        put("phone", u.phone)
        put("role", u.role.name)
        put("isActive", u.isActive)
        put("isTeacher", u.isTeacher)
        put("classId", u.classId)
        put("className", u.className)
    }.toString()

    private fun directMessageToJson(m: DirectMessage): String = JSONObject().apply {
        put("id", m.id)
        put("conversationId", m.conversationId)
        put("sectionId", m.sectionId)
        put("senderId", m.senderId)
        put("senderName", m.senderName)
        put("senderRole", m.senderRole)
        put("recipientId", m.recipientId)
        put("recipientName", m.recipientName)
        put("recipientRole", m.recipientRole)
        put("studentId", m.studentId)
        put("studentName", m.studentName)
        put("title", m.title)
        put("body", m.body)
        put("category", m.category.name)
        put("priority", m.priority.name)
        put("relatedType", m.relatedType)
        put("relatedId", m.relatedId)
        put("relatedTitle", m.relatedTitle)
        put("isRead", m.isRead)
        put("readAt", m.readAt)
        put("isStarred", m.isStarred)
        put("isPinned", m.isPinned)
        put("isArchived", m.isArchived)
        put("date", m.date)
        put("time", m.time)
        put("createdAt", m.createdAt)
    }.toString()
}

