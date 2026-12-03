package com.example.data.source

import android.util.Log
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Automated Data Seeder to populate initial canonical classes, students,
 * assignments, exams, schedule events, and institution settings for the active teacher.
 */
object DemoDataSeeder {

    private const val TAG = "DemoDataSeeder"

    suspend fun seedTeacherData(
        teacherId: String,
        repository: AppRepository,
        forceSeed: Boolean = false
    ): kotlin.Result<Unit> {
        return try {
            val effectiveTeacherId = teacherId.trim().ifBlank { "teacher_default" }
            Log.d(TAG, "Starting seedTeacherData for teacherId: $effectiveTeacherId, forceSeed: $forceSeed")

            // 1. Check if classes already exist for this teacher unless forced
            if (!forceSeed) {
                val existingClasses = try {
                    repository.getClassRooms().first()
                } catch (e: Exception) {
                    emptyList()
                }
                val teacherClasses = existingClasses.filter { it.teacherId == effectiveTeacherId }
                if (teacherClasses.isNotEmpty()) {
                    Log.d(TAG, "Teacher already has ${teacherClasses.size} classes. Skipping auto-seeding.")
                    return kotlin.Result.success(Unit)
                }
            }

            val now = System.currentTimeMillis()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val todayDateStr = dateFormat.format(Date(now))
            val dueDateStr = dateFormat.format(Date(now + 3 * 86400000L))

            // 2. Create 2 Default Classes
            val schoolClassId = "class_school_${UUID.randomUUID().toString().take(8)}"
            val quranClassId = "class_quran_${UUID.randomUUID().toString().take(8)}"

            val schoolClass = ClassRoom(
                id = schoolClassId,
                name = "الصف السابع (عام)",
                grade = "الصف السابع",
                description = "فصل التعليم العام - المرحلة المتوسطة",
                studentCount = 4,
                averageScore = 91.7,
                teacherId = effectiveTeacherId,
                teacherName = "الأستاذ أمجد",
                academicYear = "1447 / 1448 هـ",
                status = ClassStatus.ACTIVE,
                createdAt = now
            )

            val quranClass = ClassRoom(
                id = quranClassId,
                name = "حلقة الإتقان (قرآن كريم)",
                grade = "حلقة القرآن الكريم",
                description = "حلقة تحفيظ وتجويد القرآن الكريم - مدرسة دروب الخير",
                studentCount = 4,
                averageScore = 94.6,
                teacherId = effectiveTeacherId,
                teacherName = "الأستاذ أمجد",
                academicYear = "1447 / 1448 هـ",
                status = ClassStatus.ACTIVE,
                createdAt = now
            )

            repository.addClassRoom(schoolClass)
            repository.addClassRoom(quranClass)
            Log.d(TAG, "Successfully seeded 2 classes: $schoolClassId, $quranClassId")

            // 3. Create 8 Canonical Students
            val students = listOf(
                // 4 School Students
                Student(
                    id = "student_s1_${UUID.randomUUID().toString().take(8)}",
                    name = "عمر خالد السعيد",
                    studentNumber = "1001",
                    grade = "الصف السابع",
                    classRoom = "الصف السابع (عام)",
                    classId = schoolClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "school",
                    phone = "0551234567",
                    parentName = "خالد السعيد",
                    notes = "طالب متميز ومتفاعل",
                    averageScore = 94.5,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),
                Student(
                    id = "student_s2_${UUID.randomUUID().toString().take(8)}",
                    name = "عبدالرحمن محمد السالم",
                    studentNumber = "1002",
                    grade = "الصف السابع",
                    classRoom = "الصف السابع (عام)",
                    classId = schoolClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "school",
                    phone = "0552345678",
                    parentName = "محمد السالم",
                    notes = "مشارك نشط في الأنشطة المدرسية",
                    averageScore = 89.0,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),
                Student(
                    id = "student_s3_${UUID.randomUUID().toString().take(8)}",
                    name = "يوسف أحمد المحمدي",
                    studentNumber = "1003",
                    grade = "الصف السابع",
                    classRoom = "الصف السابع (عام)",
                    classId = schoolClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "school",
                    phone = "0553456789",
                    parentName = "أحمد المحمدي",
                    notes = "الأول على الفصل في اختبارات الشهر",
                    averageScore = 98.0,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),
                Student(
                    id = "student_s4_${UUID.randomUUID().toString().take(8)}",
                    name = "حسام إبراهيم الغامدي",
                    studentNumber = "1004",
                    grade = "الصف السابع",
                    classRoom = "الصف السابع (عام)",
                    classId = schoolClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "school",
                    phone = "0554567890",
                    parentName = "إبراهيم الغامدي",
                    notes = "يحتاج متابعة في مادة الرياضيات",
                    averageScore = 85.5,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),

                // 4 Quran Circle Students
                Student(
                    id = "student_q1_${UUID.randomUUID().toString().take(8)}",
                    name = "أنس معاذ القحطاني",
                    studentNumber = "2001",
                    grade = "حلقة القرآن الكريم",
                    classRoom = "حلقة الإتقان (قرآن كريم)",
                    classId = quranClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "quran",
                    phone = "0555678901",
                    parentName = "معاذ القحطاني",
                    notes = "يتمتع بصوت ندي وحفظ متقن للأجزاء المقررة",
                    averageScore = 96.0,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),
                Student(
                    id = "student_q2_${UUID.randomUUID().toString().take(8)}",
                    name = "حمزة طارق الزهراني",
                    studentNumber = "2002",
                    grade = "حلقة القرآن الكريم",
                    classRoom = "حلقة الإتقان (قرآن كريم)",
                    classId = quranClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "quran",
                    phone = "0556789012",
                    parentName = "طارق الزهراني",
                    notes = "متقن لأحكام التجويد ومخارج الحروف",
                    averageScore = 92.5,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),
                Student(
                    id = "student_q3_${UUID.randomUUID().toString().take(8)}",
                    name = "بلال عثمان الشهري",
                    studentNumber = "2003",
                    grade = "حلقة القرآن الكريم",
                    classRoom = "حلقة الإتقان (قرآن كريم)",
                    classId = quranClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "quran",
                    phone = "0557890123",
                    parentName = "عثمان الشهري",
                    notes = "أتم حفظ 5 أجزاء بتقدير ممتاز",
                    averageScore = 99.0,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                ),
                Student(
                    id = "student_q4_${UUID.randomUUID().toString().take(8)}",
                    name = "إبراهيم صالح العمري",
                    studentNumber = "2004",
                    grade = "حلقة القرآن الكريم",
                    classRoom = "حلقة الإتقان (قرآن كريم)",
                    classId = quranClassId,
                    teacherId = effectiveTeacherId,
                    studentType = "quran",
                    phone = "0558901234",
                    parentName = "صالح العمري",
                    notes = "مواظب على الحضور اليومي في الحلقة",
                    averageScore = 91.0,
                    status = StudentStatus.ACTIVE,
                    createdAt = now
                )
            )

            for (student in students) {
                repository.addStudent(student)
            }
            Log.d(TAG, "Successfully seeded ${students.size} students")

            // 4. Create Sample Active Assignment
            val assignmentId = "assign_${UUID.randomUUID().toString().take(8)}"
            val assignment = Assignment(
                id = assignmentId,
                title = "واجب تطبيقات سورة البقرة وأحكام التجويد",
                description = "استخراج أحكام النون الساكنة والتنوين وتدوين معاني الكلمات من الآيات (1-20)",
                instructions = "يرجى كتابة الحل بوضوح وإرفاق صورة للدفتر إن وجدت",
                subject = "القرآن والتجويد",
                grade = "حلقة القرآن الكريم",
                classRoom = "حلقة الإتقان (قرآن كريم)",
                classId = quranClassId,
                sectionId = "quran",
                assignmentType = "واجب دراسي",
                teacherId = effectiveTeacherId,
                studentIds = students.filter { it.classId == quranClassId }.map { it.id },
                startDate = todayDateStr,
                dueDate = dueDateStr,
                status = AssignmentStatus.PUBLISHED,
                submissionType = SubmissionType.TEXT_AND_FILE,
                maxScore = 100,
                totalScore = 100,
                totalStudents = 4,
                submittedCount = 1,
                createdAt = now,
                updatedAt = now
            )
            repository.addAssignment(assignment)
            Log.d(TAG, "Successfully seeded sample assignment: $assignmentId")

            // 5. Create Sample Active Exam with Questions
            val examId = "exam_${UUID.randomUUID().toString().take(8)}"
            val exam = Exam(
                id = examId,
                title = "اختبار التلاوة والتجويد النصفي",
                description = "تقييم إتقان أحكام النون الساكنة والتنوين والمدود",
                subject = "القرآن والتجويد",
                grade = "حلقة القرآن الكريم",
                classRoom = "حلقة الإتقان (قرآن كريم)",
                classId = quranClassId,
                teacherId = effectiveTeacherId,
                studentType = "quran",
                examContext = "quran",
                date = todayDateStr,
                startDate = todayDateStr,
                startTime = "09:00",
                endDate = todayDateStr,
                endTime = "10:00",
                durationMinutes = 45,
                totalQuestions = 3,
                maxScore = 100,
                totalScore = 100,
                status = ExamStatus.PUBLISHED,
                studentsCount = 4,
                accessCode = "778899",
                isAccessCodeEnabled = true,
                createdAt = now,
                updatedAt = now
            )
            repository.addExam(exam)

            val questions = listOf(
                Question(
                    id = "q1_${UUID.randomUUID().toString().take(8)}",
                    examId = examId,
                    text = "ما هو حكم النون الساكنة في قوله تعالى: (مِن بَعْدِ)؟",
                    type = QuestionType.MULTIPLE_CHOICE,
                    points = 30,
                    options = listOf("إقلاب", "إظهار حلقي", "إدغام بغنة", "إخفاء حقيقي"),
                    correctAnswer = "إقلاب",
                    order = 1
                ),
                Question(
                    id = "q2_${UUID.randomUUID().toString().take(8)}",
                    examId = examId,
                    text = "حروف الإظهار الحلقي مجموعة في أوائل كلمات (أخي هاك علماً حازه غير خاسر).",
                    type = QuestionType.TRUE_FALSE,
                    points = 30,
                    options = listOf("صح", "خطأ"),
                    correctAnswer = "صح",
                    order = 2
                ),
                Question(
                    id = "q3_${UUID.randomUUID().toString().take(8)}",
                    examId = examId,
                    text = "اذكر شروط المد اللازم الكلمي المثقل مع مثال.",
                    type = QuestionType.SHORT_ANSWER,
                    points = 40,
                    order = 3,
                    instructions = "أجب باختصار مع ذكر مثال من القرآن الكريم"
                )
            )
            repository.updateQuestions(questions)
            Log.d(TAG, "Successfully seeded sample exam and questions: $examId")

            // 6. Create 2 Sample Schedule Events for Today
            val event1 = ScheduleEvent(
                id = "event_quran_${UUID.randomUUID().toString().take(8)}",
                teacherId = effectiveTeacherId,
                teacherName = "الأستاذ أمجد",
                title = "حلقة تحفيظ وتسميع سورة الإسراء",
                description = "جلسة التسميع اليومية ومراجعة الأرباع المقررة مع الطلاب",
                type = ScheduleEventType.QURAN_CIRCLE,
                classId = quranClassId,
                className = "حلقة الإتقان (قرآن كريم)",
                studentIds = students.filter { it.classId == quranClassId }.map { it.id },
                date = todayDateStr,
                startTime = "16:30",
                endTime = "17:45",
                visibleToStudents = true,
                reminderEnabled = true,
                reminderMinutes = 30,
                createdAt = now,
                updatedAt = now
            )

            val event2 = ScheduleEvent(
                id = "event_school_${UUID.randomUUID().toString().take(8)}",
                teacherId = effectiveTeacherId,
                teacherName = "الأستاذ أمجد",
                title = "حصة مراجعة المفاهيم والنحو",
                description = "مراجعة قواعد الإعراب وحل تدريبات الأنشطة الصفية",
                type = ScheduleEventType.REVISION,
                classId = schoolClassId,
                className = "الصف السابع (عام)",
                studentIds = students.filter { it.classId == schoolClassId }.map { it.id },
                date = todayDateStr,
                startTime = "08:30",
                endTime = "09:15",
                visibleToStudents = true,
                reminderEnabled = true,
                reminderMinutes = 15,
                createdAt = now,
                updatedAt = now
            )

            repository.addScheduleEvent(event1)
            repository.addScheduleEvent(event2)
            Log.d(TAG, "Successfully seeded 2 schedule events for today: $todayDateStr")

            // 7. Update Institution Settings
            val institutionSettings = InstitutionSettings(
                id = "general",
                schoolName = "مدرسة دروب الخير",
                circleName = "حلقة الإتقان (قرآن كريم)",
                academicYear = "1447 / 1448 هـ",
                teacherName = "الأستاذ أمجد",
                phone = "0500000000",
                email = "amjad@school.edu.sa",
                address = "المملكة العربية السعودية",
                updatedAt = now
            )
            repository.saveInstitutionSettings(institutionSettings)
            Log.d(TAG, "Successfully updated default institution settings")

            kotlin.Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error seeding teacher data", e)
            kotlin.Result.failure(e)
        }
    }
}
