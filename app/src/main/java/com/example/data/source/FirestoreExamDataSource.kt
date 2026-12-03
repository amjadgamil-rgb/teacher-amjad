package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.Question
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreExamDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreExamDS"
    private val examsCollection by lazy { firestore.collection("exams") }
    private val questionsCollection by lazy { firestore.collection("questions") }
    private val submissionsCollection by lazy { firestore.collection("quiz_attempts") }
    private val questionBankCollection by lazy { firestore.collection("question_bank") }

    // --- Exams ---
    fun getExams(): Flow<List<Exam>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            examsCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getExams note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val exams = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(Exam::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            Log.w(tag, "Skipping malformed Exam ${doc.id}: ${e.message}")
                            null
                        }
                    }
                    trySend(exams)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getExams listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getExamById(id: String): Flow<Exam?> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (id.isBlank() || currentUser == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            examsCollection.document(id).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getExamById note: ${error.message}")
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val exam = try {
                        snapshot.toObject(Exam::class.java)?.copy(id = snapshot.id)
                    } catch (e: Exception) {
                        null
                    }
                    trySend(exam)
                } else {
                    trySend(null)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getExamById listener: ${e.message}")
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addExam(exam: Exam) {
        try {
            val docRef = examsCollection.document()
            val examWithId = exam.copy(id = docRef.id, createdAt = System.currentTimeMillis())
            docRef.set(examWithId).await()
            
            // Notify students about the new exam
            try {
                val db = FirebaseInitializer.firestore
                val studentsSnapshot = db.collection("students")
                    .whereEqualTo("classRoomId", exam.classId)
                    .get().await()
                    
                val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
                val now = System.currentTimeMillis()
                val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val dateStr = dateFormat.format(java.util.Date(now))
                val timeStr = timeFormat.format(java.util.Date(now))
                
                val chunks = studentsSnapshot.documents.chunked(450)
                for (chunk in chunks) {
                    val batch = db.batch()
                    for (doc in chunk) {
                        val studentId = doc.id
                        val notifRef = db.collection("notifications").document()
                        val notification = com.example.domain.model.Notification(
                            id = notifRef.id,
                            notificationId = notifRef.id,
                            recipientId = studentId,
                            title = "تم نشر اختبار جديد",
                            content = "تم نشر اختبار جديد: ${exam.title} (${exam.subject})",
                            message = "تم نشر اختبار جديد: ${exam.title}",
                            body = "تم نشر اختبار جديد: ${exam.title} (${exam.subject})",
                            type = com.example.domain.model.NotificationType.NEW_EXAM,
                            date = dateStr,
                            time = timeStr,
                            sender = "المعلم",
                            senderId = teacherId,
                            teacherId = teacherId,
                            userId = studentId,
                            targetUserId = studentId,
                            targetId = exam.classId,
                            relatedId = examWithId.id,
                            relatedItemId = examWithId.id,
                            referenceId = examWithId.id,
                            relatedType = "exam",
                            isRead = false,
                            createdAt = now
                        )
                        batch.set(notifRef, notification)
                    }
                    batch.commit().await()
                }
            } catch (e: Exception) {
                Log.e(tag, "Error creating exam notifications", e)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error adding exam", e)
        }
    }

    suspend fun updateExam(exam: Exam) {
        try {
            val updateData = exam.copy(updatedAt = System.currentTimeMillis())
            examsCollection.document(exam.id).set(updateData).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating exam", e)
        }
    }

    suspend fun getExamByAccessCode(code: String): Exam? {
        val clean = code.trim()
        if (clean.isBlank()) return null
        return try {
            val snapshot = examsCollection
                .whereEqualTo("accessCode", clean)
                .limit(1)
                .get()
                .await()
            if (!snapshot.isEmpty) {
                val doc = snapshot.documents.first()
                try { doc.toObject(Exam::class.java)?.copy(id = doc.id) } catch (e: Exception) { null }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Error fetching exam by access code: $clean", e)
            null
        }
    }

    suspend fun isAccessCodeUnique(code: String, excludeExamId: String = ""): Boolean {
        val clean = code.trim()
        if (clean.isBlank()) return false
        return try {
            val snapshot = examsCollection
                .whereEqualTo("accessCode", clean)
                .get()
                .await()
            val matching = snapshot.documents.mapNotNull { doc ->
                try { doc.toObject(Exam::class.java)?.copy(id = doc.id) } catch (e: Exception) { null }
            }.filter { it.id != excludeExamId && it.status != com.example.domain.model.ExamStatus.CLOSED }
            matching.isEmpty()
        } catch (e: Exception) {
            true
        }
    }

    suspend fun deleteExam(id: String) {
        try {
            examsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting exam", e)
        }
    }

    // --- Questions ---
    fun getQuestionsForExam(examId: String): Flow<List<Question>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (examId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            questionsCollection.whereEqualTo("examId", examId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getQuestionsForExam note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val questions = snapshot.documents.mapNotNull { doc ->
                            try {
                                doc.toObject(Question::class.java)?.copy(id = doc.id)
                            } catch (e: Exception) {
                                null
                            }
                        }.sortedBy { it.order }
                        trySend(questions)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getQuestionsForExam listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addQuestion(question: Question) {
        try {
            val docRef = questionsCollection.document()
            val questionWithId = question.copy(id = docRef.id)
            docRef.set(questionWithId).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding question", e)
        }
    }

    suspend fun updateQuestion(question: Question) {
        try {
            questionsCollection.document(question.id).set(question).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating question", e)
        }
    }

    suspend fun updateQuestions(questions: List<Question>) {
        try {
            val batch = firestore.batch()
            for (q in questions) {
                val docRef = questionsCollection.document(q.id)
                batch.set(docRef, q)
            }
            batch.commit().await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating questions batch", e)
        }
    }

    suspend fun deleteQuestion(id: String) {
        try {
            questionsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting question", e)
        }
    }

    // --- Question Bank ---
    fun getQuestionBank(): Flow<List<com.example.domain.model.QuestionBankItem>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        if (teacherId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            val query = questionBankCollection.whereEqualTo("teacherId", teacherId)
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getQuestionBank note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(com.example.domain.model.QuestionBankItem::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(items)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getQuestionBank: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addQuestionBankItem(item: com.example.domain.model.QuestionBankItem) {
        try {
            val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            val docRef = if (item.id.isBlank()) questionBankCollection.document() else questionBankCollection.document(item.id)
            val itemToSave = item.copy(
                id = docRef.id,
                teacherId = if (item.teacherId.isBlank()) teacherId else item.teacherId,
                createdAt = if (item.createdAt == 0L) System.currentTimeMillis() else item.createdAt
            )
            docRef.set(itemToSave).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding question bank item", e)
        }
    }

    suspend fun updateQuestionBankItem(item: com.example.domain.model.QuestionBankItem) {
        try {
            questionBankCollection.document(item.id).set(item).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating question bank item", e)
        }
    }

    suspend fun deleteQuestionBankItem(id: String) {
        try {
            questionBankCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting question bank item", e)
        }
    }

    suspend fun addMultipleQuestionBankItems(items: List<com.example.domain.model.QuestionBankItem>) {
        try {
            val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            val now = System.currentTimeMillis()
            val batch = firestore.batch()
            for (item in items) {
                val docRef = if (item.id.isBlank()) questionBankCollection.document() else questionBankCollection.document(item.id)
                val itemToSave = item.copy(
                    id = docRef.id,
                    teacherId = if (item.teacherId.isBlank()) teacherId else item.teacherId,
                    createdAt = if (item.createdAt == 0L) now else item.createdAt
                )
                batch.set(docRef, itemToSave)
            }
            batch.commit().await()
        } catch (e: Exception) {
            Log.e(tag, "Error batch adding question bank items", e)
        }
    }

    // --- Submissions ---
    fun getExamSubmissions(examId: String): Flow<List<ExamSubmission>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (examId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.whereEqualTo("examId", examId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getExamSubmissions note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val submissions = snapshot.documents.mapNotNull { doc ->
                            try {
                                doc.toObject(ExamSubmission::class.java)?.copy(id = doc.id)
                            } catch (e: Exception) {
                                null
                            }
                        }
                        trySend(submissions)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getExamSubmissions listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getStudentExamSubmissions(studentId: String): Flow<List<ExamSubmission>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (studentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentExamSubmissions note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val submissions = snapshot.documents.mapNotNull { doc ->
                            try {
                                doc.toObject(ExamSubmission::class.java)?.copy(id = doc.id)
                            } catch (e: Exception) {
                                null
                            }
                        }
                        trySend(submissions)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getStudentExamSubmissions listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAllExamSubmissions(): Flow<List<ExamSubmission>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        if (teacherId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.whereEqualTo("teacherId", teacherId).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAllExamSubmissions note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val submissions = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(ExamSubmission::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(submissions)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getAllExamSubmissions listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun saveExamSubmission(submission: ExamSubmission) {
        try {
            val docRef = if (submission.id.isBlank()) {
                submissionsCollection.document()
            } else {
                submissionsCollection.document(submission.id)
            }
            val isNewSubmission = submission.id.isBlank()
            val isManualGrading = submission.needsGrading || submission.manualGradingRequired
            val notes = submission.effectiveTeacherNotes
            val subToSave = (if (submission.id.isBlank()) {
                submission.copy(id = docRef.id, submittedAt = System.currentTimeMillis())
            } else {
                submission
            }).copy(
                needsGrading = isManualGrading,
                manualGradingRequired = isManualGrading,
                teacherNotes = notes,
                teacherFeedback = notes
            )
            docRef.set(subToSave).await()
            
            try {
                val db = FirebaseInitializer.firestore
                val examDoc = examsCollection.document(submission.examId).get().await()
                val examTitle = examDoc.getString("title") ?: "الاختبار"
                val examTeacherId = examDoc.getString("teacherId") ?: ""
                val totalMarks = examDoc.getLong("totalMarks")?.toInt() ?: 100

                val now = System.currentTimeMillis()
                val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val dateStr = dateFormat.format(java.util.Date(now))
                val timeStr = timeFormat.format(java.util.Date(now))

                // 1. If it is a new submission by student, notify the teacher
                if (isNewSubmission && examTeacherId.isNotBlank()) {
                    val studentName = submission.studentName.ifBlank { "طالب" }
                    val teacherNotifRef = db.collection("notifications").document()
                    val teacherNotif = com.example.domain.model.Notification(
                        id = teacherNotifRef.id,
                        notificationId = teacherNotifRef.id,
                        recipientId = examTeacherId,
                        recipientRole = "teacher",
                        title = "تم إنهاء اختبار",
                        content = "قام الطالب \"$studentName\" بتسليم اختبار \"$examTitle\"",
                        message = "تم إنهاء اختبار: $examTitle",
                        body = "قام الطالب \"$studentName\" بتسليم اختبار \"$examTitle\"",
                        type = com.example.domain.model.NotificationType.SUBMISSION_RECEIVED,
                        date = dateStr,
                        time = timeStr,
                        sender = studentName,
                        senderId = submission.studentId,
                        teacherId = examTeacherId,
                        userId = examTeacherId,
                        targetUserId = examTeacherId,
                        relatedId = submission.examId,
                        relatedItemId = submission.examId,
                        referenceId = submission.examId,
                        relatedType = "exam",
                        isRead = false,
                        createdAt = now
                    )
                    teacherNotifRef.set(teacherNotif).await()
                }

                // 2. Notify student about exam result if scored
                if (submission.studentId.isNotBlank()) {
                    val studentNotifRef = db.collection("notifications").document()
                    val resultBody = "حصلت على: ${submission.score} / $totalMarks في اختبار \"$examTitle\""
                    val studentNotif = com.example.domain.model.Notification(
                        id = studentNotifRef.id,
                        notificationId = studentNotifRef.id,
                        recipientId = submission.studentId,
                        recipientRole = "student",
                        title = "ظهرت نتيجة الاختبار",
                        content = resultBody,
                        message = "ظهرت نتيجة الاختبار: $examTitle",
                        body = resultBody,
                        type = com.example.domain.model.NotificationType.EXAM_RESULT,
                        date = dateStr,
                        time = timeStr,
                        sender = "المعلم",
                        senderId = examTeacherId,
                        teacherId = examTeacherId,
                        userId = submission.studentId,
                        targetUserId = submission.studentId,
                        relatedId = submission.examId,
                        relatedItemId = submission.examId,
                        referenceId = submission.examId,
                        relatedType = "result",
                        isRead = false,
                        createdAt = now
                    )
                    studentNotifRef.set(studentNotif).await()
                }
            } catch (e: Exception) {
                Log.e(tag, "Error sending exam submission/result notification", e)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error saving exam submission", e)
        }
    }
}
