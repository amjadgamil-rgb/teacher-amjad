import re

with open("app/src/main/java/com/example/data/repository/FirestoreAppRepository.kt", "r") as f:
    content = f.read()

# Add import
if "FirestoreAuditLogDataSource" not in content:
    content = content.replace("import com.example.data.source.FirestoreAttendanceDataSource", "import com.example.data.source.FirestoreAttendanceDataSource\nimport com.example.data.source.FirestoreAuditLogDataSource")

# Add property
if "private val auditDataSource" not in content:
    content = content.replace("private val scheduleDataSource: com.example.data.source.FirestoreScheduleDataSource = com.example.data.source.FirestoreScheduleDataSource()", "private val scheduleDataSource: com.example.data.source.FirestoreScheduleDataSource = com.example.data.source.FirestoreScheduleDataSource(),\n    private val auditDataSource: FirestoreAuditLogDataSource = FirestoreAuditLogDataSource()")

# Add logs
content = content.replace(
    "override suspend fun addStudent(student: Student) {\n        studentDataSource.addStudent(student)\n    }",
    'override suspend fun addStudent(student: Student) {\n        studentDataSource.addStudent(student)\n        auditDataSource.logAction("ADD_STUDENT", student.id, student.name, "تمت إضافة الطالب: ${student.name}")\n    }'
)

content = content.replace(
    "override suspend fun updateStudent(student: Student) {\n        studentDataSource.updateStudent(student)\n    }",
    'override suspend fun updateStudent(student: Student) {\n        studentDataSource.updateStudent(student)\n        auditDataSource.logAction("UPDATE_STUDENT", student.id, student.name, "تم تعديل بيانات الطالب: ${student.name}")\n    }'
)

content = content.replace(
    "override suspend fun deleteStudent(id: String) {\n        studentDataSource.deleteStudent(id)\n    }",
    'override suspend fun deleteStudent(id: String) {\n        studentDataSource.deleteStudent(id)\n        auditDataSource.logAction("DELETE_STUDENT", id, "", "تم حذف الطالب (ID: $id)")\n    }'
)

content = content.replace(
    "override suspend fun saveAttendanceRecords(records: List<AttendanceRecord>, classId: String, date: String) {\n        attendanceDataSource.saveAttendanceRecords(records, classId, date)\n    }",
    'override suspend fun saveAttendanceRecords(records: List<AttendanceRecord>, classId: String, date: String) {\n        attendanceDataSource.saveAttendanceRecords(records, classId, date)\n        auditDataSource.logAction("UPDATE_ATTENDANCE", classId, date, "تم تسجيل/تحديث غياب وحضور حلقة ($classId) لتاريخ $date")\n    }'
)

content = content.replace(
    "override suspend fun saveRecitationRecord(record: QuranRecitationRecord) {\n        quranDataSource.saveRecitationRecord(record)\n    }",
    'override suspend fun saveRecitationRecord(record: QuranRecitationRecord) {\n        quranDataSource.saveRecitationRecord(record)\n        auditDataSource.logAction("SAVE_RECITATION", record.studentId, record.studentName, "تم تسجيل حفظ/مراجعة للطالب: ${record.studentName}")\n    }'
)

content = content.replace(
    "override suspend fun addExam(exam: Exam) {\n        examDataSource.addExam(exam)\n    }",
    'override suspend fun addExam(exam: Exam) {\n        examDataSource.addExam(exam)\n        auditDataSource.logAction("ADD_EXAM", exam.id, exam.title, "تم إنشاء اختبار جديد: ${exam.title}")\n    }'
)

content = content.replace(
    "override suspend fun updateExam(exam: Exam) {\n        examDataSource.updateExam(exam)\n    }",
    'override suspend fun updateExam(exam: Exam) {\n        examDataSource.updateExam(exam)\n        auditDataSource.logAction("UPDATE_EXAM", exam.id, exam.title, "تم تعديل الاختبار: ${exam.title}")\n    }'
)

content = content.replace(
    "override suspend fun updateExamSubmission(submission: ExamSubmission) {\n        examDataSource.updateSubmission(submission)\n    }",
    'override suspend fun updateExamSubmission(submission: ExamSubmission) {\n        examDataSource.updateSubmission(submission)\n        auditDataSource.logAction("GRADE_EXAM", submission.studentId, submission.studentName, "تم تقييم/تصحيح اختبار للطالب: ${submission.studentName}")\n    }'
)

content = content.replace(
    "override suspend fun addAssignment(assignment: Assignment) {\n        assignmentDataSource.addAssignment(assignment)\n    }",
    'override suspend fun addAssignment(assignment: Assignment) {\n        assignmentDataSource.addAssignment(assignment)\n        auditDataSource.logAction("ADD_ASSIGNMENT", assignment.id, assignment.title, "تم إنشاء واجب جديد: ${assignment.title}")\n    }'
)

content = content.replace(
    "override suspend fun updateSubmission(submission: Submission) {\n        assignmentDataSource.updateSubmission(submission)\n    }",
    'override suspend fun updateSubmission(submission: Submission) {\n        assignmentDataSource.updateSubmission(submission)\n        auditDataSource.logAction("GRADE_ASSIGNMENT", submission.studentId, submission.studentName, "تم تصحيح واجب للطالب: ${submission.studentName}")\n    }'
)


with open("app/src/main/java/com/example/data/repository/FirestoreAppRepository.kt", "w") as f:
    f.write(content)
