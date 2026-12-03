package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreCertificateDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreCertDS"
    private val certificatesCollection by lazy { firestore.collection("student_certificates") }

    // In-memory fallback list with pre-seeded exemplary certificates
    private val memoryCertificates = mutableListOf<StudentCertificate>()

    init {
        seedInitialCertificatesIfEmpty()
    }

    private fun seedInitialCertificatesIfEmpty() {
        if (memoryCertificates.isNotEmpty()) return

        val initialList = listOf(
            StudentCertificate(
                id = "cert_quran_abdullah_1",
                studentId = "student_quran_abdullah",
                studentName = "عبد الله رشاد",
                studentNumber = "Q003",
                sectionName = "حلقة ربيعة بن كعب الأسلمي",
                certificateType = CertificateType.QURAN_EXCELLENCE,
                title = "شهادة تفوق وإتقان في حفظ القرآن الكريم",
                badgeTitle = "فارس الحفظ والتلاوة 🥇",
                appreciationText = "يسر حلقة ربيعة بن كعب الأسلمي لتحفيظ القرآن الكريم أن تمنح هذه الشهادة المباركة للطالب المتميز عبد الله رشاد تقديراً لعلو همته وتفوقه في إتقان حفظ ومراجعة القرآن الكريم بتقدير ممتاز (98%).",
                issueDate = "1447/1448 هـ - ربيع الأول",
                teacherName = "الأستاذ أمجد",
                teacherTitle = "معلم ومربي الحلقة",
                frameTheme = CertificateFrameTheme.ROYAL_GOLD,
                rankOrScoreNote = "المركز الأول بمعدل 98%"
            ),
            StudentCertificate(
                id = "cert_school_zamzam_1",
                studentId = "student_school_zamzam",
                studentName = "زمزم",
                studentNumber = "S006",
                sectionName = "المدرسة الحكومية",
                certificateType = CertificateType.ACADEMIC_EXCELLENCE,
                title = "شهادة تميز وتفوق دراسي عام",
                badgeTitle = "وسام التميز الأكاديمي 🥇",
                appreciationText = "تتقدم إدارة المدرسة والمعلم بخالص الشكر والتقدير للطالبة المتفوقة زمزم لنيلها المركز الأول على مستوى الصف وتفوقها الأكاديمي المستمر بتقدير ممتاز (97%).",
                issueDate = "1447/1448 هـ - الفصل الدراسي الأول",
                teacherName = "الأستاذ أمجد",
                teacherTitle = "معلم الصف والمشرف التربوي",
                frameTheme = CertificateFrameTheme.ROYAL_GOLD,
                rankOrScoreNote = "المركز الأول بمعدل 97%"
            ),
            StudentCertificate(
                id = "cert_quran_mohammed_1",
                studentId = "student_quran_mohammed",
                studentName = "محمد نعمان",
                studentNumber = "Q007",
                sectionName = "حلقة ربيعة بن كعب الأسلمي",
                certificateType = CertificateType.PERFECT_ATTENDANCE,
                title = "شهادة شكر وتقدير للمواظبة التامة",
                badgeTitle = "نجم الانضباط والمواظبة ⭐",
                appreciationText = "نظير التزامه النموذجي ومواظبته التامة وحضوره المستمر في حلقة تحفيظ القرآن الكريم دون أي غياب وبأعلى درجات الجدية والهمة.",
                issueDate = "1447/1448 هـ",
                teacherName = "الأستاذ أمجد",
                teacherTitle = "معلم ومربي الحلقة",
                frameTheme = CertificateFrameTheme.EMERALD_ISLAMIC,
                rankOrScoreNote = "حضور 100% ومعدل 97%"
            ),
            StudentCertificate(
                id = "cert_school_reem_1",
                studentId = "student_school_reem",
                studentName = "ريم",
                studentNumber = "S005",
                sectionName = "المدرسة الحكومية",
                certificateType = CertificateType.ACADEMIC_EXCELLENCE,
                title = "شهادة تفوق وتميز دراسي",
                badgeTitle = "وسام الإبداع الأكاديمي 🥈",
                appreciationText = "تقديراً لاجتهادها الدائم وحصولها على أعلى الدرجات في الاختبارات والواجبات المدرسية بمعدل 96% ومشاركتها الإيجابية المثمرة.",
                issueDate = "1447/1448 هـ",
                teacherName = "الأستاذ أمجد",
                teacherTitle = "معلم الصف والمشرف التربوي",
                frameTheme = CertificateFrameTheme.SAPPHIRE_BLUE,
                rankOrScoreNote = "المركز الثاني بمعدل 96%"
            )
        )
        memoryCertificates.addAll(initialList)
    }

    fun getAllCertificates(): Flow<List<StudentCertificate>> = callbackFlow {
        // Emit in-memory certificates first
        trySend(memoryCertificates.toList())

        val listener = try {
            certificatesCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore certificates listen error: ${error.message}")
                    trySend(memoryCertificates.toList())
                    return@addSnapshotListener
                }

                if (snapshot != null && !snapshot.isEmpty) {
                    val remoteList = snapshot.documents.mapNotNull { doc ->
                        docToCertificate(doc.id, doc.data)
                    }
                    // Merge with memory list (distinct by ID)
                    val combined = (remoteList + memoryCertificates).distinctBy { it.id }
                        .sortedByDescending { it.createdAt }
                    trySend(combined)
                } else {
                    trySend(memoryCertificates.toList())
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception listening to certificates: ${e.message}")
            trySend(memoryCertificates.toList())
            null
        }

        awaitClose { listener?.remove() }
    }

    fun getCertificatesForStudent(studentId: String): Flow<List<StudentCertificate>> = callbackFlow {
        val initialFiltered = memoryCertificates.filter { it.studentId == studentId }
        trySend(initialFiltered)

        val listener = try {
            certificatesCollection
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(memoryCertificates.filter { it.studentId == studentId })
                        return@addSnapshotListener
                    }

                    if (snapshot != null && !snapshot.isEmpty) {
                        val remoteList = snapshot.documents.mapNotNull { doc ->
                            docToCertificate(doc.id, doc.data)
                        }
                        val combined = (remoteList + memoryCertificates.filter { it.studentId == studentId })
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt }
                        trySend(combined)
                    } else {
                        trySend(memoryCertificates.filter { it.studentId == studentId })
                    }
                }
        } catch (e: Exception) {
            trySend(memoryCertificates.filter { it.studentId == studentId })
            null
        }

        awaitClose { listener?.remove() }
    }

    suspend fun saveCertificate(certificate: StudentCertificate): String {
        val id = if (certificate.id.isNotBlank()) certificate.id else "cert_${UUID.randomUUID()}"
        val toSave = certificate.copy(id = id)

        // Update in-memory
        synchronized(memoryCertificates) {
            memoryCertificates.removeAll { it.id == id }
            memoryCertificates.add(0, toSave)
        }

        try {
            val map = hashMapOf(
                "id" to toSave.id,
                "studentId" to toSave.studentId,
                "studentName" to toSave.studentName,
                "studentNumber" to toSave.studentNumber,
                "sectionName" to toSave.sectionName,
                "certificateType" to toSave.certificateType.name,
                "title" to toSave.title,
                "badgeTitle" to toSave.badgeTitle,
                "appreciationText" to toSave.appreciationText,
                "issueDate" to toSave.issueDate,
                "teacherName" to toSave.teacherName,
                "teacherTitle" to toSave.teacherTitle,
                "frameTheme" to toSave.frameTheme.name,
                "rankOrScoreNote" to toSave.rankOrScoreNote,
                "createdAt" to toSave.createdAt,
                "teacherId" to (auth.currentUser?.uid ?: "")
            )
            certificatesCollection.document(id).set(map, SetOptions.merge()).await()
            Log.d(tag, "Certificate saved successfully to Firestore: $id")
        } catch (e: Exception) {
            Log.w(tag, "Failed to save certificate to Firestore, saved locally: ${e.message}")
        }
        return id
    }

    suspend fun deleteCertificate(certificateId: String) {
        synchronized(memoryCertificates) {
            memoryCertificates.removeAll { it.id == certificateId }
        }
        try {
            certificatesCollection.document(certificateId).delete().await()
        } catch (e: Exception) {
            Log.w(tag, "Failed to delete certificate in Firestore: ${e.message}")
        }
    }

    private fun docToCertificate(id: String, data: Map<String, Any?>?): StudentCertificate? {
        if (data == null) return null
        return try {
            val typeStr = data["certificateType"] as? String ?: CertificateType.QURAN_EXCELLENCE.name
            val type = try { CertificateType.valueOf(typeStr) } catch (e: Exception) { CertificateType.QURAN_EXCELLENCE }

            val themeStr = data["frameTheme"] as? String ?: CertificateFrameTheme.ROYAL_GOLD.name
            val theme = try { CertificateFrameTheme.valueOf(themeStr) } catch (e: Exception) { CertificateFrameTheme.ROYAL_GOLD }

            StudentCertificate(
                id = id,
                studentId = data["studentId"] as? String ?: "",
                studentName = data["studentName"] as? String ?: "",
                studentNumber = data["studentNumber"] as? String ?: "",
                sectionName = data["sectionName"] as? String ?: "",
                certificateType = type,
                title = data["title"] as? String ?: "",
                badgeTitle = data["badgeTitle"] as? String ?: "",
                appreciationText = data["appreciationText"] as? String ?: "",
                issueDate = data["issueDate"] as? String ?: "",
                teacherName = data["teacherName"] as? String ?: "الأستاذ أمجد",
                teacherTitle = data["teacherTitle"] as? String ?: "المعلم والمشرف التربوي",
                frameTheme = theme,
                rankOrScoreNote = data["rankOrScoreNote"] as? String ?: "",
                createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(tag, "Error parsing certificate doc: ${e.message}")
            null
        }
    }
}
