package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.*

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val grade: String,
    val classRoom: String,
    val parentName: String,
    val phone: String,
    val email: String,
    val notes: String,
    val averageScore: Double,
    val status: String, // ACTIVE, INACTIVE
    val avatarUrl: String?,
    val uid: String?,
    val studentNumber: String,
    val classId: String,
    val teacherId: String,
    val studentType: String = "school",
    val createdAt: Long,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): Student = Student(
        id = id,
        name = name,
        grade = grade,
        classRoom = classRoom,
        parentName = parentName,
        phone = phone,
        email = email,
        notes = notes,
        averageScore = averageScore,
        status = try { StudentStatus.valueOf(status) } catch (e: Exception) { StudentStatus.ACTIVE },
        avatarUrl = avatarUrl,
        uid = uid,
        studentNumber = studentNumber,
        classId = classId,
        teacherId = teacherId,
        studentType = studentType,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(student: Student, updatedAt: Long = System.currentTimeMillis()): StudentEntity = StudentEntity(
            id = student.id,
            name = student.name,
            grade = student.grade,
            classRoom = student.classRoom,
            parentName = student.parentName,
            phone = student.phone,
            email = student.email,
            notes = student.notes,
            averageScore = student.averageScore,
            status = student.status.name,
            avatarUrl = student.avatarUrl,
            uid = student.uid,
            studentNumber = student.studentNumber,
            classId = student.classId,
            teacherId = student.teacherId,
            studentType = student.studentType,
            createdAt = student.createdAt,
            updatedAt = updatedAt
        )
    }
}

@Entity(tableName = "classrooms")
data class ClassRoomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val grade: String,
    val description: String,
    val studentCount: Int,
    val averageScore: Double,
    val teacherId: String,
    val teacherName: String,
    val academicYear: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): ClassRoom = ClassRoom(
        id = id,
        name = name,
        grade = grade,
        description = description,
        studentCount = studentCount,
        averageScore = averageScore,
        teacherId = teacherId,
        teacherName = teacherName,
        academicYear = academicYear,
        status = try { ClassStatus.valueOf(status) } catch (e: Exception) { ClassStatus.ACTIVE },
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(c: ClassRoom, updatedAt: Long = System.currentTimeMillis()): ClassRoomEntity = ClassRoomEntity(
            id = c.id,
            name = c.name,
            grade = c.grade,
            description = c.description,
            studentCount = c.studentCount,
            averageScore = c.averageScore,
            teacherId = c.teacherId,
            teacherName = c.teacherName,
            academicYear = c.academicYear,
            status = c.status.name,
            createdAt = c.createdAt,
            updatedAt = updatedAt
        )
    }
}

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val instructions: String,
    val subject: String,
    val grade: String,
    val classRoom: String,
    val classId: String,
    val sectionId: String = "",
    val assignmentType: String = "واجب دراسي",
    val teacherId: String,
    val studentIds: List<String>,
    val startDate: String,
    val startTime: String,
    val dueDate: String,
    val dueTime: String,
    val startAt: String,
    val dueAt: String,
    val status: String,
    val submissionType: String,
    val maxScore: Int,
    val totalScore: Int,
    val totalStudents: Int,
    val submittedCount: Int,
    val attachmentUrl: String,
    val attachmentName: String,
    val attachments: List<String>,
    val preventLateSubmission: Boolean,
    val allowResubmission: Boolean,
    val reminderOption: String,
    val publishedAt: Long,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): Assignment = Assignment(
        id = id,
        title = title,
        description = description,
        instructions = instructions,
        subject = subject,
        grade = grade,
        classRoom = classRoom,
        classId = classId,
        sectionId = sectionId,
        assignmentType = assignmentType,
        teacherId = teacherId,
        studentIds = studentIds,
        startDate = startDate,
        startTime = startTime,
        dueDate = dueDate,
        dueTime = dueTime,
        startAt = startAt,
        dueAt = dueAt,
        status = try { AssignmentStatus.valueOf(status) } catch (e: Exception) { AssignmentStatus.DRAFT },
        submissionType = try { SubmissionType.valueOf(submissionType) } catch (e: Exception) { SubmissionType.TEXT_AND_FILE },
        maxScore = maxScore,
        totalScore = totalScore,
        totalStudents = totalStudents,
        submittedCount = submittedCount,
        attachmentUrl = attachmentUrl,
        attachmentName = attachmentName,
        attachments = attachments,
        preventLateSubmission = preventLateSubmission,
        allowResubmission = allowResubmission,
        reminderOption = reminderOption,
        publishedAt = publishedAt,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(a: Assignment): AssignmentEntity = AssignmentEntity(
            id = a.id,
            title = a.title,
            description = a.description,
            instructions = a.instructions,
            subject = a.subject,
            grade = a.grade,
            classRoom = a.classRoom,
            classId = a.classId,
            sectionId = a.sectionId,
            assignmentType = a.assignmentType,
            teacherId = a.teacherId,
            studentIds = a.studentIds,
            startDate = a.startDate,
            startTime = a.startTime,
            dueDate = a.dueDate,
            dueTime = a.dueTime,
            startAt = a.startAt,
            dueAt = a.dueAt,
            status = a.status.name,
            submissionType = a.submissionType.name,
            maxScore = a.maxScore,
            totalScore = a.totalScore,
            totalStudents = a.totalStudents,
            submittedCount = a.submittedCount,
            attachmentUrl = a.attachmentUrl,
            attachmentName = a.attachmentName,
            attachments = a.attachments,
            preventLateSubmission = a.preventLateSubmission,
            allowResubmission = a.allowResubmission,
            reminderOption = a.reminderOption,
            publishedAt = a.publishedAt,
            createdAt = a.createdAt,
            updatedAt = if (a.updatedAt > 0L) a.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "submissions")
data class SubmissionEntity(
    @PrimaryKey val id: String,
    val assignmentId: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val studentName: String,
    val answer: String,
    val textAnswer: String,
    val attachmentUrl: String,
    val attachmentName: String,
    val attachments: List<String>,
    val fileType: String,
    val status: String,
    val isLate: Boolean,
    val score: Int?,
    val shortRating: String,
    val notes: String,
    val feedback: String,
    val teacherFeedback: String,
    val submittedAt: Long,
    val gradedAt: Long
) {
    fun toDomain(): Submission = Submission(
        id = id,
        assignmentId = assignmentId,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        studentName = studentName,
        answer = answer,
        textAnswer = textAnswer,
        attachmentUrl = attachmentUrl,
        attachmentName = attachmentName,
        attachments = attachments,
        fileType = fileType,
        status = try { SubmissionStatus.valueOf(status) } catch (e: Exception) { SubmissionStatus.NOT_SUBMITTED },
        isLate = isLate,
        score = score,
        shortRating = shortRating,
        notes = notes,
        feedback = feedback,
        teacherFeedback = teacherFeedback,
        submittedAt = submittedAt,
        gradedAt = gradedAt
    )

    companion object {
        fun fromDomain(s: Submission): SubmissionEntity = SubmissionEntity(
            id = s.id,
            assignmentId = s.assignmentId,
            studentId = s.studentId,
            teacherId = s.teacherId,
            classId = s.classId,
            studentName = s.studentName,
            answer = s.answer,
            textAnswer = s.textAnswer,
            attachmentUrl = s.attachmentUrl,
            attachmentName = s.attachmentName,
            attachments = s.attachments,
            fileType = s.fileType,
            status = s.status.name,
            isLate = s.isLate,
            score = s.score,
            shortRating = s.shortRating,
            notes = s.notes,
            feedback = s.feedback,
            teacherFeedback = s.teacherFeedback,
            submittedAt = s.submittedAt,
            gradedAt = s.gradedAt
        )
    }
}

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val subject: String,
    val grade: String,
    val classRoom: String,
    val classId: String,
    val teacherId: String,
    val studentType: String = "school",
    val date: String,
    val startDate: String,
    val startTime: String,
    val endDate: String,
    val endTime: String,
    val durationMinutes: Int,
    val totalQuestions: Int,
    val maxScore: Int,
    val totalScore: Int,
    val status: String,
    val studentsCount: Int,
    val allowReview: Boolean,
    val allowedAttempts: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val accessCode: String = "",
    val isAccessCodeEnabled: Boolean = true
) {
    fun toDomain(): Exam = Exam(
        id = id,
        title = title,
        description = description,
        subject = subject,
        grade = grade,
        classRoom = classRoom,
        classId = classId,
        teacherId = teacherId,
        studentType = studentType,
        date = date,
        startDate = startDate,
        startTime = startTime,
        endDate = endDate,
        endTime = endTime,
        durationMinutes = durationMinutes,
        totalQuestions = totalQuestions,
        maxScore = maxScore,
        totalScore = totalScore,
        status = try { ExamStatus.valueOf(status) } catch (e: Exception) { ExamStatus.DRAFT },
        studentsCount = studentsCount,
        allowReview = allowReview,
        allowedAttempts = allowedAttempts,
        createdAt = createdAt,
        updatedAt = updatedAt,
        accessCode = accessCode,
        isAccessCodeEnabled = isAccessCodeEnabled
    )

    companion object {
        fun fromDomain(e: Exam): ExamEntity = ExamEntity(
            id = e.id,
            title = e.title,
            description = e.description,
            subject = e.subject,
            grade = e.grade,
            classRoom = e.classRoom,
            classId = e.classId,
            teacherId = e.teacherId,
            studentType = e.studentType,
            date = e.date,
            startDate = e.startDate,
            startTime = e.startTime,
            endDate = e.endDate,
            endTime = e.endTime,
            durationMinutes = e.durationMinutes,
            totalQuestions = e.totalQuestions,
            maxScore = e.maxScore,
            totalScore = e.totalScore,
            status = e.status.name,
            studentsCount = e.studentsCount,
            allowReview = e.allowReview,
            allowedAttempts = e.allowedAttempts,
            createdAt = e.createdAt,
            updatedAt = if (e.updatedAt > 0L) e.updatedAt else System.currentTimeMillis(),
            accessCode = e.accessCode,
            isAccessCodeEnabled = e.isAccessCodeEnabled
        )
    }
}

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val text: String,
    val type: String,
    val points: Int,
    val options: List<String>,
    val correctAnswer: String,
    val order: Int
) {
    fun toDomain(): Question = Question(
        id = id,
        examId = examId,
        text = text,
        type = try { QuestionType.valueOf(type) } catch (e: Exception) { QuestionType.MULTIPLE_CHOICE },
        points = points,
        options = options,
        correctAnswer = correctAnswer,
        order = order
    )

    companion object {
        fun fromDomain(q: Question): QuestionEntity = QuestionEntity(
            id = q.id,
            examId = q.examId,
            text = q.text,
            type = q.type.name,
            points = q.points,
            options = q.options,
            correctAnswer = q.correctAnswer,
            order = q.order
        )
    }
}

@Entity(tableName = "question_bank")
data class QuestionBankEntity(
    @PrimaryKey val id: String,
    val teacherId: String,
    val text: String,
    val type: String,
    val points: Int,
    val options: List<String>,
    val correctAnswer: String,
    val subject: String,
    val grade: String,
    val topic: String,
    val difficulty: String,
    val createdAt: Long
) {
    fun toDomain(): QuestionBankItem = QuestionBankItem(
        id = id,
        teacherId = teacherId,
        text = text,
        type = try { QuestionType.valueOf(type) } catch (e: Exception) { QuestionType.MULTIPLE_CHOICE },
        points = points,
        options = options,
        correctAnswer = correctAnswer,
        subject = subject,
        grade = grade,
        topic = topic,
        difficulty = try { QuestionDifficulty.valueOf(difficulty) } catch (e: Exception) { QuestionDifficulty.MEDIUM },
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(item: QuestionBankItem): QuestionBankEntity = QuestionBankEntity(
            id = item.id,
            teacherId = item.teacherId,
            text = item.text,
            type = item.type.name,
            points = item.points,
            options = item.options,
            correctAnswer = item.correctAnswer,
            subject = item.subject,
            grade = item.grade,
            topic = item.topic,
            difficulty = item.difficulty.name,
            createdAt = item.createdAt
        )
    }
}

@Entity(tableName = "exam_submissions")
data class ExamSubmissionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val examTitle: String,
    val studentId: String,
    val uid: String = "",
    val teacherId: String,
    val studentName: String,
    val score: Int,
    val percentage: Double,
    val status: String,
    val answers: Map<String, String>,
    val questionScores: Map<String, Int> = emptyMap(),
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val attempts: Int,
    val needsGrading: Boolean = false,
    val manualGradingRequired: Boolean = false,
    val gradingStatus: String = "AUTO_GRADED",
    val teacherNotes: String = "",
    val teacherFeedback: String = "",
    val tabSwitches: Int,
    val startedAt: Long,
    val submittedAt: Long,
    val gradedAt: Long,
    val examCode: String = ""
) {
    fun toDomain(): ExamSubmission = ExamSubmission(
        id = id,
        examId = examId,
        examTitle = examTitle,
        studentId = studentId,
        uid = uid.ifBlank { studentId },
        teacherId = teacherId,
        studentName = studentName,
        score = score,
        percentage = percentage,
        status = try { ExamSubmissionStatus.valueOf(status) } catch (e: Exception) { ExamSubmissionStatus.NOT_TAKEN },
        answers = answers,
        questionScores = questionScores,
        correctCount = correctCount,
        wrongCount = wrongCount,
        unansweredCount = unansweredCount,
        attempts = attempts,
        needsGrading = needsGrading || manualGradingRequired,
        manualGradingRequired = manualGradingRequired || needsGrading,
        gradingStatus = gradingStatus,
        teacherNotes = teacherNotes.ifBlank { teacherFeedback },
        teacherFeedback = teacherFeedback.ifBlank { teacherNotes },
        tabSwitches = tabSwitches,
        startedAt = startedAt,
        submittedAt = submittedAt,
        gradedAt = gradedAt,
        examCode = examCode
    )

    companion object {
        fun fromDomain(s: ExamSubmission): ExamSubmissionEntity = ExamSubmissionEntity(
            id = s.id,
            examId = s.examId,
            examTitle = s.examTitle,
            studentId = s.studentId,
            uid = s.uid.ifBlank { s.studentId },
            teacherId = s.teacherId,
            studentName = s.studentName,
            score = s.score,
            percentage = s.percentage,
            status = s.status.name,
            answers = s.answers,
            questionScores = s.questionScores,
            correctCount = s.correctCount,
            wrongCount = s.wrongCount,
            unansweredCount = s.unansweredCount,
            attempts = s.attempts,
            needsGrading = s.needsGrading || s.manualGradingRequired,
            manualGradingRequired = s.manualGradingRequired || s.needsGrading,
            gradingStatus = s.gradingStatus,
            teacherNotes = s.teacherNotes.ifBlank { s.teacherFeedback },
            teacherFeedback = s.teacherFeedback.ifBlank { s.teacherNotes },
            tabSwitches = s.tabSwitches,
            startedAt = s.startedAt,
            submittedAt = s.submittedAt,
            gradedAt = s.gradedAt,
            examCode = s.examCode
        )
    }
}

@Entity(tableName = "attendance_records")
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val attendanceId: String,
    val studentId: String,
    val studentName: String,
    val classId: String,
    val classRoomId: String,
    val teacherId: String,
    val studentType: String = "school",
    val date: String,
    val status: String,
    val checkInTime: String,
    val note: String,
    val notes: String,
    val modifiedBy: String,
    val previousStatus: String?,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): AttendanceRecord = AttendanceRecord(
        id = id,
        attendanceId = attendanceId,
        studentId = studentId,
        studentName = studentName,
        classId = classId,
        classRoomId = classRoomId,
        teacherId = teacherId,
        studentType = studentType,
        date = date,
        status = try { AttendanceStatus.valueOf(status) } catch (e: Exception) { AttendanceStatus.PRESENT },
        checkInTime = checkInTime,
        note = note,
        notes = notes,
        modifiedBy = modifiedBy,
        previousStatus = previousStatus?.let { try { AttendanceStatus.valueOf(it) } catch (e: Exception) { null } },
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(r: AttendanceRecord): AttendanceEntity = AttendanceEntity(
            id = r.id,
            attendanceId = r.attendanceId,
            studentId = r.studentId,
            studentName = r.studentName,
            classId = r.classId,
            classRoomId = r.classRoomId,
            teacherId = r.teacherId,
            studentType = r.studentType,
            date = r.date,
            status = r.status.name,
            checkInTime = r.checkInTime,
            note = r.note,
            notes = r.notes,
            modifiedBy = r.modifiedBy,
            previousStatus = r.previousStatus?.name,
            createdAt = r.createdAt,
            updatedAt = if (r.updatedAt > 0L) r.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val notificationId: String,
    val recipientId: String,
    val recipientRole: String,
    val studentId: String = "",
    val studentName: String = "",
    val sectionId: String = "",
    val priority: String = "NORMAL",
    val title: String,
    val content: String,
    val message: String,
    val body: String,
    val type: String,
    val date: String,
    val time: String,
    val sender: String,
    val senderId: String,
    val teacherId: String,
    val userId: String,
    val targetUserId: String,
    val isRead: Boolean,
    val targetId: String?,
    val relatedId: String?,
    val relatedItemId: String?,
    val referenceId: String,
    val relatedType: String,
    val expiresAt: Long,
    val createdAt: Long
) {
    fun toDomain(): Notification = Notification(
        id = id,
        notificationId = notificationId,
        recipientId = recipientId,
        recipientRole = recipientRole,
        studentId = studentId,
        studentName = studentName,
        sectionId = sectionId,
        priority = priority,
        title = title,
        content = content,
        message = message,
        body = body,
        type = try { NotificationType.valueOf(type) } catch (e: Exception) { NotificationType.NEW_ANNOUNCEMENT },
        date = date,
        time = time,
        sender = sender,
        senderId = senderId,
        teacherId = teacherId,
        userId = userId,
        targetUserId = targetUserId,
        isRead = isRead,
        targetId = targetId,
        relatedId = relatedId,
        relatedItemId = relatedItemId,
        referenceId = referenceId,
        relatedType = relatedType,
        expiresAt = expiresAt,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(n: Notification): NotificationEntity = NotificationEntity(
            id = n.id,
            notificationId = n.notificationId,
            recipientId = n.recipientId,
            recipientRole = n.recipientRole,
            studentId = n.studentId,
            studentName = n.studentName,
            sectionId = n.sectionId,
            priority = n.priority,
            title = n.title,
            content = n.content,
            message = n.message,
            body = n.body,
            type = n.type.name,
            date = n.date,
            time = n.time,
            sender = n.sender,
            senderId = n.senderId,
            teacherId = n.teacherId,
            userId = n.userId,
            targetUserId = n.targetUserId,
            isRead = n.isRead,
            targetId = n.targetId,
            relatedId = n.relatedId,
            relatedItemId = n.relatedItemId,
            referenceId = n.referenceId,
            relatedType = n.relatedType,
            expiresAt = n.expiresAt,
            createdAt = n.createdAt
        )
    }
}

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val announcementId: String,
    val title: String,
    val content: String,
    val body: String = "",
    val sectionId: String = "quran",
    val targetType: String,
    val targetStudents: List<String> = emptyList(),
    val targetId: String?,
    val classId: String,
    val studentId: String,
    val priority: String = "NORMAL",
    val type: String,
    val date: String,
    val time: String,
    val createdBy: String = "",
    val teacherId: String,
    val isPinned: Boolean,
    val status: String,
    val expiryDate: String,
    val expiresAt: Long,
    val publishedAt: Long = 0L,
    val readByStudentIds: List<String> = emptyList(),
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): Announcement = Announcement(
        id = id,
        announcementId = announcementId,
        title = title,
        content = content,
        body = body.ifBlank { content },
        sectionId = sectionId.ifBlank { "quran" },
        type = type,
        date = date,
        time = time,
        targetType = try { AnnouncementTargetType.valueOf(targetType) } catch (e: Exception) { AnnouncementTargetType.ALL_STUDENTS },
        targetStudents = targetStudents,
        targetId = targetId,
        classId = classId,
        studentId = studentId,
        priority = priority.ifBlank { "NORMAL" },
        createdBy = createdBy.ifBlank { teacherId },
        teacherId = teacherId.ifBlank { createdBy },
        isPinned = isPinned,
        status = try { AnnouncementStatus.valueOf(status) } catch (e: Exception) { AnnouncementStatus.PUBLISHED },
        expiryDate = expiryDate,
        expiresAt = expiresAt,
        publishedAt = publishedAt,
        readByStudentIds = readByStudentIds,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(a: Announcement): AnnouncementEntity = AnnouncementEntity(
            id = a.id,
            announcementId = a.announcementId,
            title = a.title,
            content = a.content,
            body = a.body.ifBlank { a.content },
            sectionId = a.sectionId.ifBlank { "quran" },
            type = a.type,
            date = a.date,
            time = a.time,
            targetType = a.targetType.name,
            targetStudents = a.targetStudents,
            targetId = a.targetId,
            classId = a.classId,
            studentId = a.studentId,
            priority = a.priority,
            createdBy = a.createdBy.ifBlank { a.teacherId },
            teacherId = a.teacherId.ifBlank { a.createdBy },
            isPinned = a.isPinned,
            status = a.status.name,
            expiryDate = a.expiryDate,
            expiresAt = a.expiresAt,
            publishedAt = a.publishedAt,
            readByStudentIds = a.readByStudentIds,
            createdAt = a.createdAt,
            updatedAt = if (a.updatedAt > 0L) a.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "quran_recitations")
data class QuranRecitationEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val classId: String,
    val teacherId: String,
    val juz: Int,
    val surahNumber: Int,
    val surahName: String,
    val surah: String,
    val fromAyah: Int,
    val toAyah: Int,
    val type: String,
    val date: String,
    val score: Int,
    val performanceLevel: String,
    val memorizationErrors: Int,
    val tajweedErrors: Int,
    val recitationErrors: Int,
    val waqfErrors: Int,
    val errorBreakdown: RecitationErrorBreakdown,
    val detailedErrors: List<QuranDetailedError>,
    val totalErrors: Int,
    val notes: String,
    val teacherNotes: String,
    val planId: String?,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): QuranRecitationRecord = QuranRecitationRecord(
        id = id,
        studentId = studentId,
        studentName = studentName,
        classId = classId,
        teacherId = teacherId,
        juz = juz,
        surahNumber = surahNumber,
        surahName = surahName,
        surah = surah,
        fromAyah = fromAyah,
        toAyah = toAyah,
        type = try { RecitationType.valueOf(type) } catch (e: Exception) { RecitationType.NEW_MEMORIZATION },
        date = date,
        score = score,
        performanceLevel = try { PerformanceLevel.valueOf(performanceLevel) } catch (e: Exception) { PerformanceLevel.EXCELLENT },
        memorizationErrors = memorizationErrors,
        tajweedErrors = tajweedErrors,
        recitationErrors = recitationErrors,
        waqfErrors = waqfErrors,
        errorBreakdown = errorBreakdown,
        detailedErrors = detailedErrors,
        totalErrors = totalErrors,
        notes = notes,
        teacherNotes = teacherNotes,
        planId = planId,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(r: QuranRecitationRecord): QuranRecitationEntity = QuranRecitationEntity(
            id = r.id,
            studentId = r.studentId,
            studentName = r.studentName,
            classId = r.classId,
            teacherId = r.teacherId,
            juz = r.juz,
            surahNumber = r.surahNumber,
            surahName = r.surahName,
            surah = r.surah,
            fromAyah = r.fromAyah,
            toAyah = r.toAyah,
            type = r.type.name,
            date = r.date,
            score = r.score,
            performanceLevel = r.performanceLevel.name,
            memorizationErrors = r.memorizationErrors,
            tajweedErrors = r.tajweedErrors,
            recitationErrors = r.recitationErrors,
            waqfErrors = r.waqfErrors,
            errorBreakdown = r.errorBreakdown,
            detailedErrors = r.detailedErrors,
            totalErrors = r.totalErrors,
            notes = r.notes,
            teacherNotes = r.teacherNotes,
            planId = r.planId,
            createdAt = r.createdAt,
            updatedAt = if (r.updatedAt > 0L) r.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "quran_plans")
data class QuranPlanEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val classId: String,
    val teacherId: String,
    val surahNumber: Int,
    val surahName: String,
    val fromAyah: Int,
    val toAyah: Int,
    val startDate: String,
    val expectedDate: String,
    val completedDate: String?,
    val weeklyGoal: String,
    val monthlyGoal: String,
    val targetAyahsCount: Int,
    val type: String,
    val status: String,
    val teacherNotes: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): QuranMemorizationPlan = QuranMemorizationPlan(
        id = id,
        studentId = studentId,
        studentName = studentName,
        classId = classId,
        teacherId = teacherId,
        surahNumber = surahNumber,
        surahName = surahName,
        fromAyah = fromAyah,
        toAyah = toAyah,
        startDate = startDate,
        expectedDate = expectedDate,
        completedDate = completedDate,
        weeklyGoal = weeklyGoal,
        monthlyGoal = monthlyGoal,
        targetAyahsCount = targetAyahsCount,
        type = try { RecitationType.valueOf(type) } catch (e: Exception) { RecitationType.NEW_MEMORIZATION },
        status = try { MemorizationPlanStatus.valueOf(status) } catch (e: Exception) { MemorizationPlanStatus.NOT_STARTED },
        teacherNotes = teacherNotes,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(p: QuranMemorizationPlan): QuranPlanEntity = QuranPlanEntity(
            id = p.id,
            studentId = p.studentId,
            studentName = p.studentName,
            classId = p.classId,
            teacherId = p.teacherId,
            surahNumber = p.surahNumber,
            surahName = p.surahName,
            fromAyah = p.fromAyah,
            toAyah = p.toAyah,
            startDate = p.startDate,
            expectedDate = p.expectedDate,
            completedDate = p.completedDate,
            weeklyGoal = p.weeklyGoal,
            monthlyGoal = p.monthlyGoal,
            targetAyahsCount = p.targetAyahsCount,
            type = p.type.name,
            status = p.status.name,
            teacherNotes = p.teacherNotes,
            notes = p.notes,
            createdAt = p.createdAt,
            updatedAt = if (p.updatedAt > 0L) p.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "saved_reports")
data class SavedReportEntity(
    @PrimaryKey val id: String,
    val teacherId: String,
    val title: String,
    val type: String,
    val targetId: String,
    val targetName: String,
    val period: String,
    val summaryText: String,
    val overallScore: Float,
    val notes: String,
    val createdAt: Long
) {
    fun toDomain(): SavedReport = SavedReport(
        id = id,
        teacherId = teacherId,
        title = title,
        type = try { ReportType.valueOf(type) } catch (e: Exception) { ReportType.ACADEMIC },
        targetId = targetId,
        targetName = targetName,
        period = period,
        summaryText = summaryText,
        overallScore = overallScore,
        notes = notes,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(r: SavedReport): SavedReportEntity = SavedReportEntity(
            id = r.id,
            teacherId = r.teacherId,
            title = r.title,
            type = r.type.name,
            targetId = r.targetId,
            targetName = r.targetName,
            period = r.period,
            summaryText = r.summaryText,
            overallScore = r.overallScore,
            notes = r.notes,
            createdAt = r.createdAt
        )
    }
}

@Entity(tableName = "schedule_events")
data class ScheduleEntity(
    @PrimaryKey val id: String,
    val teacherId: String,
    val teacherName: String,
    val title: String,
    val description: String,
    val type: String,
    val classId: String,
    val className: String,
    val studentIds: List<String>,
    val date: String,
    val startTime: String,
    val endTime: String,
    val startAt: Long,
    val endAt: Long,
    val visibleToStudents: Boolean,
    val reminderEnabled: Boolean,
    val reminderMinutes: Int,
    val relatedType: String,
    val relatedId: String,
    val relatedTitle: String,
    val isCancelled: Boolean,
    val cancellationReason: String,
    val locationOrLink: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): ScheduleEvent = ScheduleEvent(
        id = id,
        teacherId = teacherId,
        teacherName = teacherName,
        title = title,
        description = description,
        type = try { ScheduleEventType.valueOf(type) } catch (e: Exception) { ScheduleEventType.QURAN_CIRCLE },
        classId = classId,
        className = className,
        studentIds = studentIds,
        date = date,
        startTime = startTime,
        endTime = endTime,
        startAt = startAt,
        endAt = endAt,
        visibleToStudents = visibleToStudents,
        reminderEnabled = reminderEnabled,
        reminderMinutes = reminderMinutes,
        relatedType = relatedType,
        relatedId = relatedId,
        relatedTitle = relatedTitle,
        isCancelled = isCancelled,
        cancellationReason = cancellationReason,
        locationOrLink = locationOrLink,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(e: ScheduleEvent): ScheduleEntity = ScheduleEntity(
            id = e.id,
            teacherId = e.teacherId,
            teacherName = e.teacherName,
            title = e.title,
            description = e.description,
            type = e.type.name,
            classId = e.classId,
            className = e.className,
            studentIds = e.studentIds,
            date = e.date,
            startTime = e.startTime,
            endTime = e.endTime,
            startAt = e.startAt,
            endAt = e.endAt,
            visibleToStudents = e.visibleToStudents,
            reminderEnabled = e.reminderEnabled,
            reminderMinutes = e.reminderMinutes,
            relatedType = e.relatedType,
            relatedId = e.relatedId,
            relatedTitle = e.relatedTitle,
            isCancelled = e.isCancelled,
            cancellationReason = e.cancellationReason,
            locationOrLink = e.locationOrLink,
            createdAt = e.createdAt,
            updatedAt = if (e.updatedAt > 0L) e.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "student_notes")
data class StudentNoteEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val teacherId: String,
    val teacherName: String,
    val text: String,
    val content: String,
    val date: String,
    val time: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): StudentNote = StudentNote(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        teacherName = teacherName,
        text = text,
        content = content,
        date = date,
        time = time,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(n: StudentNote): StudentNoteEntity = StudentNoteEntity(
            id = n.id,
            studentId = n.studentId,
            teacherId = n.teacherId,
            teacherName = n.teacherName,
            text = n.text,
            content = n.content,
            date = n.date,
            time = n.time,
            createdAt = n.createdAt,
            updatedAt = if (n.updatedAt > 0L) n.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "institution_settings")
data class InstitutionSettingsEntity(
    @PrimaryKey val id: String = "general",
    val schoolName: String,
    val circleName: String,
    val academicYear: String,
    val teacherName: String,
    val phone: String,
    val email: String,
    val address: String,
    val logoUrl: String,
    val updatedAt: Long
) {
    fun toDomain(): InstitutionSettings = InstitutionSettings(
        id = id,
        schoolName = schoolName,
        circleName = circleName,
        academicYear = academicYear,
        teacherName = teacherName,
        phone = phone,
        email = email,
        address = address,
        logoUrl = logoUrl,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(s: InstitutionSettings): InstitutionSettingsEntity = InstitutionSettingsEntity(
            id = if (s.id.isNotBlank()) s.id else "general",
            schoolName = s.schoolName,
            circleName = s.circleName,
            academicYear = s.academicYear,
            teacherName = s.teacherName,
            phone = s.phone,
            email = s.email,
            address = s.address,
            logoUrl = s.logoUrl,
            updatedAt = if (s.updatedAt > 0L) s.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "app_users")
data class AppUserEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val name: String,
    val email: String,
    val phone: String,
    val avatarUrl: String,
    val role: String,
    val isActive: Boolean,
    val isTeacher: Boolean,
    val classId: String,
    val className: String,
    val studentNumber: String,
    val notes: String,
    val teacherId: String,
    val studentType: String = "school",
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): AppUser = AppUser(
        id = id,
        uid = uid,
        name = name,
        email = email,
        phone = phone,
        avatarUrl = avatarUrl,
        role = try { UserRole.valueOf(role) } catch (e: Exception) { UserRole.STUDENT },
        isActive = isActive,
        isTeacher = isTeacher,
        classId = classId,
        className = className,
        studentNumber = studentNumber,
        notes = notes,
        teacherId = teacherId,
        studentType = studentType,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(u: AppUser): AppUserEntity = AppUserEntity(
            id = u.id,
            uid = u.uid,
            name = u.name,
            email = u.email,
            phone = u.phone,
            avatarUrl = u.avatarUrl,
            role = u.role.name,
            isActive = u.isActive,
            isTeacher = u.isTeacher,
            classId = u.classId,
            className = u.className,
            studentNumber = u.studentNumber,
            notes = u.notes,
            teacherId = u.teacherId,
            studentType = u.studentType,
            createdAt = u.createdAt,
            updatedAt = if (u.updatedAt > 0L) u.updatedAt else System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String, // Unique operation ID (UUID)
    val entityType: String,     // "STUDENT", "CLASS", "ATTENDANCE_BATCH", "ASSIGNMENT", "SUBMISSION", "EXAM", "QUESTION", "QUESTION_BANK", "EXAM_SUBMISSION", "NOTIFICATION", "ANNOUNCEMENT", "QURAN_RECITATION", "QURAN_PLAN", "SAVED_REPORT", "SCHEDULE", "STUDENT_NOTE", "SETTINGS", "USER", "DIRECT_MESSAGE"
    val operation: String,      // "UPSERT", "DELETE", "SAVE_BATCH", "CUSTOM"
    val entityId: String,       // ID of the target record or composite ID
    val payloadJson: String,    // Serialized JSON of the object/list
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "PENDING", // PENDING, SYNCING, FAILED, SYNCED
    val retryCount: Int = 0,
    val lastError: String? = null,
    val description: String = "" // Human readable description e.g. "حضور: فصل أول أ (1447/08/29)"
)

@Entity(tableName = "direct_messages")
data class DirectMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val sectionId: String = "quran",
    val senderId: String,
    val senderName: String,
    val senderRole: String = "TEACHER",
    val recipientId: String,
    val recipientName: String,
    val recipientRole: String = "STUDENT",
    val studentId: String,
    val studentName: String,
    val title: String,
    val body: String,
    val category: String = "GENERAL",
    val priority: String = "NORMAL",
    val relatedType: String = "",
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
    fun toDomain(): com.example.domain.model.DirectMessage = com.example.domain.model.DirectMessage(
        id = id,
        conversationId = conversationId,
        sectionId = sectionId,
        senderId = senderId,
        senderName = senderName,
        senderRole = senderRole,
        recipientId = recipientId,
        recipientName = recipientName,
        recipientRole = recipientRole,
        studentId = studentId,
        studentName = studentName,
        title = title,
        body = body,
        category = com.example.domain.model.MessageCategory.fromString(category),
        priority = com.example.domain.model.MessagePriority.fromString(priority),
        relatedType = relatedType,
        relatedId = relatedId,
        relatedTitle = relatedTitle,
        isRead = isRead,
        readAt = readAt,
        isStarred = isStarred,
        isPinned = isPinned,
        isArchived = isArchived,
        date = date,
        time = time,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(m: com.example.domain.model.DirectMessage): DirectMessageEntity = DirectMessageEntity(
            id = m.id,
            conversationId = m.conversationId,
            sectionId = m.sectionId,
            senderId = m.senderId,
            senderName = m.senderName,
            senderRole = m.senderRole,
            recipientId = m.recipientId,
            recipientName = m.recipientName,
            recipientRole = m.recipientRole,
            studentId = m.studentId,
            studentName = m.studentName,
            title = m.title,
            body = m.body,
            category = m.category.name,
            priority = m.priority.name,
            relatedType = m.relatedType,
            relatedId = m.relatedId,
            relatedTitle = m.relatedTitle,
            isRead = m.isRead,
            readAt = m.readAt,
            isStarred = m.isStarred,
            isPinned = m.isPinned,
            isArchived = m.isArchived,
            date = m.date,
            time = m.time,
            createdAt = if (m.createdAt > 0L) m.createdAt else System.currentTimeMillis()
        )
    }
}

