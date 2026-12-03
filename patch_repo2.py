with open("app/src/main/java/com/example/data/repository/FirestoreAppRepository.kt", "r") as f:
    content = f.read()

content = content.replace(
    "override suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {\n        attendanceDataSource.saveAttendanceRecords(records)\n    }",
    'override suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {\n        attendanceDataSource.saveAttendanceRecords(records)\n        if (records.isNotEmpty()) auditDataSource.logAction("UPDATE_ATTENDANCE", records.first().classId, records.first().date, "تم تسجيل/تحديث حضور لتاريخ ${records.first().date}")\n    }'
)

content = content.replace(
    "override suspend fun addRecitationRecord(record: QuranRecitationRecord) {\n        quranDataSource.addRecitationRecord(record)\n    }",
    'override suspend fun addRecitationRecord(record: QuranRecitationRecord) {\n        quranDataSource.addRecitationRecord(record)\n        auditDataSource.logAction("ADD_RECITATION", record.studentId, record.studentName, "تم تسجيل حفظ/مراجعة للطالب: ${record.studentName}")\n    }'
)

content = content.replace(
    "override suspend fun updateRecitationRecord(record: QuranRecitationRecord) {\n        quranDataSource.updateRecitationRecord(record)\n    }",
    'override suspend fun updateRecitationRecord(record: QuranRecitationRecord) {\n        quranDataSource.updateRecitationRecord(record)\n        auditDataSource.logAction("UPDATE_RECITATION", record.studentId, record.studentName, "تم تعديل حفظ/مراجعة للطالب: ${record.studentName}")\n    }'
)

with open("app/src/main/java/com/example/data/repository/FirestoreAppRepository.kt", "w") as f:
    f.write(content)

