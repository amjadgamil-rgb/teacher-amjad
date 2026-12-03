package com.example.data.source

import android.content.Context
import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.data.local.AmjadAppDatabase
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.ClassRoomEntity
import com.example.data.local.entity.QuranRecitationEntity
import com.example.data.local.entity.StudentEntity
import com.example.domain.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Seeder Engine dedicated exclusively to populating "حلقة ربيعة بن كعب الأسلمي"
 * with the 7 canonical students and their exact 7-day historical records (Sept 1 to 10, 2026)
 * across Attendance and Quran Recitation modules, strictly isolated from the School section.
 */
object RabiahCircleDataSeeder {
    private const val TAG = "RabiahCircleDataSeeder"
    const val CLASS_ID = "class_quran_rabiah"
    const val CLASS_NAME = "حلقة ربيعة بن كعب الأسلمي"
    const val GRADE_NAME = "حلقة القرآن الكريم"
    const val TEACHER_DEFAULT_NAME = "الأستاذ أمجد المحمدي"

    // The 7 Canonical Quran Students with deterministic Document IDs matching StudentDataManager & August2026DataManager
    val CANONICAL_STUDENTS = listOf(
        CanonicalStudent("student_quran_anas", "أنس حسين", "Q001"),
        CanonicalStudent("student_quran_amir", "أمير فؤاد", "Q002"),
        CanonicalStudent("student_quran_abdullah", "عبد الله رشاد", "Q003"),
        CanonicalStudent("student_quran_adham", "أدهم وليد", "Q004"),
        CanonicalStudent("student_quran_moataz", "معتز أكرم", "Q005"),
        CanonicalStudent("student_quran_moaz", "معاذ نعمان", "Q006"),
        CanonicalStudent("student_quran_mohammed", "محمد نعمان", "Q007")
    )

    data class CanonicalStudent(
        val id: String,
        val name: String,
        val studentNumber: String
    )

    private data class DailyAttendanceSpec(
        val studentId: String,
        val status: AttendanceStatus,
        val note: String = ""
    )

    private data class DailyRecitationSpec(
        val studentId: String,
        val surahName: String,
        val surahNumber: Int,
        val juz: Int,
        val fromAyah: Int,
        val toAyah: Int,
        val isRevision: Boolean,
        val score: Int,
        val notes: String = ""
    )

    // Exact Daily Specs for the 7 Historical Days (Sept 1 to Sept 10, 2026)
    private val DAY_1_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.EXCUSED, "بعذر مسبق"),
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.EXCUSED, "بعذر مسبق"),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.ABSENT, "غياب بدون عذر"),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.ABSENT, "غياب بدون عذر")
    )
    private val DAY_1_RECITATIONS = listOf(
        DailyRecitationSpec("student_quran_abdullah", "النحل", 16, 14, 1, 14, false, 95)
    )

    private val DAY_2_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.PRESENT)
    )
    private val DAY_2_RECITATIONS = listOf(
        DailyRecitationSpec("student_quran_mohammed", "الأنفال", 8, 9, 17, 25, false, 96),
        DailyRecitationSpec("student_quran_anas", "الزمر", 39, 24, 47, 56, false, 94),
        DailyRecitationSpec("student_quran_amir", "الزخرف", 43, 25, 1, 89, true, 98, "سرد سورة الزخرف"),
        DailyRecitationSpec("student_quran_abdullah", "النحل", 16, 14, 15, 26, false, 95),
        DailyRecitationSpec("student_quran_moataz", "النحل", 16, 14, 26, 34, false, 92),
        DailyRecitationSpec("student_quran_moaz", "الطلاق", 65, 28, 5, 9, false, 95),
        DailyRecitationSpec("student_quran_adham", "الطور", 52, 27, 32, 42, false, 94)
    )

    private val DAY_3_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.EXCUSED, "بعذر مسبق")
    )
    private val DAY_3_RECITATIONS = listOf(
        DailyRecitationSpec("student_quran_mohammed", "الأنفال", 8, 9, 26, 33, false, 97),
        DailyRecitationSpec("student_quran_anas", "الزمر", 39, 24, 56, 67, false, 93),
        DailyRecitationSpec("student_quran_amir", "الشورى", 42, 25, 1, 10, false, 96),
        DailyRecitationSpec("student_quran_abdullah", "النحل", 16, 14, 27, 42, false, 95),
        DailyRecitationSpec("student_quran_moataz", "النحل", 16, 14, 35, 42, false, 91)
    )

    private val DAY_4_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.ABSENT, "غياب بدون عذر")
    )
    private val DAY_4_RECITATIONS = listOf(
        DailyRecitationSpec("student_quran_mohammed", "الأنفال", 8, 9, 1, 33, true, 95, "مراجعة عامة"),
        DailyRecitationSpec("student_quran_anas", "الزمر", 39, 24, 67, 75, false, 96),
        DailyRecitationSpec("student_quran_amir", "الشورى", 42, 25, 11, 13, false, 94),
        DailyRecitationSpec("student_quran_abdullah", "النحل", 16, 14, 43, 54, false, 93),
        DailyRecitationSpec("student_quran_moaz", "التغابن", 64, 28, 10, 14, false, 95),
        DailyRecitationSpec("student_quran_moataz", "النحل", 16, 14, 43, 54, false, 90)
    )

    private val DAY_5_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.EXCUSED, "بعذر مسبق")
    )
    private val DAY_5_RECITATIONS = listOf(
        DailyRecitationSpec("student_quran_abdullah", "النحل", 16, 14, 50, 72, false, 95),
        DailyRecitationSpec("student_quran_amir", "الشورى", 42, 25, 13, 15, false, 97),
        DailyRecitationSpec("student_quran_mohammed", "الأنفال", 8, 9, 34, 40, false, 96),
        DailyRecitationSpec("student_quran_moaz", "التغابن", 64, 28, 13, 18, false, 94)
    )

    private val DAY_6_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.ABSENT, "غياب بدون عذر")
    )
    private val DAY_6_RECITATIONS = listOf(
        DailyRecitationSpec("student_quran_moaz", "المنافقون", 63, 28, 1, 11, false, 98),
        DailyRecitationSpec("student_quran_moataz", "النحل", 16, 14, 55, 64, false, 93),
        DailyRecitationSpec("student_quran_amir", "الشورى", 42, 25, 10, 18, false, 95),
        DailyRecitationSpec("student_quran_anas", "الزمر", 39, 24, 1, 75, true, 97, "سرد سورة الزمر"),
        DailyRecitationSpec("student_quran_abdullah", "النحل", 16, 14, 73, 87, false, 96),
        DailyRecitationSpec("student_quran_adham", "الطور", 52, 27, 43, 49, false, 95)
    )

    private val DAY_7_ATTENDANCE = listOf(
        DailyAttendanceSpec("student_quran_amir", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_anas", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_abdullah", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_adham", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_mohammed", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moaz", AttendanceStatus.PRESENT),
        DailyAttendanceSpec("student_quran_moataz", AttendanceStatus.ABSENT, "غياب بدون عذر")
    )
    private val DAY_7_RECITATIONS = emptyList<DailyRecitationSpec>()

    private val HISTORICAL_DAYS = listOf(
        "2026-09-01" to (DAY_1_ATTENDANCE to DAY_1_RECITATIONS),
        "2026-09-02" to (DAY_2_ATTENDANCE to DAY_2_RECITATIONS),
        "2026-09-06" to (DAY_3_ATTENDANCE to DAY_3_RECITATIONS),
        "2026-09-07" to (DAY_4_ATTENDANCE to DAY_4_RECITATIONS),
        "2026-09-08" to (DAY_5_ATTENDANCE to DAY_5_RECITATIONS),
        "2026-09-09" to (DAY_6_ATTENDANCE to DAY_6_RECITATIONS),
        "2026-09-10" to (DAY_7_ATTENDANCE to DAY_7_RECITATIONS)
    )

    /**
     * Purges all duplicate and obsolete Quran student records from Firestore and local Room cache,
     * ensuring only the 7 canonical students remain with deterministic IDs.
     */
    suspend fun purgeDuplicateStudents(
        context: Context? = null,
        teacherId: String? = null
    ): kotlin.Result<Unit> = withContext(Dispatchers.IO) {
        val firestore = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()
        
        // 1. Clear local Room database duplicates first (offline-safe, no auth needed)
        if (context != null) {
            try {
                val roomDb = AmjadAppDatabase.getDatabase(context)
                roomDb.studentDao().deleteStudentsByClass(CLASS_ID)
                CANONICAL_STUDENTS.forEach { cs ->
                    roomDb.studentDao().deleteQuranStudentByName(cs.name)
                }
                Log.d(TAG, "Local Room student duplicates cleared.")
            } catch (e: Exception) {
                Log.w(TAG, "Room DB cleanup notice: ${e.message}")
            }
        }

        // Check authentication: Firestore security rules require request.auth.uid == teacherId
        var currentUid = teacherId?.ifBlank { null } ?: auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            delay(500)
            currentUid = auth.currentUser?.uid
        }

        if (currentUid.isNullOrBlank()) {
            Log.d(TAG, "No authenticated user currently logged in; Firestore duplicate purge skipped.")
            return@withContext kotlin.Result.success(Unit)
        }

        val studentsRef = firestore.collection("students")

        try {
            Log.i(TAG, "Purging duplicate students in Firestore for teacher: $currentUid")

            val teacherStudentsSnapshot = try {
                studentsRef.whereEqualTo("teacherId", currentUid).get().await()
            } catch (e: Exception) {
                Log.w(TAG, "Firestore query for teacher students notice: ${e.message}")
                null
            }

            if (teacherStudentsSnapshot != null && !teacherStudentsSnapshot.isEmpty) {
                val canonicalIds = CANONICAL_STUDENTS.map { it.id }.toSet()
                val canonicalNames = CANONICAL_STUDENTS.map { it.name.trim() }.toSet()

                val docsToDelete = teacherStudentsSnapshot.documents.filter { doc ->
                    val docId = doc.id
                    if (canonicalIds.contains(docId)) {
                        false // Keep canonical IDs, will be updated/merged
                    } else {
                        val cId = doc.getString("classId") ?: ""
                        val cRoom = doc.getString("classRoom") ?: ""
                        val sType = doc.getString("studentType") ?: ""
                        val name = (doc.getString("name") ?: "").trim()

                        cId == CLASS_ID || cRoom.contains("ربيعة") || (sType == "quran" && canonicalNames.contains(name)) || canonicalNames.contains(name)
                    }
                }

                if (docsToDelete.isNotEmpty()) {
                    for (chunk in docsToDelete.chunked(450)) {
                        val deleteBatch = firestore.batch()
                        for (doc in chunk) {
                            deleteBatch.delete(doc.reference)
                        }
                        deleteBatch.commit().await()
                    }
                    Log.i(TAG, "Deleted ${docsToDelete.size} duplicate student documents from Firestore")
                }
            }

            // Also delete known legacy document IDs if they exist
            val legacyIds = listOf(
                "std_quran_abdullah_r",
                "std_quran_amir_f",
                "std_quran_adham_w",
                "std_quran_mohammed_n",
                "std_quran_muadh_n",
                "std_quran_anas_h",
                "std_quran_moataz_a",
                "std_quran_1_abdullah",
                "std_quran_2_amir",
                "std_quran_3_adham",
                "std_quran_4_mohammed",
                "std_quran_5_muadh",
                "std_quran_6_anas",
                "std_quran_7_moataz"
            )
            try {
                val legacyBatch = firestore.batch()
                for (legacyId in legacyIds) {
                    legacyBatch.delete(studentsRef.document(legacyId))
                }
                legacyBatch.commit().await()
            } catch (e: Exception) {
                Log.d(TAG, "Legacy document cleanup notice: ${e.message}")
            }

            // Insert / ensure exactly the 7 canonical students with fixed, deterministic Document IDs
            val baseTimestamp = try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2026-09-01")?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }

            val insertBatch = firestore.batch()
            val domainList = mutableListOf<Student>()
            CANONICAL_STUDENTS.forEachIndexed { index, cs ->
                val student = Student(
                    id = cs.id,
                    name = cs.name,
                    grade = GRADE_NAME,
                    classRoom = CLASS_NAME,
                    parentName = "ولي أمر ${cs.name}",
                    phone = "050000000${index + 1}",
                    email = "${cs.id}@amjad.edu",
                    notes = "طالب بحلقة ربيعة بن كعب الأسلمي",
                    averageScore = 95.0,
                    status = StudentStatus.ACTIVE,
                    studentNumber = cs.studentNumber,
                    classId = CLASS_ID,
                    teacherId = currentUid,
                    studentType = "quran",
                    createdAt = baseTimestamp
                )
                domainList.add(student)

                val sMap = hashMapOf<String, Any>(
                    "id" to cs.id,
                    "name" to cs.name,
                    "grade" to GRADE_NAME,
                    "classRoom" to CLASS_NAME,
                    "parentName" to "ولي أمر ${cs.name}",
                    "phone" to "050000000${index + 1}",
                    "email" to "${cs.id}@amjad.edu",
                    "notes" to "طالب بحلقة ربيعة بن كعب الأسلمي",
                    "averageScore" to 95.0,
                    "status" to "ACTIVE",
                    "studentNumber" to cs.studentNumber,
                    "classId" to CLASS_ID,
                    "teacherId" to currentUid,
                    "studentType" to "quran",
                    "isSchoolStudent" to false,
                    "createdAt" to baseTimestamp
                )
                insertBatch.set(studentsRef.document(cs.id), sMap, SetOptions.merge())
            }
            insertBatch.commit().await()

            if (context != null) {
                try {
                    val roomDb = AmjadAppDatabase.getDatabase(context)
                    roomDb.studentDao().insertStudents(domainList.map { StudentEntity.fromDomain(it) })
                } catch (e: Exception) {
                    Log.w(TAG, "Error inserting canonical students into Room: ${e.message}")
                }
            }

            Log.i(TAG, "Successfully purged duplicates and ensured 7 canonical students")
            kotlin.Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Notice during student purge: ${e.message}")
            kotlin.Result.success(Unit)
        }
    }

    /**
     * Seeds "حلقة ربيعة بن كعب الأسلمي" with the 7 canonical students, 49 attendance logs,
     * and historical recitations into Firebase Firestore and Room Local Cache.
     */
    suspend fun seedRabiahCircle(
        teacherId: String? = null,
        context: Context? = null
    ): kotlin.Result<Unit> = withContext(Dispatchers.IO) {
        val auth = FirebaseAuth.getInstance()
        val effectiveTeacherId = teacherId?.ifBlank { null }
            ?: auth.currentUser?.uid?.ifBlank { null }
            ?: "amjad_teacher_default"

        val firestore = FirebaseFirestore.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        try {
            Log.i(TAG, "Starting Rabiah Circle Seeding for teacherId: $effectiveTeacherId")

            // Purge any existing duplicates first to ensure a strictly clean state
            purgeDuplicateStudents(context, effectiveTeacherId)

            // 1. Build Class Object
            val baseTimestamp = try {
                sdf.parse("2026-09-01")?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }

            val classDomain = ClassRoom(
                id = CLASS_ID,
                name = CLASS_NAME,
                grade = GRADE_NAME,
                description = "حلقة تحفيظ وتجويد القرآن الكريم",
                studentCount = CANONICAL_STUDENTS.size,
                averageScore = 95.0,
                teacherId = effectiveTeacherId,
                teacherName = TEACHER_DEFAULT_NAME,
                academicYear = "1447/1448 هـ",
                status = ClassStatus.ACTIVE,
                createdAt = baseTimestamp
            )

            val classMap = hashMapOf<String, Any>(
                "id" to CLASS_ID,
                "name" to CLASS_NAME,
                "grade" to GRADE_NAME,
                "description" to "حلقة تحفيظ وتجويد القرآن الكريم",
                "studentCount" to CANONICAL_STUDENTS.size,
                "averageScore" to 95.0,
                "teacherId" to effectiveTeacherId,
                "teacherName" to TEACHER_DEFAULT_NAME,
                "academicYear" to "1447/1448 هـ",
                "status" to "ACTIVE",
                "category" to "quran",
                "isSchool" to false,
                "createdAt" to baseTimestamp
            )

            // 2. Build 7 Students Objects
            val studentDomainList = mutableListOf<Student>()
            val studentMapList = mutableListOf<Pair<String, Map<String, Any>>>()

            CANONICAL_STUDENTS.forEachIndexed { index, cs ->
                val student = Student(
                    id = cs.id,
                    name = cs.name,
                    grade = GRADE_NAME,
                    classRoom = CLASS_NAME,
                    parentName = "ولي أمر ${cs.name}",
                    phone = "050000000${index + 1}",
                    email = "${cs.id}@amjad.edu",
                    notes = "طالب بحلقة ربيعة بن كعب الأسلمي",
                    averageScore = 95.0,
                    status = StudentStatus.ACTIVE,
                    studentNumber = cs.studentNumber,
                    classId = CLASS_ID,
                    teacherId = effectiveTeacherId,
                    studentType = "quran",
                    createdAt = baseTimestamp
                )
                studentDomainList.add(student)

                val sMap = hashMapOf<String, Any>(
                    "id" to cs.id,
                    "name" to cs.name,
                    "grade" to GRADE_NAME,
                    "classRoom" to CLASS_NAME,
                    "parentName" to "ولي أمر ${cs.name}",
                    "phone" to "050000000${index + 1}",
                    "email" to "${cs.id}@amjad.edu",
                    "notes" to "طالب بحلقة ربيعة بن كعب الأسلمي",
                    "averageScore" to 95.0,
                    "status" to "ACTIVE",
                    "studentNumber" to cs.studentNumber,
                    "classId" to CLASS_ID,
                    "teacherId" to effectiveTeacherId,
                    "studentType" to "quran",
                    "isSchoolStudent" to false,
                    "createdAt" to baseTimestamp
                )
                studentMapList.add(cs.id to sMap)
            }

            // Student lookup
            val studentNameMap = CANONICAL_STUDENTS.associate { it.id to it.name }

            // 3. Build 49 Attendance Records
            val attendanceDomainList = mutableListOf<AttendanceRecord>()
            val attendanceMapList = mutableListOf<Pair<String, Map<String, Any>>>()

            // 4. Build Recitations
            val recitationDomainList = mutableListOf<QuranRecitationRecord>()
            val recitationMapList = mutableListOf<Pair<String, Map<String, Any>>>()

            HISTORICAL_DAYS.forEach { (dateStr, dayData) ->
                val (attList, recList) = dayData
                val dayTimestamp = try {
                    sdf.parse(dateStr)?.time ?: System.currentTimeMillis()
                } catch (e: Exception) {
                    System.currentTimeMillis()
                }

                // Attendance records for this date
                attList.forEach { attSpec ->
                    val docId = "${attSpec.studentId}_$dateStr"
                    val stdName = studentNameMap[attSpec.studentId] ?: ""
                    val attRecord = AttendanceRecord(
                        id = docId,
                        attendanceId = docId,
                        studentId = attSpec.studentId,
                        studentName = stdName,
                        classId = CLASS_ID,
                        classRoomId = CLASS_ID,
                        teacherId = effectiveTeacherId,
                        studentType = "quran",
                        date = dateStr,
                        status = attSpec.status,
                        note = attSpec.note,
                        notes = attSpec.note,
                        createdAt = dayTimestamp,
                        updatedAt = dayTimestamp
                    )
                    attendanceDomainList.add(attRecord)

                    val attMap = hashMapOf<String, Any>(
                        "id" to docId,
                        "attendanceId" to docId,
                        "studentId" to attSpec.studentId,
                        "studentName" to stdName,
                        "classId" to CLASS_ID,
                        "classRoomId" to CLASS_ID,
                        "teacherId" to effectiveTeacherId,
                        "studentType" to "quran",
                        "date" to dateStr,
                        "status" to attSpec.status.name,
                        "note" to attSpec.note,
                        "notes" to attSpec.note,
                        "createdAt" to dayTimestamp,
                        "updatedAt" to dayTimestamp
                    )
                    attendanceMapList.add(docId to attMap)
                }

                // Recitation records for this date
                recList.forEachIndexed { idx, recSpec ->
                    val docId = "rec_${recSpec.studentId}_${recSpec.surahNumber}_${recSpec.fromAyah}_$dateStr"
                    val stdName = studentNameMap[recSpec.studentId] ?: ""
                    val recType = if (recSpec.isRevision) RecitationType.REVISION else RecitationType.NEW_MEMORIZATION
                    val perfLevel = PerformanceLevel.fromScore(recSpec.score)

                    val recRecord = QuranRecitationRecord(
                        id = docId,
                        studentId = recSpec.studentId,
                        studentName = stdName,
                        classId = CLASS_ID,
                        teacherId = effectiveTeacherId,
                        juz = recSpec.juz,
                        surahNumber = recSpec.surahNumber,
                        surahName = recSpec.surahName,
                        surah = recSpec.surahName,
                        fromAyah = recSpec.fromAyah,
                        toAyah = recSpec.toAyah,
                        type = recType,
                        date = dateStr,
                        score = recSpec.score,
                        performanceLevel = perfLevel,
                        notes = recSpec.notes,
                        teacherNotes = recSpec.notes,
                        createdAt = dayTimestamp,
                        updatedAt = dayTimestamp
                    )
                    recitationDomainList.add(recRecord)

                    val recMap = hashMapOf<String, Any>(
                        "id" to docId,
                        "studentId" to recSpec.studentId,
                        "studentName" to stdName,
                        "classId" to CLASS_ID,
                        "teacherId" to effectiveTeacherId,
                        "juz" to recSpec.juz,
                        "surahNumber" to recSpec.surahNumber,
                        "surahName" to recSpec.surahName,
                        "surah" to recSpec.surahName,
                        "fromAyah" to recSpec.fromAyah,
                        "toAyah" to recSpec.toAyah,
                        "type" to recType.name,
                        "recitationType" to (if (recSpec.isRevision) "REVISION" else "MEMORIZATION"),
                        "date" to dateStr,
                        "score" to recSpec.score,
                        "performanceLevel" to perfLevel.name,
                        "notes" to recSpec.notes,
                        "teacherNotes" to recSpec.notes,
                        "createdAt" to dayTimestamp,
                        "updatedAt" to dayTimestamp
                    )
                    recitationMapList.add(docId to recMap)
                }
            }

            // 5. Atomic Batch Write to Firestore
            var batch = firestore.batch()
            var opCount = 0

            suspend fun checkCommit() {
                if (opCount >= 400) {
                    batch.commit().await()
                    batch = firestore.batch()
                    opCount = 0
                }
            }

            // Write class
            val classRef = firestore.collection("classes").document(CLASS_ID)
            batch.set(classRef, classMap, SetOptions.merge())
            opCount++

            // Write students
            for ((sId, sMap) in studentMapList) {
                checkCommit()
                val sRef = firestore.collection("students").document(sId)
                batch.set(sRef, sMap, SetOptions.merge())
                opCount++
            }

            // Write attendance
            for ((aId, aMap) in attendanceMapList) {
                checkCommit()
                val aRef = firestore.collection("attendance").document(aId)
                batch.set(aRef, aMap, SetOptions.merge())
                opCount++
            }

            // Write recitations
            for ((rId, rMap) in recitationMapList) {
                checkCommit()
                val rRef = firestore.collection("quran_recitations").document(rId)
                batch.set(rRef, rMap, SetOptions.merge())
                opCount++
            }

            if (opCount > 0) {
                batch.commit().await()
            }
            Log.i(TAG, "Successfully wrote Firestore documents for Rabiah Circle: 1 class, ${studentMapList.size} students, ${attendanceMapList.size} attendance, ${recitationMapList.size} recitations")

            // 6. Sync into Local Room Database for instant local responsiveness
            if (context != null) {
                try {
                    val roomDb = AmjadAppDatabase.getDatabase(context)
                    roomDb.classRoomDao().insertClassRoom(ClassRoomEntity.fromDomain(classDomain))
                    roomDb.studentDao().insertStudents(studentDomainList.map { StudentEntity.fromDomain(it) })
                    roomDb.attendanceDao().insertAttendanceRecords(attendanceDomainList.map { AttendanceEntity.fromDomain(it) })
                    roomDb.quranDao().insertRecitations(recitationDomainList.map { QuranRecitationEntity.fromDomain(it) })
                    Log.i(TAG, "Successfully synced Rabiah Circle to local Room database")
                } catch (e: Exception) {
                    Log.w(TAG, "Error syncing to Room database: ${e.message}")
                }
            }

            kotlin.Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error seeding Rabiah Circle", e)
            kotlin.Result.failure(e)
        }
    }
}
