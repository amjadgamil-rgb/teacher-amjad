package com.example.data.sync

import android.util.Log
import com.example.data.local.AmjadAppDatabase
import com.example.data.local.entity.*
import com.example.data.network.NetworkMonitor
import com.example.data.source.*
import com.example.domain.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SyncStatus {
    IDLE,
    SYNCING,
    OFFLINE,
    ERROR,
    SUCCESS
}

data class SyncState(
    val status: SyncStatus = SyncStatus.IDLE,
    val pendingCount: Int = 0,
    val isOnline: Boolean = true,
    val lastSyncedAt: Long? = null,
    val lastError: String? = null
)

class SyncManager(
    private val database: AmjadAppDatabase,
    private val networkMonitor: NetworkMonitor,
    private val studentDataSource: FirestoreStudentDataSource,
    private val classDataSource: FirestoreClassDataSource,
    private val assignmentDataSource: FirestoreAssignmentDataSource,
    private val examDataSource: FirestoreExamDataSource,
    private val attendanceDataSource: FirestoreAttendanceDataSource,
    private val notificationDataSource: FirestoreNotificationDataSource,
    private val quranDataSource: FirestoreQuranDataSource,
    private val reportDataSource: FirestoreReportDataSource,
    private val settingsDataSource: FirestoreSettingsDataSource,
    private val scheduleDataSource: FirestoreScheduleDataSource,
    private val auditDataSource: FirestoreAuditLogDataSource,
    private val directMessageDataSource: FirestoreDirectMessageDataSource = FirestoreDirectMessageDataSource()
) {
    private val tag = "SyncManager"
    private val syncExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(tag, "SyncManager coroutine caught exception safely: ${throwable.message}", throwable)
    }
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + syncExceptionHandler)
    private val syncQueueDao = database.syncQueueDao()

    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    @Volatile
    private var isSyncInProgress = false
    @Volatile
    private var isPullInProgress = false
    @Volatile
    private var lastPullTimestamp = 0L

    fun start() {
        // Observe network state safely (debounced to let initial UI render smoothly)
        syncScope.launch {
            delay(450)
            networkMonitor.isOnline.collect { online ->
                _syncState.update { it.copy(isOnline = online) }
                if (online) {
                    val user = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
                    if (user != null) {
                        Log.d(tag, "Network online, scheduled sync trigger...")
                        triggerSync()
                        startRemotePull()
                    }
                } else {
                    _syncState.update { it.copy(status = SyncStatus.OFFLINE) }
                }
            }
        }

        // Observe auth state to trigger sync on login
        try {
            com.example.data.FirebaseInitializer.auth.addAuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                if (user != null && networkMonitor.isCurrentlyOnline()) {
                    syncScope.launch {
                        delay(450)
                        triggerSync()
                        startRemotePull()
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Auth state listener setup note: ${e.message}")
        }

        // Observe pending operations count
        syncScope.launch {
            syncQueueDao.getPendingCount().distinctUntilChanged().collect { count ->
                _syncState.update { it.copy(pendingCount = count) }
            }
        }
    }

    fun triggerSync() {
        if (!networkMonitor.isCurrentlyOnline()) {
            _syncState.update { it.copy(status = SyncStatus.OFFLINE) }
            return
        }

        val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            Log.d(tag, "Sync skipped: User is not authenticated")
            return
        }

        if (isSyncInProgress) {
            Log.d(tag, "Sync already in progress, skipping trigger")
            return
        }

        syncScope.launch {
            runSync()
        }
    }

    private suspend fun runSync() {
        val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            Log.d(tag, "runSync skipped: User is not authenticated")
            return
        }

        if (isSyncInProgress) return
        isSyncInProgress = true
        _syncState.update { it.copy(status = SyncStatus.SYNCING, lastError = null) }

        try {
            val pendingOps = syncQueueDao.getPendingOperationsDirect()
            if (pendingOps.isEmpty()) {
                _syncState.update {
                    it.copy(
                        status = SyncStatus.IDLE,
                        lastSyncedAt = System.currentTimeMillis()
                    )
                }
                isSyncInProgress = false
                return
            }

            Log.d(tag, "Starting sync for ${pendingOps.size} pending operations...")
            var hadError = false
            var lastErrorMessage: String? = null

            for (op in pendingOps) {
                try {
                    syncQueueDao.updateStatus(op.id, "SYNCING")
                    processOperation(op)
                    // On success, remove from queue
                    syncQueueDao.deleteOperation(op.id)
                } catch (e: Exception) {
                    hadError = true
                    lastErrorMessage = e.message ?: "Unknown sync error"
                    Log.e(tag, "Error syncing operation ${op.id} (${op.entityType})", e)
                    syncQueueDao.updateStatus(op.id, "FAILED", e.localizedMessage)
                }
            }

            if (hadError) {
                _syncState.update {
                    it.copy(
                        status = SyncStatus.ERROR,
                        lastError = lastErrorMessage
                    )
                }
            } else {
                _syncState.update {
                    it.copy(
                        status = SyncStatus.SUCCESS,
                        lastSyncedAt = System.currentTimeMillis(),
                        lastError = null
                    )
                }
                // Reset to IDLE after a short delay
                delay(2000)
                _syncState.update { it.copy(status = SyncStatus.IDLE) }
            }
        } catch (e: Exception) {
            Log.e(tag, "Fatal error during runSync", e)
            _syncState.update { it.copy(status = SyncStatus.ERROR, lastError = e.localizedMessage) }
        } finally {
            isSyncInProgress = false
        }
    }

    private suspend fun processOperation(op: SyncQueueEntity) {
        when (op.entityType) {
            "STUDENT" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val student = studentFromEntityId(op.entityId)
                        if (student != null) {
                            studentDataSource.updateStudent(student)
                        }
                    }
                    "DELETE" -> studentDataSource.deleteStudent(op.entityId)
                }
            }
            "STUDENT_NOTE" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val note = parseStudentNoteJson(op.payloadJson)
                        if (note != null) studentDataSource.addStudentNote(note)
                    }
                    "DELETE" -> studentDataSource.deleteStudentNote(op.entityId)
                }
            }
            "CLASS" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val classRoom = classRoomFromEntityId(op.entityId)
                        if (classRoom != null) classDataSource.updateClassRoom(classRoom)
                    }
                    "DELETE" -> classDataSource.deleteClassRoom(op.entityId)
                }
            }
            "ATTENDANCE_BATCH" -> {
                val records = parseAttendanceListJson(op.payloadJson)
                if (records.isNotEmpty()) {
                    attendanceDataSource.saveAttendanceRecords(records)
                }
            }
            "ASSIGNMENT" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val assignment = assignmentFromEntityId(op.entityId)
                        if (assignment != null) assignmentDataSource.updateAssignment(assignment)
                    }
                    "DELETE" -> assignmentDataSource.deleteAssignment(op.entityId)
                }
            }
            "SUBMISSION" -> {
                val submission = submissionFromEntityId(op.entityId)
                if (submission != null) {
                    assignmentDataSource.updateSubmission(submission)
                }
            }
            "EXAM" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val exam = examFromEntityId(op.entityId)
                        if (exam != null) examDataSource.updateExam(exam)
                    }
                    "DELETE" -> examDataSource.deleteExam(op.entityId)
                }
            }
            "QUESTION" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val q = parseQuestionJson(op.payloadJson)
                        if (q != null) examDataSource.updateQuestion(q)
                    }
                    "DELETE" -> examDataSource.deleteQuestion(op.entityId)
                }
            }
            "QUESTION_BANK" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val item = parseQuestionBankItemJson(op.payloadJson)
                        if (item != null) examDataSource.updateQuestionBankItem(item)
                    }
                    "DELETE" -> examDataSource.deleteQuestionBankItem(op.entityId)
                }
            }
            "EXAM_SUBMISSION" -> {
                val sub = parseExamSubmissionJson(op.payloadJson)
                if (sub != null) examDataSource.saveExamSubmission(sub)
            }
            "NOTIFICATION" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val notif = parseNotificationJson(op.payloadJson)
                        if (notif != null) notificationDataSource.addNotification(notif)
                    }
                    "MARK_READ" -> notificationDataSource.markNotificationAsRead(op.entityId)
                    "MARK_ALL_READ" -> notificationDataSource.markAllNotificationsAsRead(op.entityId.ifBlank { null })
                    "DELETE" -> notificationDataSource.deleteNotification(op.entityId)
                    "DELETE_ALL_READ" -> notificationDataSource.deleteAllReadNotifications(op.entityId.ifBlank { null })
                }
            }
            "ANNOUNCEMENT" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val ann = parseAnnouncementJson(op.payloadJson)
                        if (ann != null) notificationDataSource.updateAnnouncement(ann)
                    }
                    "DELETE" -> notificationDataSource.deleteAnnouncement(op.entityId)
                }
            }
            "QURAN_RECITATION" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val rec = parseQuranRecitationJson(op.payloadJson)
                        if (rec != null) quranDataSource.saveRecitationRecord(rec)
                    }
                    "DELETE" -> quranDataSource.deleteRecitationRecord(op.entityId)
                }
            }
            "QURAN_PLAN" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val plan = parseQuranPlanJson(op.payloadJson)
                        if (plan != null) quranDataSource.saveMemorizationPlan(plan)
                    }
                    "DELETE" -> quranDataSource.deleteMemorizationPlan(op.entityId)
                    "UPDATE_STATUS" -> {
                        val status = try { MemorizationPlanStatus.valueOf(op.payloadJson) } catch (e: Exception) { MemorizationPlanStatus.NOT_STARTED }
                        quranDataSource.updatePlanStatus(op.entityId, status)
                    }
                }
            }
            "SAVED_REPORT" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val rep = parseSavedReportJson(op.payloadJson)
                        if (rep != null) reportDataSource.saveReport(rep)
                    }
                    "DELETE" -> reportDataSource.deleteSavedReport(op.entityId)
                }
            }
            "SCHEDULE" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val evt = parseScheduleJson(op.payloadJson)
                        if (evt != null) scheduleDataSource.updateScheduleEvent(evt)
                    }
                    "CANCEL" -> scheduleDataSource.cancelScheduleEvent(op.entityId, op.payloadJson)
                    "DELETE" -> scheduleDataSource.deleteScheduleEvent(op.entityId)
                }
            }
            "SETTINGS" -> {
                val instSettings = parseInstitutionSettingsJson(op.payloadJson)
                if (instSettings != null) settingsDataSource.saveInstitutionSettings(instSettings)
            }
            "USER" -> {
                val user = parseUserJson(op.payloadJson)
                if (user != null) settingsDataSource.updateUserProfile(user)
            }
            "USER_STATUS" -> {
                val isActive = op.payloadJson.toBoolean()
                settingsDataSource.setUserActiveStatus(op.entityId, isActive)
            }
            "DIRECT_MESSAGE" -> {
                when (op.operation) {
                    "UPSERT" -> {
                        val msg = parseDirectMessageJson(op.payloadJson)
                        if (msg != null) directMessageDataSource.saveMessage(msg)
                    }
                    "DELETE" -> directMessageDataSource.deleteMessage(op.entityId)
                }
            }
        }
    }

    // Helper fetchers from direct queries or JSON
    private suspend fun studentFromEntityId(id: String): Student? {
        return database.studentDao().getStudentByIdDirect(id)?.toDomain()
    }

    private suspend fun classRoomFromEntityId(id: String): ClassRoom? {
        val flow = database.classRoomDao().getClassRoomById(id)
        return flow.firstOrNull()?.toDomain()
    }

    private suspend fun assignmentFromEntityId(id: String): Assignment? {
        return database.assignmentDao().getAssignmentById(id).firstOrNull()?.toDomain()
    }

    private suspend fun submissionFromEntityId(id: String): Submission? {
        return database.submissionDao().getAllSubmissions().firstOrNull()?.find { it.id == id }?.toDomain()
    }

    private suspend fun examFromEntityId(id: String): Exam? {
        return database.examDao().getExamById(id).firstOrNull()?.toDomain()
    }

    // Remote pull to populate / sync Room cache from Firestore when online
    private fun startRemotePull() {
        val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            Log.d(tag, "Remote pull skipped: User is not authenticated")
            return
        }
        val now = System.currentTimeMillis()
        if (isPullInProgress || (now - lastPullTimestamp < 45_000L)) return
        isPullInProgress = true
        lastPullTimestamp = now

        syncScope.launch {
            try {
                try {
                    // Pull students
                    studentDataSource.getStudents().take(1).collect { list ->
                        val clean = list.filter { !it.id.startsWith("std_quran_") }
                        if (clean.isNotEmpty()) {
                            database.studentDao().insertStudents(clean.map { StudentEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull students note: ${e.message}") }

                try {
                    // Pull classrooms
                    classDataSource.getClassRooms().take(1).collect { list ->
                        if (list.isNotEmpty()) {
                            database.classRoomDao().insertClassRooms(list.map { ClassRoomEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull classrooms note: ${e.message}") }

                try {
                    // Pull attendance records
                    attendanceDataSource.getAllAttendanceRecords().take(1).collect { list ->
                        val clean = list.filter { !it.studentId.startsWith("std_quran_") }.map { r ->
                            val canonicalId = if (r.studentId.isNotBlank() && r.date.isNotBlank()) "${r.studentId}_${r.date}" else r.id
                            r.copy(id = canonicalId, attendanceId = canonicalId)
                        }
                        if (clean.isNotEmpty()) {
                            database.attendanceDao().insertAttendanceRecords(clean.map { AttendanceEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull attendance note: ${e.message}") }

                try {
                    // Pull assignments
                    assignmentDataSource.getAssignments().take(1).collect { list ->
                        if (list.isNotEmpty()) {
                            database.assignmentDao().insertAssignments(list.map { AssignmentEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull assignments note: ${e.message}") }

                try {
                    // Pull exams (questions are fetched lazily when viewing an exam)
                    examDataSource.getExams().take(1).collect { list ->
                        if (list.isNotEmpty()) {
                            database.examDao().insertExams(list.map { ExamEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull exams note: ${e.message}") }

                try {
                    // Pull announcements
                    notificationDataSource.getAnnouncements(null, null, null).take(1).collect { list ->
                        if (list.isNotEmpty()) {
                            database.announcementDao().insertAnnouncements(list.map { AnnouncementEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull announcements note: ${e.message}") }

                try {
                    // Pull Quran recitations
                    quranDataSource.getRecitations(null, null, null).take(1).collect { list ->
                        val clean = list.filter { !it.studentId.startsWith("std_quran_") }
                        if (clean.isNotEmpty()) {
                            database.quranDao().insertRecitations(clean.map { QuranRecitationEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull quran recitations note: ${e.message}") }

                try {
                    // Pull Quran plans
                    quranDataSource.getMemorizationPlans(null, null, null).take(1).collect { list ->
                        val clean = list.filter { !it.studentId.startsWith("std_quran_") }
                        if (clean.isNotEmpty()) {
                            database.quranDao().insertPlans(clean.map { QuranPlanEntity.fromDomain(it) })
                        }
                    }
                } catch (e: Exception) { Log.w(tag, "Remote pull quran plans note: ${e.message}") }

            try {
                // Pull Schedule events
                scheduleDataSource.getScheduleEvents(null, null, null, null, null).take(1).collect { list ->
                    if (list.isNotEmpty()) {
                        database.scheduleDao().insertScheduleEvents(list.map { ScheduleEntity.fromDomain(it) })
                    }
                }
            } catch (e: Exception) { Log.w(tag, "Remote pull schedule note: ${e.message}") }

            try {
                // Pull Direct Messages
                directMessageDataSource.getMessages("").take(1).collect { list ->
                    if (list.isNotEmpty()) {
                        database.directMessageDao().insertMessages(list.map { DirectMessageEntity.fromDomain(it) })
                    }
                }
            } catch (e: Exception) { Log.w(tag, "Remote pull direct messages note: ${e.message}") }
        } finally {
            isPullInProgress = false
        }
    }
}

    // JSON Parsers for payloads
    private fun parseAttendanceListJson(jsonStr: String): List<AttendanceRecord> {
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<AttendanceRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    AttendanceRecord(
                        id = obj.optString("id", ""),
                        attendanceId = obj.optString("attendanceId", ""),
                        studentId = obj.optString("studentId", ""),
                        studentName = obj.optString("studentName", ""),
                        classId = obj.optString("classId", ""),
                        classRoomId = obj.optString("classRoomId", ""),
                        teacherId = obj.optString("teacherId", ""),
                        date = obj.optString("date", ""),
                        status = try { AttendanceStatus.valueOf(obj.optString("status", "PRESENT")) } catch (e: Exception) { AttendanceStatus.PRESENT },
                        checkInTime = obj.optString("checkInTime", ""),
                        note = obj.optString("note", ""),
                        notes = obj.optString("notes", ""),
                        modifiedBy = obj.optString("modifiedBy", ""),
                        createdAt = obj.optLong("createdAt", 0L),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseStudentNoteJson(jsonStr: String): StudentNote? {
        return try {
            val obj = JSONObject(jsonStr)
            StudentNote(
                id = obj.optString("id", ""),
                studentId = obj.optString("studentId", ""),
                teacherId = obj.optString("teacherId", ""),
                teacherName = obj.optString("teacherName", "الأستاذ أمجد"),
                text = obj.optString("text", ""),
                content = obj.optString("content", ""),
                date = obj.optString("date", ""),
                time = obj.optString("time", ""),
                createdAt = obj.optLong("createdAt", 0L),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseQuestionJson(jsonStr: String): Question? {
        return try {
            val obj = JSONObject(jsonStr)
            val optionsArr = obj.optJSONArray("options")
            val options = mutableListOf<String>()
            if (optionsArr != null) {
                for (i in 0 until optionsArr.length()) options.add(optionsArr.getString(i))
            }
            Question(
                id = obj.optString("id", ""),
                examId = obj.optString("examId", ""),
                text = obj.optString("text", ""),
                type = try { QuestionType.valueOf(obj.optString("type", "MULTIPLE_CHOICE")) } catch (e: Exception) { QuestionType.MULTIPLE_CHOICE },
                points = obj.optInt("points", 1),
                options = options,
                correctAnswer = obj.optString("correctAnswer", ""),
                order = obj.optInt("order", 0)
            )
        } catch (e: Exception) { null }
    }

    private fun parseQuestionBankItemJson(jsonStr: String): QuestionBankItem? {
        return try {
            val obj = JSONObject(jsonStr)
            val optionsArr = obj.optJSONArray("options")
            val options = mutableListOf<String>()
            if (optionsArr != null) {
                for (i in 0 until optionsArr.length()) options.add(optionsArr.getString(i))
            }
            QuestionBankItem(
                id = obj.optString("id", ""),
                teacherId = obj.optString("teacherId", ""),
                text = obj.optString("text", ""),
                type = try { QuestionType.valueOf(obj.optString("type", "MULTIPLE_CHOICE")) } catch (e: Exception) { QuestionType.MULTIPLE_CHOICE },
                points = obj.optInt("points", 1),
                options = options,
                correctAnswer = obj.optString("correctAnswer", ""),
                subject = obj.optString("subject", ""),
                grade = obj.optString("grade", ""),
                topic = obj.optString("topic", ""),
                difficulty = try { QuestionDifficulty.valueOf(obj.optString("difficulty", "MEDIUM")) } catch (e: Exception) { QuestionDifficulty.MEDIUM },
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseExamSubmissionJson(jsonStr: String): ExamSubmission? {
        return try {
            val obj = JSONObject(jsonStr)
            val answers = mutableMapOf<String, String>()
            val ansObj = obj.optJSONObject("answers")
            if (ansObj != null) {
                val keys = ansObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    answers[k] = ansObj.optString(k, "")
                }
            }
            val questionScores = mutableMapOf<String, Int>()
            val qsObj = obj.optJSONObject("questionScores")
            if (qsObj != null) {
                val keys = qsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    questionScores[k] = qsObj.optInt(k, 0)
                }
            }
            val needsGrading = obj.optBoolean("needsGrading", false) || obj.optBoolean("manualGradingRequired", false)
            val teacherNotes = obj.optString("teacherNotes", "").ifBlank { obj.optString("teacherFeedback", "") }
            ExamSubmission(
                id = obj.optString("id", ""),
                examId = obj.optString("examId", ""),
                examTitle = obj.optString("examTitle", ""),
                studentId = obj.optString("studentId", ""),
                uid = obj.optString("uid", ""),
                teacherId = obj.optString("teacherId", ""),
                studentName = obj.optString("studentName", ""),
                score = obj.optInt("score", 0),
                percentage = obj.optDouble("percentage", 0.0),
                status = try { ExamSubmissionStatus.valueOf(obj.optString("status", "NOT_TAKEN")) } catch (e: Exception) { ExamSubmissionStatus.NOT_TAKEN },
                answers = answers,
                questionScores = questionScores,
                correctCount = obj.optInt("correctCount", 0),
                wrongCount = obj.optInt("wrongCount", 0),
                unansweredCount = obj.optInt("unansweredCount", 0),
                attempts = obj.optInt("attempts", 1),
                needsGrading = needsGrading,
                manualGradingRequired = needsGrading,
                gradingStatus = obj.optString("gradingStatus", "AUTO_GRADED"),
                teacherNotes = teacherNotes,
                teacherFeedback = teacherNotes,
                tabSwitches = obj.optInt("tabSwitches", 0),
                startedAt = obj.optLong("startedAt", 0L),
                submittedAt = obj.optLong("submittedAt", 0L),
                gradedAt = obj.optLong("gradedAt", 0L),
                examCode = obj.optString("examCode", "")
            )
        } catch (e: Exception) { null }
    }

    private fun parseNotificationJson(jsonStr: String): Notification? {
        return try {
            val obj = JSONObject(jsonStr)
            Notification(
                id = obj.optString("id", ""),
                title = obj.optString("title", ""),
                content = obj.optString("content", ""),
                message = obj.optString("message", ""),
                body = obj.optString("body", ""),
                type = try { NotificationType.valueOf(obj.optString("type", "NEW_ANNOUNCEMENT")) } catch (e: Exception) { NotificationType.NEW_ANNOUNCEMENT },
                date = obj.optString("date", ""),
                time = obj.optString("time", ""),
                sender = obj.optString("sender", ""),
                senderId = obj.optString("senderId", ""),
                userId = obj.optString("userId", ""),
                targetUserId = obj.optString("targetUserId", ""),
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseAnnouncementJson(jsonStr: String): Announcement? {
        return try {
            val obj = JSONObject(jsonStr)
            val studentsArr = obj.optJSONArray("targetStudents")
            val studentsList = mutableListOf<String>()
            if (studentsArr != null) {
                for (i in 0 until studentsArr.length()) {
                    studentsList.add(studentsArr.getString(i))
                }
            }
            val readArr = obj.optJSONArray("readByStudentIds")
            val readList = mutableListOf<String>()
            if (readArr != null) {
                for (i in 0 until readArr.length()) {
                    readList.add(readArr.getString(i))
                }
            }
            val body = obj.optString("body", obj.optString("content", ""))
            Announcement(
                id = obj.optString("id", ""),
                announcementId = obj.optString("announcementId", obj.optString("id", "")),
                title = obj.optString("title", ""),
                body = body,
                content = body,
                sectionId = obj.optString("sectionId", "quran"),
                priority = obj.optString("priority", "NORMAL"),
                type = obj.optString("type", "عام"),
                targetType = try { AnnouncementTargetType.valueOf(obj.optString("targetType", "ALL_STUDENTS")) } catch (e: Exception) { AnnouncementTargetType.ALL_STUDENTS },
                targetStudents = studentsList,
                date = obj.optString("date", ""),
                time = obj.optString("time", ""),
                classId = obj.optString("classId", ""),
                studentId = obj.optString("studentId", ""),
                teacherId = obj.optString("teacherId", ""),
                createdBy = obj.optString("createdBy", obj.optString("teacherId", "")),
                isPinned = obj.optBoolean("isPinned", false),
                status = try { AnnouncementStatus.valueOf(obj.optString("status", "PUBLISHED")) } catch (e: Exception) { AnnouncementStatus.PUBLISHED },
                publishedAt = obj.optLong("publishedAt", 0L),
                readByStudentIds = readList,
                createdAt = obj.optLong("createdAt", 0L),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseQuranRecitationJson(jsonStr: String): QuranRecitationRecord? {
        return try {
            val obj = JSONObject(jsonStr)
            QuranRecitationRecord(
                id = obj.optString("id", ""),
                studentId = obj.optString("studentId", ""),
                studentName = obj.optString("studentName", ""),
                classId = obj.optString("classId", ""),
                teacherId = obj.optString("teacherId", ""),
                juz = obj.optInt("juz", 1),
                surahNumber = obj.optInt("surahNumber", 1),
                surahName = obj.optString("surahName", ""),
                surah = obj.optString("surah", ""),
                fromAyah = obj.optInt("fromAyah", 1),
                toAyah = obj.optInt("toAyah", 1),
                type = try { RecitationType.valueOf(obj.optString("type", "NEW_MEMORIZATION")) } catch (e: Exception) { RecitationType.NEW_MEMORIZATION },
                date = obj.optString("date", ""),
                score = obj.optInt("score", 100),
                notes = obj.optString("notes", ""),
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseQuranPlanJson(jsonStr: String): QuranMemorizationPlan? {
        return try {
            val obj = JSONObject(jsonStr)
            QuranMemorizationPlan(
                id = obj.optString("id", ""),
                studentId = obj.optString("studentId", ""),
                studentName = obj.optString("studentName", ""),
                classId = obj.optString("classId", ""),
                teacherId = obj.optString("teacherId", ""),
                surahNumber = obj.optInt("surahNumber", 1),
                surahName = obj.optString("surahName", ""),
                fromAyah = obj.optInt("fromAyah", 1),
                toAyah = obj.optInt("toAyah", 1),
                startDate = obj.optString("startDate", ""),
                expectedDate = obj.optString("expectedDate", ""),
                status = try { MemorizationPlanStatus.valueOf(obj.optString("status", "NOT_STARTED")) } catch (e: Exception) { MemorizationPlanStatus.NOT_STARTED },
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseSavedReportJson(jsonStr: String): SavedReport? {
        return try {
            val obj = JSONObject(jsonStr)
            SavedReport(
                id = obj.optString("id", ""),
                teacherId = obj.optString("teacherId", ""),
                title = obj.optString("title", ""),
                targetId = obj.optString("targetId", ""),
                targetName = obj.optString("targetName", ""),
                period = obj.optString("period", ""),
                summaryText = obj.optString("summaryText", ""),
                overallScore = obj.optDouble("overallScore", 0.0).toFloat(),
                notes = obj.optString("notes", ""),
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseScheduleJson(jsonStr: String): ScheduleEvent? {
        return try {
            val obj = JSONObject(jsonStr)
            ScheduleEvent(
                id = obj.optString("id", ""),
                teacherId = obj.optString("teacherId", ""),
                title = obj.optString("title", ""),
                description = obj.optString("description", ""),
                classId = obj.optString("classId", ""),
                className = obj.optString("className", ""),
                date = obj.optString("date", ""),
                startTime = obj.optString("startTime", "16:00"),
                endTime = obj.optString("endTime", "17:00"),
                startAt = obj.optLong("startAt", 0L),
                endAt = obj.optLong("endAt", 0L),
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }

    private fun parseInstitutionSettingsJson(jsonStr: String): InstitutionSettings? {
        return try {
            val obj = JSONObject(jsonStr)
            InstitutionSettings(
                id = obj.optString("id", "general"),
                schoolName = obj.optString("schoolName", ""),
                circleName = obj.optString("circleName", ""),
                academicYear = obj.optString("academicYear", ""),
                teacherName = obj.optString("teacherName", ""),
                phone = obj.optString("phone", ""),
                email = obj.optString("email", ""),
                address = obj.optString("address", "")
            )
        } catch (e: Exception) { null }
    }

    private fun parseUserJson(jsonStr: String): AppUser? {
        return try {
            val obj = JSONObject(jsonStr)
            AppUser(
                id = obj.optString("id", ""),
                uid = obj.optString("uid", ""),
                name = obj.optString("name", ""),
                email = obj.optString("email", ""),
                phone = obj.optString("phone", ""),
                role = try { UserRole.valueOf(obj.optString("role", "STUDENT")) } catch (e: Exception) { UserRole.STUDENT },
                isActive = obj.optBoolean("isActive", true),
                isTeacher = obj.optBoolean("isTeacher", false),
                classId = obj.optString("classId", ""),
                className = obj.optString("className", "")
            )
        } catch (e: Exception) { null }
    }

    private fun parseDirectMessageJson(jsonStr: String): DirectMessage? {
        return try {
            val obj = JSONObject(jsonStr)
            DirectMessage(
                id = obj.optString("id", ""),
                conversationId = obj.optString("conversationId", ""),
                sectionId = obj.optString("sectionId", "quran"),
                senderId = obj.optString("senderId", ""),
                senderName = obj.optString("senderName", ""),
                senderRole = obj.optString("senderRole", "TEACHER"),
                recipientId = obj.optString("recipientId", ""),
                recipientName = obj.optString("recipientName", ""),
                recipientRole = obj.optString("recipientRole", "STUDENT"),
                studentId = obj.optString("studentId", ""),
                studentName = obj.optString("studentName", ""),
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                category = MessageCategory.fromString(obj.optString("category", "GENERAL")),
                priority = MessagePriority.fromString(obj.optString("priority", "NORMAL")),
                relatedType = obj.optString("relatedType", ""),
                relatedId = obj.optString("relatedId", ""),
                relatedTitle = obj.optString("relatedTitle", ""),
                isRead = obj.optBoolean("isRead", false),
                readAt = obj.optLong("readAt", 0L),
                isStarred = obj.optBoolean("isStarred", false),
                isPinned = obj.optBoolean("isPinned", false),
                isArchived = obj.optBoolean("isArchived", false),
                date = obj.optString("date", ""),
                time = obj.optString("time", ""),
                createdAt = obj.optLong("createdAt", 0L)
            )
        } catch (e: Exception) { null }
    }
}

