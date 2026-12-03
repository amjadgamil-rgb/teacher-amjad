package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.data.local.AmjadAppDatabase
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.QuranRecitationEntity
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranData
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.RecitationType
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * August 2026 Memorization, Revision, and Attendance Records Manager
 * Dedicated to "حلقة ربيعة بن كعب الأسلمي" (7 students).
 */
data class AugustDailyEntry(
    val studentId: String,
    val studentName: String,
    val date: String, // "YYYY-MM-DD"
    val dayNameArabic: String, // e.g. "الأحد 2 أغسطس 2026"
    val attendanceStatus: AttendanceStatus, // PRESENT, ABSENT, EXCUSED
    val memorizationText: String, // e.g. "سورة الإسراء من الآية 76 إلى الآية 86" or "لا يوجد"
    val revisionText: String, // e.g. "سورة الحديد من الآية 1 إلى الآية 18" or "لا يوجد"
    val memorizationSurahName: String = "",
    val memorizationSurahNumber: Int = 0,
    val memorizationFromAyah: Int = 0,
    val memorizationToAyah: Int = 0,
    val revisionSurahName: String = "",
    val revisionSurahNumber: Int = 0,
    val revisionFromAyah: Int = 0,
    val revisionToAyah: Int = 0
) {
    val hasMemorization: Boolean
        get() = memorizationText.isNotBlank() && memorizationText != "لا يوجد"

    val hasRevision: Boolean
        get() = revisionText.isNotBlank() && revisionText != "لا يوجد"
}

data class AugustStudentSummary(
    val studentId: String,
    val studentName: String,
    val totalDaysPresent: Int,
    val totalDaysAbsent: Int,
    val totalDaysExcused: Int,
    val totalDays: Int,
    val attendanceRate: Double,
    val presentDates: List<String>,
    val absentDates: List<String>,
    val excusedDates: List<String>,
    val allMemorizations: List<Pair<String, String>>, // Date/Day to Memorization text
    val allRevisions: List<Pair<String, String>>, // Date/Day to Revision text
    val dailyRecords: List<AugustDailyEntry>
)

object August2026DataManager {
    private const val TAG = "August2026DataManager"
    const val CLASS_ID = "class_quran_rabiah"
    const val CLASS_NAME = "حلقة ربيعة بن كعب الأسلمي"

    // Canonical IDs for the 7 Quran Circle Students
    const val ID_ANAS = "student_quran_anas" // أنس حسين
    const val ID_AMIR = "student_quran_amir" // أمير فؤاد
    const val ID_ABDULLAH = "student_quran_abdullah" // عبد الله رشاد
    const val ID_ADHAM = "student_quran_adham" // أدهم وليد
    const val ID_MOATAZ = "student_quran_moataz" // معتز أكرم
    const val ID_MOAZ = "student_quran_moaz" // معاذ نعمان
    const val ID_MOHAMMED = "student_quran_mohammed" // محمد نعمان

    val quranStudentsList = listOf(
        Pair(ID_ANAS, "أنس حسين"),
        Pair(ID_AMIR, "أمير فؤاد"),
        Pair(ID_ABDULLAH, "عبد الله رشاد"),
        Pair(ID_ADHAM, "أدهم وليد"),
        Pair(ID_MOATAZ, "معتز أكرم"),
        Pair(ID_MOAZ, "معاذ نعمان"),
        Pair(ID_MOHAMMED, "محمد نعمان")
    )

    // Complete, accurate August 2026 dataset (18 days, 112 records)
    val augustEntries: List<AugustDailyEntry> = listOf(
        // === الأحد 2 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-02",
            dayNameArabic = "الأحد 2 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-02",
            dayNameArabic = "الأحد 2 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-02",
            dayNameArabic = "الأحد 2 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-02",
            dayNameArabic = "الأحد 2 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-02",
            dayNameArabic = "الأحد 2 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الإثنين 3 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-03",
            dayNameArabic = "الإثنين 3 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 76 إلى الآية 86",
            revisionText = "سورة الحديد من الآية 1 إلى الآية 18",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 76,
            memorizationToAyah = 86,
            revisionSurahName = "الحديد",
            revisionSurahNumber = 57,
            revisionFromAyah = 1,
            revisionToAyah = 18
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-03",
            dayNameArabic = "الإثنين 3 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة غافر من الآية 56 إلى الآية 62",
            revisionText = "سورة الحديد من الآية 1 إلى الآية 18",
            memorizationSurahName = "غافر",
            memorizationSurahNumber = 40,
            memorizationFromAyah = 56,
            memorizationToAyah = 62,
            revisionSurahName = "الحديد",
            revisionSurahNumber = 57,
            revisionFromAyah = 1,
            revisionToAyah = 18
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-03",
            dayNameArabic = "الإثنين 3 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الدخان من الآية 36 إلى الآية 39",
            revisionText = "لا يوجد",
            memorizationSurahName = "الدخان",
            memorizationSurahNumber = 44,
            memorizationFromAyah = 36,
            memorizationToAyah = 39
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-03",
            dayNameArabic = "الإثنين 3 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الملك من الآية 1 إلى الآية 6",
            revisionText = "جزء عم",
            memorizationSurahName = "الملك",
            memorizationSurahNumber = 67,
            memorizationFromAyah = 1,
            memorizationToAyah = 6,
            revisionSurahName = "النبأ",
            revisionSurahNumber = 78,
            revisionFromAyah = 1,
            revisionToAyah = 40
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-03",
            dayNameArabic = "الإثنين 3 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-03",
            dayNameArabic = "الإثنين 3 أغسطس 2026",
            attendanceStatus = AttendanceStatus.ABSENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الثلاثاء 4 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-04",
            dayNameArabic = "الثلاثاء 4 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 87 إلى الآية 96",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 87,
            memorizationToAyah = 96
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-04",
            dayNameArabic = "الثلاثاء 4 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الدخان من الآية 40 إلى الآية 48",
            revisionText = "لا يوجد",
            memorizationSurahName = "الدخان",
            memorizationSurahNumber = 44,
            memorizationFromAyah = 40,
            memorizationToAyah = 48
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-04",
            dayNameArabic = "الثلاثاء 4 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الملك من الآية 7 إلى الآية 17",
            revisionText = "لا يوجد",
            memorizationSurahName = "الملك",
            memorizationSurahNumber = 67,
            memorizationFromAyah = 7,
            memorizationToAyah = 17
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-04",
            dayNameArabic = "الثلاثاء 4 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 50 إلى الآية 59",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 50,
            memorizationToAyah = 59
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-04",
            dayNameArabic = "الثلاثاء 4 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-04",
            dayNameArabic = "الثلاثاء 4 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الخميس 6 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-06",
            dayNameArabic = "الخميس 6 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 96 إلى الآية 104",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 96,
            memorizationToAyah = 104
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-06",
            dayNameArabic = "الخميس 6 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الدخان من الآية 48 إلى الآية 53",
            revisionText = "لا يوجد",
            memorizationSurahName = "الدخان",
            memorizationSurahNumber = 44,
            memorizationFromAyah = 48,
            memorizationToAyah = 53
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-06",
            dayNameArabic = "الخميس 6 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة غافر من الآية 63 إلى الآية 66",
            revisionText = "لا يوجد",
            memorizationSurahName = "غافر",
            memorizationSurahNumber = 40,
            memorizationFromAyah = 63,
            memorizationToAyah = 66
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-06",
            dayNameArabic = "الخميس 6 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الملك من الآية 17 إلى الآية 26",
            revisionText = "لا يوجد",
            memorizationSurahName = "الملك",
            memorizationSurahNumber = 67,
            memorizationFromAyah = 17,
            memorizationToAyah = 26
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-06",
            dayNameArabic = "الخميس 6 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 59 إلى الآية 66",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 59,
            memorizationToAyah = 66
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-06",
            dayNameArabic = "الخميس 6 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأحد 9 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-09",
            dayNameArabic = "الأحد 9 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 105 إلى نهاية السورة",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 105,
            memorizationToAyah = 111
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-09",
            dayNameArabic = "الأحد 9 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الملك من الآية 27 إلى الآية 30",
            revisionText = "لا يوجد",
            memorizationSurahName = "الملك",
            memorizationSurahNumber = 67,
            memorizationFromAyah = 27,
            memorizationToAyah = 30
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-09",
            dayNameArabic = "الأحد 9 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة غافر من الآية 66 إلى الآية 71",
            revisionText = "سورة الدخان من الآية 50 إلى الآية 96",
            memorizationSurahName = "غافر",
            memorizationSurahNumber = 40,
            memorizationFromAyah = 66,
            memorizationToAyah = 71,
            revisionSurahName = "الدخان",
            revisionSurahNumber = 44,
            revisionFromAyah = 50,
            revisionToAyah = 59
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-09",
            dayNameArabic = "الأحد 9 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 66 إلى الآية 75",
            revisionText = "الصفحة الأخيرة من سورة الحديد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 66,
            memorizationToAyah = 75,
            revisionSurahName = "الحديد",
            revisionSurahNumber = 57,
            revisionFromAyah = 25,
            revisionToAyah = 29
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-09",
            dayNameArabic = "الأحد 9 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-09",
            dayNameArabic = "الأحد 9 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الإثنين 10 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-10",
            dayNameArabic = "الإثنين 10 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة غافر من الآية 71 إلى الآية 77",
            revisionText = "سورة الواقعة من الآية 50 إلى الآية 95",
            memorizationSurahName = "غافر",
            memorizationSurahNumber = 40,
            memorizationFromAyah = 71,
            memorizationToAyah = 77,
            revisionSurahName = "الواقعة",
            revisionSurahNumber = 56,
            revisionFromAyah = 50,
            revisionToAyah = 95
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-10",
            dayNameArabic = "الإثنين 10 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزخرف من الآية 1 إلى الآية 10",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزخرف",
            memorizationSurahNumber = 43,
            memorizationFromAyah = 1,
            memorizationToAyah = 10
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-10",
            dayNameArabic = "الإثنين 10 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "سرد النصف الأول من سورة الإسراء",
            revisionSurahName = "الإسراء",
            revisionSurahNumber = 17,
            revisionFromAyah = 1,
            revisionToAyah = 55
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-10",
            dayNameArabic = "الإثنين 10 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الملك من الآية 26 إلى الآية 30",
            revisionText = "لا يوجد",
            memorizationSurahName = "الملك",
            memorizationSurahNumber = 67,
            memorizationFromAyah = 26,
            memorizationToAyah = 30
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-10",
            dayNameArabic = "الإثنين 10 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 87 إلى الآية 96",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 87,
            memorizationToAyah = 96
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-10",
            dayNameArabic = "الإثنين 10 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الثلاثاء 11 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-11",
            dayNameArabic = "الثلاثاء 11 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة غافر من الآية 78 إلى الآية 81",
            revisionText = "سورة الرحمن من الآية 41 إلى الآية 78",
            memorizationSurahName = "غافر",
            memorizationSurahNumber = 40,
            memorizationFromAyah = 78,
            memorizationToAyah = 81,
            revisionSurahName = "الرحمن",
            revisionSurahNumber = 55,
            revisionFromAyah = 41,
            revisionToAyah = 78
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-11",
            dayNameArabic = "الثلاثاء 11 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزخرف من الآية 11 إلى الآية 22",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزخرف",
            memorizationSurahNumber = 43,
            memorizationFromAyah = 11,
            memorizationToAyah = 22
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-11",
            dayNameArabic = "الثلاثاء 11 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "سرد النصف الآخر من سورة الإسراء",
            revisionSurahName = "الإسراء",
            revisionSurahNumber = 17,
            revisionFromAyah = 56,
            revisionToAyah = 111
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-11",
            dayNameArabic = "الثلاثاء 11 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة التحريم - المقطع الأول",
            revisionText = "سورة الملك",
            memorizationSurahName = "التحريم",
            memorizationSurahNumber = 66,
            memorizationFromAyah = 1,
            memorizationToAyah = 5,
            revisionSurahName = "الملك",
            revisionSurahNumber = 67,
            revisionFromAyah = 1,
            revisionToAyah = 30
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-11",
            dayNameArabic = "الثلاثاء 11 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-11",
            dayNameArabic = "الثلاثاء 11 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأربعاء 12 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-12",
            dayNameArabic = "الأربعاء 12 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة غافر من الآية 81 إلى الآية 85",
            revisionText = "لا يوجد",
            memorizationSurahName = "غافر",
            memorizationSurahNumber = 40,
            memorizationFromAyah = 81,
            memorizationToAyah = 85
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-12",
            dayNameArabic = "الأربعاء 12 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-12",
            dayNameArabic = "الأربعاء 12 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-12",
            dayNameArabic = "الأربعاء 12 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-12",
            dayNameArabic = "الأربعاء 12 أغسطس 2026",
            attendanceStatus = AttendanceStatus.ABSENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-12",
            dayNameArabic = "الأربعاء 12 أغسطس 2026",
            attendanceStatus = AttendanceStatus.ABSENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأحد 16 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-16",
            dayNameArabic = "الأحد 16 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة النحل من الآية 1 إلى الآية 6",
            revisionText = "لا يوجد",
            memorizationSurahName = "النحل",
            memorizationSurahNumber = 16,
            memorizationFromAyah = 1,
            memorizationToAyah = 6
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-16",
            dayNameArabic = "الأحد 16 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 97 إلى الآية 99",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 97,
            memorizationToAyah = 99
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-16",
            dayNameArabic = "الأحد 16 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة التحريم من الآية 8 إلى الآية 9",
            revisionText = "لا يوجد",
            memorizationSurahName = "التحريم",
            memorizationSurahNumber = 66,
            memorizationFromAyah = 8,
            memorizationToAyah = 9
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-16",
            dayNameArabic = "الأحد 16 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "سرد سورة غافر من الآية 1 إلى الآية 45",
            revisionSurahName = "غافر",
            revisionSurahNumber = 40,
            revisionFromAyah = 1,
            revisionToAyah = 45
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-16",
            dayNameArabic = "الأحد 16 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزخرف من الآية 23 إلى الآية 33",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزخرف",
            memorizationSurahNumber = 43,
            memorizationFromAyah = 23,
            memorizationToAyah = 33
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-16",
            dayNameArabic = "الأحد 16 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الإثنين 17 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-17",
            dayNameArabic = "الإثنين 17 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-17",
            dayNameArabic = "الإثنين 17 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-17",
            dayNameArabic = "الإثنين 17 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-17",
            dayNameArabic = "الإثنين 17 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-17",
            dayNameArabic = "الإثنين 17 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-17",
            dayNameArabic = "الإثنين 17 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الثلاثاء 18 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-18",
            dayNameArabic = "الثلاثاء 18 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-18",
            dayNameArabic = "الثلاثاء 18 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-18",
            dayNameArabic = "الثلاثاء 18 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-18",
            dayNameArabic = "الثلاثاء 18 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-18",
            dayNameArabic = "الثلاثاء 18 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-18",
            dayNameArabic = "الثلاثاء 18 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأربعاء 19 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-19",
            dayNameArabic = "الأربعاء 19 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-19",
            dayNameArabic = "الأربعاء 19 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-19",
            dayNameArabic = "الأربعاء 19 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-19",
            dayNameArabic = "الأربعاء 19 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-19",
            dayNameArabic = "الأربعاء 19 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-19",
            dayNameArabic = "الأربعاء 19 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأحد 23 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزمر من الآية 1 إلى الآية 5",
            revisionText = "سورة النجم من الآية 1 إلى الآية 26",
            memorizationSurahName = "الزمر",
            memorizationSurahNumber = 39,
            memorizationFromAyah = 1,
            memorizationToAyah = 5,
            revisionSurahName = "النجم",
            revisionSurahNumber = 53,
            revisionFromAyah = 1,
            revisionToAyah = 26
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة النحل من الآية 1 إلى الآية 5",
            revisionText = "لا يوجد",
            memorizationSurahName = "النحل",
            memorizationSurahNumber = 16,
            memorizationFromAyah = 1,
            memorizationToAyah = 5
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الإسراء من الآية 99 إلى الآية 111",
            revisionText = "لا يوجد",
            memorizationSurahName = "الإسراء",
            memorizationSurahNumber = 17,
            memorizationFromAyah = 99,
            memorizationToAyah = 111
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطلاق من الآية 1 إلى الآية 2",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطلاق",
            memorizationSurahNumber = 65,
            memorizationFromAyah = 1,
            memorizationToAyah = 2
        ),
        AugustDailyEntry(
            studentId = ID_ADHAM,
            studentName = "أدهم وليد",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطور من الآية 1 إلى الآية 14",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطور",
            memorizationSurahNumber = 52,
            memorizationFromAyah = 1,
            memorizationToAyah = 14
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-23",
            dayNameArabic = "الأحد 23 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الإثنين 24 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزمر من الآية 6 إلى الآية 20",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزمر",
            memorizationSurahNumber = 39,
            memorizationFromAyah = 6,
            memorizationToAyah = 20
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة النحل من الآية 6 إلى الآية 11",
            revisionText = "لا يوجد",
            memorizationSurahName = "النحل",
            memorizationSurahNumber = 16,
            memorizationFromAyah = 6,
            memorizationToAyah = 11
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزخرف من الآية 34 إلى الآية 47",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزخرف",
            memorizationSurahNumber = 43,
            memorizationFromAyah = 34,
            memorizationToAyah = 47
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطلاق من الآية 3 إلى الآية 5",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطلاق",
            memorizationSurahNumber = 65,
            memorizationFromAyah = 3,
            memorizationToAyah = 5
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ADHAM,
            studentName = "أدهم وليد",
            date = "2026-08-24",
            dayNameArabic = "الإثنين 24 أغسطس 2026",
            attendanceStatus = AttendanceStatus.ABSENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الثلاثاء 25 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزمر من الآية 11 إلى الآية 21",
            revisionText = "نصف سورة الطور",
            memorizationSurahName = "الزمر",
            memorizationSurahNumber = 39,
            memorizationFromAyah = 11,
            memorizationToAyah = 21,
            revisionSurahName = "الطور",
            revisionSurahNumber = 52,
            revisionFromAyah = 1,
            revisionToAyah = 24
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة النحل من الآية 11 إلى الآية 14",
            revisionText = "نصف سورة الرحمن",
            memorizationSurahName = "النحل",
            memorizationSurahNumber = 16,
            memorizationFromAyah = 11,
            memorizationToAyah = 14,
            revisionSurahName = "الرحمن",
            revisionSurahNumber = 55,
            revisionFromAyah = 1,
            revisionToAyah = 40
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزخرف من الآية 48 إلى الآية 60",
            revisionText = "نصف سورة الطور",
            memorizationSurahName = "الزخرف",
            memorizationSurahNumber = 43,
            memorizationFromAyah = 48,
            memorizationToAyah = 60,
            revisionSurahName = "الطور",
            revisionSurahNumber = 52,
            revisionFromAyah = 1,
            revisionToAyah = 24
        ),
        AugustDailyEntry(
            studentId = ID_ADHAM,
            studentName = "أدهم وليد",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطور من الآية 15 إلى الآية 22",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطور",
            memorizationSurahNumber = 52,
            memorizationFromAyah = 15,
            memorizationToAyah = 22
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "سرد نصف سورة الإسراء",
            revisionSurahName = "الإسراء",
            revisionSurahNumber = 17,
            revisionFromAyah = 1,
            revisionToAyah = 55
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطلاق من الآية 6 إلى الآية 9",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطلاق",
            memorizationSurahNumber = 65,
            memorizationFromAyah = 6,
            memorizationToAyah = 9
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-25",
            dayNameArabic = "الثلاثاء 25 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأربعاء 26 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-26",
            dayNameArabic = "الأربعاء 26 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزمر من الآية 21 إلى الآية 31",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزمر",
            memorizationSurahNumber = 39,
            memorizationFromAyah = 21,
            memorizationToAyah = 31
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-26",
            dayNameArabic = "الأربعاء 26 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزخرف من الآية 61 إلى الآية 73",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزخرف",
            memorizationSurahNumber = 43,
            memorizationFromAyah = 61,
            memorizationToAyah = 73
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-26",
            dayNameArabic = "الأربعاء 26 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة النحل من الآية 14 إلى الآية 26",
            revisionText = "لا يوجد",
            memorizationSurahName = "النحل",
            memorizationSurahNumber = 16,
            memorizationFromAyah = 14,
            memorizationToAyah = 26
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-26",
            dayNameArabic = "الأربعاء 26 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-26",
            dayNameArabic = "الأربعاء 26 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-26",
            dayNameArabic = "الأربعاء 26 أغسطس 2026",
            attendanceStatus = AttendanceStatus.EXCUSED,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الأحد 30 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزمر من الآية 31 إلى الآية 40",
            revisionText = "سورة الذاريات من الآية 1 إلى الآية 30",
            memorizationSurahName = "الزمر",
            memorizationSurahNumber = 39,
            memorizationFromAyah = 31,
            memorizationToAyah = 40,
            revisionSurahName = "الذاريات",
            revisionSurahNumber = 51,
            revisionFromAyah = 1,
            revisionToAyah = 30
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الأنفال من الآية 1 إلى الآية 8",
            revisionText = "لا يوجد",
            memorizationSurahName = "الأنفال",
            memorizationSurahNumber = 8,
            memorizationFromAyah = 1,
            memorizationToAyah = 8
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطلاق من الآية 10 إلى الآية 12",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطلاق",
            memorizationSurahNumber = 65,
            memorizationFromAyah = 10,
            memorizationToAyah = 12
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ADHAM,
            studentName = "أدهم وليد",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-30",
            dayNameArabic = "الأحد 30 أغسطس 2026",
            attendanceStatus = AttendanceStatus.ABSENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),

        // === الإثنين 31 أغسطس 2026 ===
        AugustDailyEntry(
            studentId = ID_ANAS,
            studentName = "أنس حسين",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الزمر من الآية 41 إلى الآية 47",
            revisionText = "لا يوجد",
            memorizationSurahName = "الزمر",
            memorizationSurahNumber = 39,
            memorizationFromAyah = 41,
            memorizationToAyah = 47
        ),
        AugustDailyEntry(
            studentId = ID_MOATAZ,
            studentName = "معتز أكرم",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة النحل من الآية 24 إلى الآية 37",
            revisionText = "لا يوجد",
            memorizationSurahName = "النحل",
            memorizationSurahNumber = 16,
            memorizationFromAyah = 24,
            memorizationToAyah = 37
        ),
        AugustDailyEntry(
            studentId = ID_MOAZ,
            studentName = "معاذ نعمان",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة التغابن من الآية 1 إلى الآية 5",
            revisionText = "لا يوجد",
            memorizationSurahName = "التغابن",
            memorizationSurahNumber = 64,
            memorizationFromAyah = 1,
            memorizationToAyah = 5
        ),
        AugustDailyEntry(
            studentId = ID_ADHAM,
            studentName = "أدهم وليد",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "سورة الطور من الآية 22 إلى الآية 31",
            revisionText = "لا يوجد",
            memorizationSurahName = "الطور",
            memorizationSurahNumber = 52,
            memorizationFromAyah = 22,
            memorizationToAyah = 31
        ),
        AugustDailyEntry(
            studentId = ID_ABDULLAH,
            studentName = "عبد الله رشاد",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "سرد سورة الإسراء",
            revisionSurahName = "الإسراء",
            revisionSurahNumber = 17,
            revisionFromAyah = 1,
            revisionToAyah = 111
        ),
        AugustDailyEntry(
            studentId = ID_MOHAMMED,
            studentName = "محمد نعمان",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        ),
        AugustDailyEntry(
            studentId = ID_AMIR,
            studentName = "أمير فؤاد",
            date = "2026-08-31",
            dayNameArabic = "الإثنين 31 أغسطس 2026",
            attendanceStatus = AttendanceStatus.PRESENT,
            memorizationText = "لا يوجد",
            revisionText = "لا يوجد"
        )
    )

    @Volatile
    private var isSyncedInSession = false

    private val studentSummariesCache: Map<String, AugustStudentSummary> by lazy {
        quranStudentsList.associate { (id, _) -> id to computeStudentSummaryInternal(id) }
    }

    /**
     * Compute full statistics and lists for a specific student for August 2026
     */
    fun getStudentSummary(studentId: String): AugustStudentSummary {
        return studentSummariesCache[studentId] ?: computeStudentSummaryInternal(studentId)
    }

    private fun computeStudentSummaryInternal(studentId: String): AugustStudentSummary {
        val studentRecords = augustEntries.filter { it.studentId == studentId }
        val studentName = studentRecords.firstOrNull()?.studentName
            ?: quranStudentsList.find { it.first == studentId }?.second
            ?: "طالب الحلقة"

        val presentRecords = studentRecords.filter { it.attendanceStatus == AttendanceStatus.PRESENT }
        val absentRecords = studentRecords.filter { it.attendanceStatus == AttendanceStatus.ABSENT }
        val excusedRecords = studentRecords.filter { it.attendanceStatus == AttendanceStatus.EXCUSED }

        val totalDays = studentRecords.size
        val attendanceRate = if (totalDays > 0) {
            (presentRecords.size.toDouble() / totalDays.toDouble()) * 100.0
        } else 0.0

        val presentDates = presentRecords.map { "${it.dayNameArabic} (${it.date})" }
        val absentDates = absentRecords.map { "${it.dayNameArabic} (${it.date})" }
        val excusedDates = excusedRecords.map { "${it.dayNameArabic} (${it.date})" }

        val allMemorizations = studentRecords
            .filter { it.hasMemorization }
            .map { Pair(it.dayNameArabic, it.memorizationText) }

        val allRevisions = studentRecords
            .filter { it.hasRevision }
            .map { Pair(it.dayNameArabic, it.revisionText) }

        return AugustStudentSummary(
            studentId = studentId,
            studentName = studentName,
            totalDaysPresent = presentRecords.size,
            totalDaysAbsent = absentRecords.size,
            totalDaysExcused = excusedRecords.size,
            totalDays = totalDays,
            attendanceRate = attendanceRate,
            presentDates = presentDates,
            absentDates = absentDates,
            excusedDates = excusedDates,
            allMemorizations = allMemorizations,
            allRevisions = allRevisions,
            dailyRecords = studentRecords
        )
    }

    private val defaultAttendanceRecordsCache: List<AttendanceRecord> by lazy {
        buildAttendanceRecords("")
    }

    private val defaultQuranRecitationRecordsCache: List<QuranRecitationRecord> by lazy {
        buildQuranRecitationRecords("")
    }

    /**
     * Convert August entries to standard AttendanceRecord domain objects
     */
    fun toAttendanceRecords(teacherId: String = ""): List<AttendanceRecord> {
        if (teacherId.isEmpty()) return defaultAttendanceRecordsCache
        return buildAttendanceRecords(teacherId)
    }

    private fun buildAttendanceRecords(teacherId: String): List<AttendanceRecord> {
        return augustEntries.map { entry ->
            val id = "${entry.studentId}_${entry.date}"
            AttendanceRecord(
                id = id,
                attendanceId = id,
                studentId = entry.studentId,
                studentName = entry.studentName,
                classId = CLASS_ID,
                classRoomId = CLASS_NAME,
                teacherId = teacherId,
                studentType = "quran",
                date = entry.date,
                status = entry.attendanceStatus,
                checkInTime = if (entry.attendanceStatus == AttendanceStatus.PRESENT) "16:30" else "",
                note = when {
                    entry.hasMemorization && entry.hasRevision -> "حفظ: ${entry.memorizationText} | مراجعة: ${entry.revisionText}"
                    entry.hasMemorization -> "حفظ: ${entry.memorizationText}"
                    entry.hasRevision -> "مراجعة: ${entry.revisionText}"
                    else -> if (entry.attendanceStatus == AttendanceStatus.EXCUSED) "استئذان مسبق" else ""
                },
                notes = when {
                    entry.hasMemorization && entry.hasRevision -> "حفظ: ${entry.memorizationText} | مراجعة: ${entry.revisionText}"
                    entry.hasMemorization -> "حفظ: ${entry.memorizationText}"
                    entry.hasRevision -> "مراجعة: ${entry.revisionText}"
                    else -> if (entry.attendanceStatus == AttendanceStatus.EXCUSED) "استئذان مسبق" else ""
                },
                modifiedBy = teacherId,
                createdAt = 1788220800000L + (entry.date.replace("-", "").toLongOrNull() ?: 0L)
            )
        }
    }

    /**
     * Convert August entries to standard QuranRecitationRecord domain objects
     */
    fun toQuranRecitationRecords(teacherId: String = ""): List<QuranRecitationRecord> {
        if (teacherId.isEmpty()) return defaultQuranRecitationRecordsCache
        return buildQuranRecitationRecords(teacherId)
    }

    private fun buildQuranRecitationRecords(teacherId: String): List<QuranRecitationRecord> {
        val list = mutableListOf<QuranRecitationRecord>()
        augustEntries.forEach { entry ->
            if (entry.hasMemorization) {
                val id = "recit_${entry.studentId}_${entry.date}_memorization"
                val sName = entry.memorizationSurahName.ifBlank { "القرآن الكريم" }
                val sNum = if (entry.memorizationSurahNumber > 0) entry.memorizationSurahNumber else (QuranData.getSurahByName(sName)?.number ?: 1)
                val fAyah = if (entry.memorizationFromAyah > 0) entry.memorizationFromAyah else 1
                val tAyah = if (entry.memorizationToAyah > 0) entry.memorizationToAyah else fAyah

                list.add(
                    QuranRecitationRecord(
                        id = id,
                        studentId = entry.studentId,
                        studentName = entry.studentName,
                        classId = CLASS_ID,
                        teacherId = teacherId,
                        surahName = sName,
                        surah = sName,
                        surahNumber = sNum,
                        fromAyah = fAyah,
                        toAyah = tAyah,
                        type = RecitationType.NEW_MEMORIZATION,
                        date = entry.date,
                        score = 100,
                        performanceLevel = PerformanceLevel.EXCELLENT,
                        notes = entry.memorizationText,
                        teacherNotes = entry.memorizationText,
                        createdAt = 1788220800000L + (entry.date.replace("-", "").toLongOrNull() ?: 0L)
                    )
                )
            }

            if (entry.hasRevision) {
                val id = "recit_${entry.studentId}_${entry.date}_revision"
                val sName = entry.revisionSurahName.ifBlank { "القرآن الكريم" }
                val sNum = if (entry.revisionSurahNumber > 0) entry.revisionSurahNumber else (QuranData.getSurahByName(sName)?.number ?: 1)
                val fAyah = if (entry.revisionFromAyah > 0) entry.revisionFromAyah else 1
                val tAyah = if (entry.revisionToAyah > 0) entry.revisionToAyah else fAyah

                list.add(
                    QuranRecitationRecord(
                        id = id,
                        studentId = entry.studentId,
                        studentName = entry.studentName,
                        classId = CLASS_ID,
                        teacherId = teacherId,
                        surahName = sName,
                        surah = sName,
                        surahNumber = sNum,
                        fromAyah = fAyah,
                        toAyah = tAyah,
                        type = RecitationType.REVISION,
                        date = entry.date,
                        score = 100,
                        performanceLevel = PerformanceLevel.EXCELLENT,
                        notes = entry.revisionText,
                        teacherNotes = entry.revisionText,
                        createdAt = 1788220800000L + (entry.date.replace("-", "").toLongOrNull() ?: 0L) + 1000L
                    )
                )
            }
        }
        return list
    }

    /**
     * Synchronize August 2026 data into local Room Database once per session if needed.
     * Uses batch inserts to avoid individual SQLite transaction storms.
     */
    suspend fun syncAugust2026Data(database: AmjadAppDatabase) {
        if (isSyncedInSession) return
        try {
            val existingAttCount = database.attendanceDao().getAttendanceCount()
            val existingRecCount = database.quranDao().getRecitationsCount()

            val teacherId = try { FirebaseInitializer.auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            val attendanceList = toAttendanceRecords(teacherId)
            val recitationList = toQuranRecitationRecords(teacherId)

            if (existingAttCount >= attendanceList.size && existingRecCount >= recitationList.size) {
                isSyncedInSession = true
                return
            }

            // Batch insert in 2 single transactions instead of 200+ individual transactions
            database.attendanceDao().insertAttendanceRecords(attendanceList.map { AttendanceEntity.fromDomain(it) })
            database.quranDao().insertRecitations(recitationList.map { QuranRecitationEntity.fromDomain(it) })
            isSyncedInSession = true
            Log.d(TAG, "Successfully batch-populated ${attendanceList.size} August 2026 attendance records and ${recitationList.size} recitations into Room")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving August 2026 data", e)
        }
    }
}
