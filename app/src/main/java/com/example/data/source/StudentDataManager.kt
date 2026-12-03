package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.data.local.AmjadAppDatabase
import com.example.data.local.entity.ClassRoomEntity
import com.example.data.local.entity.StudentEntity
import com.example.domain.model.ClassRoom
import com.example.domain.model.ClassStatus
import com.example.domain.model.Student
import com.example.domain.model.StudentStatus
import kotlinx.coroutines.tasks.await

object StudentDataManager {
    private const val TAG = "StudentDataManager"

    // ══════════════════════════════════════════════════════════════
    // قسم حلقات تحفيظ القرآن الكريم - حلقة ربيعة بن كعب الأسلمي (7 طلاب)
    // ══════════════════════════════════════════════════════════════
    val quranStudents = listOf(
        Student(
            id = "student_quran_anas",
            name = "أنس حسين",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q001",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 95.0
        ),
        Student(
            id = "student_quran_amir",
            name = "أمير فؤاد",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q002",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 92.0
        ),
        Student(
            id = "student_quran_abdullah",
            name = "عبد الله رشاد",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q003",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 98.0
        ),
        Student(
            id = "student_quran_adham",
            name = "أدهم وليد",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q004",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 90.0
        ),
        Student(
            id = "student_quran_moataz",
            name = "معتز أكرم",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q005",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 94.0
        ),
        Student(
            id = "student_quran_moaz",
            name = "معاذ نعمان",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q006",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 96.0
        ),
        Student(
            id = "student_quran_mohammed",
            name = "محمد نعمان",
            grade = "حلقة تحفيظ",
            classRoom = "حلقة ربيعة بن كعب الأسلمي",
            classId = "class_quran_rabiah",
            studentNumber = "Q007",
            studentType = "quran",
            status = StudentStatus.ACTIVE,
            averageScore = 97.0
        )
    )

    // ══════════════════════════════════════════════════════════════
    // قسم المدرسة الحكومية (6 طلاب)
    // ══════════════════════════════════════════════════════════════
    val schoolStudents = listOf(
        Student(
            id = "student_school_hanan",
            name = "حنان عبد السلام",
            grade = "التعليم العام",
            classRoom = "المدرسة الحكومية",
            classId = "class_school_main",
            studentNumber = "S001",
            studentType = "school",
            status = StudentStatus.ACTIVE,
            averageScore = 94.0
        ),
        Student(
            id = "student_school_aseel",
            name = "أصيل",
            grade = "التعليم العام",
            classRoom = "المدرسة الحكومية",
            classId = "class_school_main",
            studentNumber = "S002",
            studentType = "school",
            status = StudentStatus.ACTIVE,
            averageScore = 91.0
        ),
        Student(
            id = "student_school_ghadeer",
            name = "غدير",
            grade = "التعليم العام",
            classRoom = "المدرسة الحكومية",
            classId = "class_school_main",
            studentNumber = "S003",
            studentType = "school",
            status = StudentStatus.ACTIVE,
            averageScore = 95.0
        ),
        Student(
            id = "student_school_raghad",
            name = "رغد",
            grade = "التعليم العام",
            classRoom = "المدرسة الحكومية",
            classId = "class_school_main",
            studentNumber = "S004",
            studentType = "school",
            status = StudentStatus.ACTIVE,
            averageScore = 93.0
        ),
        Student(
            id = "student_school_reem",
            name = "ريم",
            grade = "التعليم العام",
            classRoom = "المدرسة الحكومية",
            classId = "class_school_main",
            studentNumber = "S005",
            studentType = "school",
            status = StudentStatus.ACTIVE,
            averageScore = 96.0
        ),
        Student(
            id = "student_school_zamzam",
            name = "زمزم",
            grade = "التعليم العام",
            classRoom = "المدرسة الحكومية",
            classId = "class_school_main",
            studentNumber = "S006",
            studentType = "school",
            status = StudentStatus.ACTIVE,
            averageScore = 97.0
        )
    )

    // All canonical students (Total 13: 7 Quran, 6 School)
    val canonicalStudents = quranStudents + schoolStudents

    // Canonical Classes
    val canonicalClasses = listOf(
        ClassRoom(
            id = "class_quran_rabiah",
            name = "حلقة ربيعة بن كعب الأسلمي",
            grade = "حلقة تحفيظ",
            description = "حلقة تحفيظ القرآن الكريم والتجويد",
            studentCount = 7,
            status = ClassStatus.ACTIVE
        ),
        ClassRoom(
            id = "class_school_main",
            name = "المدرسة الحكومية",
            grade = "التعليم العام",
            description = "قسم المدرسة الحكومية للتعليم الأكاديمي",
            studentCount = 6,
            status = ClassStatus.ACTIVE
        )
    )

    @Volatile
    private var isCanonicalSyncedInSession = false

    suspend fun syncCanonicalData(database: AmjadAppDatabase) {
        if (isCanonicalSyncedInSession) return
        try {
            val validNames = canonicalStudents.map { it.name.trim() }.toSet()
            val validIds = canonicalStudents.map { it.id }.toSet()
            val teacherId = try { FirebaseInitializer.auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }

            // 1. Purge any old or duplicate-ID students from Room
            val existingLocal = database.studentDao().getAllStudentsDirect()
            var purgedAny = false
            for (oldStudent in existingLocal) {
                val trimmedName = oldStudent.name.trim()
                val isDuplicateCanonicalId = validNames.contains(trimmedName) && !validIds.contains(oldStudent.id)
                val isObsolete = !validNames.contains(trimmedName) || trimmedName.contains("توفيق") || trimmedName.contains("علي") || oldStudent.id.startsWith("std_quran_")
                if (isDuplicateCanonicalId || isObsolete) {
                    database.studentDao().deleteStudentById(oldStudent.id)
                    purgedAny = true
                    Log.d(TAG, "Purged non-canonical/duplicate local student: ${oldStudent.name} (${oldStudent.id})")
                }
            }

            val existingValidIds = existingLocal.map { it.id }.filter { validIds.contains(it) }.toSet()
            val needsLocalInsert = purgedAny || existingValidIds.size < canonicalStudents.size

            if (needsLocalInsert) {
                // 2. Insert/Update canonical classes in Room
                val classesToInsert = canonicalClasses.map {
                    it.copy(teacherId = if (teacherId.isNotBlank()) teacherId else it.teacherId)
                }
                database.classRoomDao().insertClassRooms(classesToInsert.map { ClassRoomEntity.fromDomain(it) })

                // 3. Insert/Update canonical students in Room
                val studentsToInsert = canonicalStudents.map {
                    it.copy(teacherId = if (teacherId.isNotBlank()) teacherId else it.teacherId)
                }
                database.studentDao().insertStudents(studentsToInsert.map { StudentEntity.fromDomain(it) })

                // 5. Remote Firestore sync using a single batch only when local canonical data needed insert
                if (teacherId.isNotBlank()) {
                    try {
                        val firestore = FirebaseInitializer.firestore
                        val batch = firestore.batch()
                        val studentsCol = firestore.collection("students")
                        val legacyIds = listOf(
                            "std_quran_1_abdullah",
                            "std_quran_2_amir",
                            "std_quran_3_adham",
                            "std_quran_4_mohammed",
                            "std_quran_5_muadh",
                            "std_quran_6_anas",
                            "std_quran_7_moataz"
                        )
                        for (legacyId in legacyIds) {
                            batch.delete(studentsCol.document(legacyId))
                        }
                        for (st in studentsToInsert) {
                            batch.set(studentsCol.document(st.id), st, com.google.firebase.firestore.SetOptions.merge())
                        }
                        val classesCol = firestore.collection("classes")
                        for (cl in classesToInsert) {
                            batch.set(classesCol.document(cl.id), cl, com.google.firebase.firestore.SetOptions.merge())
                        }
                        batch.commit()
                    } catch (e: Exception) {
                        Log.w(TAG, "Firestore sync canonical data note: ${e.message}")
                    }
                }
            }

            // 4. Ensure August 2026 data in Room cleanly
            August2026DataManager.syncAugust2026Data(database)
            isCanonicalSyncedInSession = true
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing canonical student data", e)
        }
    }
}
