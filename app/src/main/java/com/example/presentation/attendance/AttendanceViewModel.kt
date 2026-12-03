package com.example.presentation.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.example.data.source.DemoDataSeeder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AttendanceSortOption(val title: String) {
    NAME_ASC("الاسم (أ-ي)"),
    NAME_DESC("الاسم (ي-أ)"),
    ATTENDANCE_RATE("نسبة الحضور (الأعلى)"),
    ABSENCES_COUNT("الأكثر غياباً"),
    LATE_COUNT("الأكثر تأخراً")
}

data class AttendanceDaySummary(
    val totalStudents: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val excusedCount: Int = 0,
    val attendanceRate: Float = 0f,
    val absenceRate: Float = 0f
)

data class StudentHistoricalAttendanceStat(
    val studentId: String = "",
    val totalDays: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val excusedCount: Int = 0,
    val attendanceRate: Float = 100f
)

data class StudentFollowUpItem(
    val student: Student,
    val absentCount: Int,
    val lateCount: Int,
    val attendanceRate: Float,
    val reason: String
)

class AttendanceViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val teacherId = auth.currentUser?.uid ?: ""
    private var loadDataJob: Job? = null
    private var loadHistoricalJob: Job? = null

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .map { list -> list.filter { it.teacherId == teacherId || teacherId.isEmpty() } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    private val _selectedClassId = MutableStateFlow<String?>(null)
    val selectedClassId = _selectedClassId.asStateFlow()

    private val _selectedDate = MutableStateFlow(getCurrentDate())
    val selectedDate = _selectedDate.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(AttendanceSortOption.NAME_ASC)
    val sortOption = _sortOption.asStateFlow()

    private val _studentsInClass = MutableStateFlow<List<Student>>(emptyList())
    val studentsInClass = _studentsInClass.asStateFlow()

    private val _historicalClassRecords = MutableStateFlow<List<AttendanceRecord>>(emptyList())

    private val _attendanceMap = MutableStateFlow<Map<String, AttendanceStatus>>(emptyMap())
    val attendanceMap = _attendanceMap.asStateFlow()

    private val _notesMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val notesMap = _notesMap.asStateFlow()

    private val _isRecordedForDate = MutableStateFlow(false)
    val isRecordedForDate = _isRecordedForDate.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess = _saveSuccess.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    // Map of student historical stats for fast sorting and alerts
    val studentHistoricalStats: StateFlow<Map<String, StudentHistoricalAttendanceStat>> = combine(
        _studentsInClass,
        _historicalClassRecords
    ) { students, records ->
        val map = mutableMapOf<String, StudentHistoricalAttendanceStat>()
        students.forEach { student ->
            val studentRecords = records.filter { it.studentId == student.id }
            val totalDays = studentRecords.size
            val present = studentRecords.count { it.status == AttendanceStatus.PRESENT }
            val absent = studentRecords.count { it.status == AttendanceStatus.ABSENT }
            val late = studentRecords.count { it.status == AttendanceStatus.LATE }
            val excused = studentRecords.count { it.status == AttendanceStatus.EXCUSED }
            val rate = if (totalDays > 0) ((present + excused) * 100f / totalDays) else 100f
            map[student.id] = StudentHistoricalAttendanceStat(
                studentId = student.id,
                totalDays = totalDays,
                presentCount = present,
                absentCount = absent,
                lateCount = late,
                excusedCount = excused,
                attendanceRate = rate
            )
        }
        map
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyMap())

    // High Absenteeism / Follow-up alert list (3 or more absences or attendance rate < 85%)
    val studentsNeedingAttention: StateFlow<List<StudentFollowUpItem>> = combine(
        _studentsInClass,
        studentHistoricalStats
    ) { students, statsMap ->
        students.mapNotNull { student ->
            val stat = statsMap[student.id]
            if (stat != null && stat.totalDays >= 2 && (stat.absentCount >= 3 || stat.attendanceRate < 85f || stat.lateCount >= 4)) {
                val reason = when {
                    stat.absentCount >= 3 -> "تكرار الغياب (${stat.absentCount} أيام)"
                    stat.attendanceRate < 85f -> "انخفاض نسبة الحضور (${stat.attendanceRate.toInt()}%)"
                    else -> "تكرار التأخر (${stat.lateCount} مرات)"
                }
                StudentFollowUpItem(
                    student = student,
                    absentCount = stat.absentCount,
                    lateCount = stat.lateCount,
                    attendanceRate = stat.attendanceRate,
                    reason = reason
                )
            } else null
        }.sortedByDescending { it.absentCount }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Filtered & Sorted Student List
    val filteredStudents: StateFlow<List<Student>> = combine(
        _studentsInClass,
        _searchQuery,
        _sortOption,
        studentHistoricalStats
    ) { list, query, sort, statsMap ->
        val distinctList = list.distinctBy { it.name.trim() }.sortedBy { it.studentNumber }
        val filtered = if (query.isBlank()) {
            distinctList
        } else {
            val q = query.trim().lowercase(Locale.getDefault())
            distinctList.filter {
                it.name.lowercase(Locale.getDefault()).contains(q) ||
                it.id.contains(q) ||
                it.studentNumber.contains(q)
            }
        }

        when (sort) {
            AttendanceSortOption.NAME_ASC -> filtered.sortedBy { it.name }
            AttendanceSortOption.NAME_DESC -> filtered.sortedByDescending { it.name }
            AttendanceSortOption.ATTENDANCE_RATE -> filtered.sortedByDescending {
                statsMap[it.id]?.attendanceRate ?: 100f
            }
            AttendanceSortOption.ABSENCES_COUNT -> filtered.sortedByDescending {
                statsMap[it.id]?.absentCount ?: 0
            }
            AttendanceSortOption.LATE_COUNT -> filtered.sortedByDescending {
                statsMap[it.id]?.lateCount ?: 0
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Summary stats for currently displayed date and map
    val summaryStats: StateFlow<AttendanceDaySummary> = combine(
        _studentsInClass,
        _attendanceMap
    ) { students, map ->
        val distinct = students.distinctBy { it.name.trim() }
        val total = distinct.size
        if (total == 0) {
            AttendanceDaySummary()
        } else {
            val present = distinct.count { (map[it.id] ?: AttendanceStatus.PRESENT) == AttendanceStatus.PRESENT }
            val absent = distinct.count { map[it.id] == AttendanceStatus.ABSENT }
            val late = distinct.count { map[it.id] == AttendanceStatus.LATE }
            val excused = distinct.count { map[it.id] == AttendanceStatus.EXCUSED }
            val attRate = if (total > 0) ((present + excused) * 100f / total) else 0f
            val absRate = if (total > 0) (absent * 100f / total) else 0f
            AttendanceDaySummary(
                totalStudents = total,
                presentCount = present,
                absentCount = absent,
                lateCount = late,
                excusedCount = excused,
                attendanceRate = attRate,
                absenceRate = absRate
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), AttendanceDaySummary())

    init {
        viewModelScope.launch {
            classes.collect { clsList ->
                if (clsList.isNotEmpty() && _selectedClassId.value == null) {
                    selectClass(clsList.first().id)
                }
            }
        }
    }

    fun selectClass(classId: String) {
        _selectedClassId.value = classId
        loadData()
        loadHistoricalRecords(classId)
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        loadData()
    }

    fun setToday() {
        _selectedDate.value = getCurrentDate()
        loadData()
    }

    fun setYesterday() {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            _selectedDate.value = sdf.format(cal.time)
            loadData()
        } catch (e: Exception) {
            _selectedDate.value = getCurrentDate()
            loadData()
        }
    }

    fun shiftDate(days: Int) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.time = sdf.parse(_selectedDate.value) ?: Date()
            cal.add(Calendar.DAY_OF_YEAR, days)
            _selectedDate.value = sdf.format(cal.time)
            loadData()
        } catch (e: Exception) {
            _selectedDate.value = getCurrentDate()
            loadData()
        }
    }

    fun goToPreviousDay() {
        shiftDate(-1)
    }

    fun goToNextDay() {
        shiftDate(1)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: AttendanceSortOption) {
        _sortOption.value = option
    }

    private fun loadHistoricalRecords(classId: String) {
        loadHistoricalJob?.cancel()
        loadHistoricalJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.getAttendanceByClass(classId).collect { records ->
                    _historicalClassRecords.value = records
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                // Silently ignore or fallback
            }
        }
    }

    fun loadData() {
        val classId = _selectedClassId.value ?: return
        val date = _selectedDate.value
        _isLoading.value = true
        _errorMessage.value = null

        loadDataJob?.cancel()
        loadDataJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val allStudents = repository.getStudents().first()
                val rawStudentList = allStudents.filter { it.classId == classId || it.classRoom == classId }
                val distinctStudents = rawStudentList
                    .distinctBy { it.name.trim() }
                    .sortedBy { it.studentNumber }
                _studentsInClass.value = distinctStudents

                repository.getAttendanceRecords(classId, date).collect { records ->
                    val statusMap = mutableMapOf<String, AttendanceStatus>()
                    val noteMap = mutableMapOf<String, String>()

                    if (records.isNotEmpty()) {
                        _isRecordedForDate.value = true
                        val recordsByStudentId = records.associateBy { it.studentId }
                        val recordsByName = records.associateBy { it.studentName.trim() }

                        distinctStudents.forEach { student ->
                            val matchedRecord = recordsByStudentId[student.id]
                                ?: recordsByName[student.name.trim()]
                                ?: records.find { it.studentName.isNotBlank() && (it.studentName.contains(student.name.trim()) || student.name.contains(it.studentName.trim())) }

                            if (matchedRecord != null) {
                                statusMap[student.id] = matchedRecord.status
                                val noteText = matchedRecord.notes.ifBlank { matchedRecord.note }
                                if (noteText.isNotBlank()) {
                                    noteMap[student.id] = noteText
                                }
                            } else {
                                statusMap[student.id] = AttendanceStatus.PRESENT
                            }
                        }
                    } else {
                        _isRecordedForDate.value = false
                        // Default all to PRESENT on first view
                        distinctStudents.forEach { s ->
                            statusMap[s.id] = AttendanceStatus.PRESENT
                        }
                    }
                    _attendanceMap.value = statusMap
                    _notesMap.value = noteMap
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                android.util.Log.e("AttendanceVM", "Error loading attendance", e)
                _isLoading.value = false
                _errorMessage.value = "تعذر تحديث البيانات، يرجى المحاولة لاحقاً"
            }
        }
    }

    fun loadAttendanceForDate(date: String) {
        selectDate(date)
    }

    fun setStudents(studentList: List<Student>) {
        val uniqueStudents = studentList
            .distinctBy { it.name.trim() }
            .sortedBy { it.studentNumber }
        _studentsInClass.value = uniqueStudents
    }

    fun updateStudentAttendance(studentId: String, status: AttendanceStatus) {
        updateStatus(studentId, status)
    }

    fun updateStatus(studentId: String, status: AttendanceStatus) {
        val current = _attendanceMap.value.toMutableMap()
        current[studentId] = status
        _attendanceMap.value = current
    }

    fun updateNote(studentId: String, note: String) {
        val current = _notesMap.value.toMutableMap()
        if (note.isBlank()) {
            current.remove(studentId)
        } else {
            current[studentId] = note
        }
        _notesMap.value = current
    }

    fun markAll(status: AttendanceStatus) {
        val current = _attendanceMap.value.toMutableMap()
        _studentsInClass.value.forEach { student ->
            current[student.id] = status
        }
        _attendanceMap.value = current
    }

    fun markRemaining(status: AttendanceStatus) {
        val current = _attendanceMap.value.toMutableMap()
        _studentsInClass.value.forEach { student ->
            if (!current.containsKey(student.id)) {
                current[student.id] = status
            }
        }
        _attendanceMap.value = current
    }

    fun saveAttendance() {
        val classId = _selectedClassId.value ?: return
        val date = _selectedDate.value
        val map = _attendanceMap.value
        val notes = _notesMap.value
        val students = _studentsInClass.value

        if (students.isEmpty()) {
            _errorMessage.value = "لا يوجد طلاب في هذا الفصل لحفظ الحضور"
            return
        }

        _isSaving.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val checkInTime = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                val now = System.currentTimeMillis()
                val recordsToSave = students.map { student ->
                    val studentStatus = map[student.id] ?: AttendanceStatus.PRESENT
                    val studentNote = notes[student.id] ?: ""
                    val docId = "${student.id}_${date}"
                    AttendanceRecord(
                        id = docId,
                        attendanceId = docId,
                        studentId = student.id,
                        studentName = student.name,
                        classId = classId,
                        classRoomId = classId,
                        teacherId = teacherId,
                        date = date,
                        status = studentStatus,
                        checkInTime = checkInTime,
                        note = studentNote,
                        notes = studentNote,
                        modifiedBy = teacherId,
                        createdAt = now,
                        updatedAt = now
                    )
                }
                repository.saveAttendanceRecords(recordsToSave)
                _isSaving.value = false
                _saveSuccess.value = true
                _isRecordedForDate.value = true
                loadHistoricalRecords(classId)
            } catch (e: Exception) {
                _isSaving.value = false
                _errorMessage.value = "فشل في حفظ سجل الحضور: ${e.message ?: "يرجى المحاولة مرة أخرى"}"
            }
        }
    }

    fun getShareableSummary(): String {
        val className = classes.value.find { it.id == _selectedClassId.value }?.name ?: "الفصل الدراسي"
        val date = _selectedDate.value
        val stats = summaryStats.value
        val students = _studentsInClass.value
        val map = _attendanceMap.value
        val notes = _notesMap.value

        val absents = students.filter { map[it.id] == AttendanceStatus.ABSENT }
        val lates = students.filter { map[it.id] == AttendanceStatus.LATE }
        val excused = students.filter { map[it.id] == AttendanceStatus.EXCUSED }

        val sb = java.lang.StringBuilder()
        sb.append("📋 تقرير حضور الفصل: $className\n")
        sb.append("📅 التاريخ: $date\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("👥 إجمالي الطلاب: ${stats.totalStudents}\n")
        sb.append("✅ الحاضرون: ${stats.presentCount} (${stats.attendanceRate.toInt()}%)\n")
        sb.append("❌ الغائبون: ${stats.absentCount}\n")
        sb.append("⏳ المتأخرون: ${stats.lateCount}\n")
        sb.append("📝 بعذر: ${stats.excusedCount}\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")

        if (absents.isNotEmpty()) {
            sb.append("\n🚫 قائمة الغائبين:\n")
            absents.forEachIndexed { i, s ->
                val note = notes[s.id]
                val noteStr = if (!note.isNullOrBlank()) " ($note)" else ""
                sb.append("${i + 1}. ${s.name}$noteStr\n")
            }
        }

        if (lates.isNotEmpty()) {
            sb.append("\n⏰ قائمة المتأخرين:\n")
            lates.forEachIndexed { i, s ->
                val note = notes[s.id]
                val noteStr = if (!note.isNullOrBlank()) " ($note)" else ""
                sb.append("${i + 1}. ${s.name}$noteStr\n")
            }
        }

        if (excused.isNotEmpty()) {
            sb.append("\n📄 الغائبون بعذر:\n")
            excused.forEachIndexed { i, s ->
                val note = notes[s.id]
                val noteStr = if (!note.isNullOrBlank()) " ($note)" else ""
                sb.append("${i + 1}. ${s.name}$noteStr\n")
            }
        }

        sb.append("\nتم التصدير من تطبيق الأستاذ أمجد التعليمي")
        return sb.toString()
    }

    fun resetSaveSuccess() {
        _saveSuccess.value = false
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun seedDemoData(onComplete: () -> Unit = {}) {
        val uid = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        viewModelScope.launch {
            _isLoading.value = true
            val result = DemoDataSeeder.seedTeacherData(uid, repository, forceSeed = true)
            result.onSuccess {
                loadData()
                _isLoading.value = false
                onComplete()
            }.onFailure { e ->
                _errorMessage.value = "تعذر تهيئة البيانات: ${e.localizedMessage}"
                _isLoading.value = false
            }
        }
    }

    fun seedRabiahCircle(context: android.content.Context? = null, onComplete: () -> Unit = {}) {
        val uid = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        viewModelScope.launch {
            _isLoading.value = true
            val result = com.example.data.source.RabiahCircleDataSeeder.seedRabiahCircle(uid, context)
            result.onSuccess {
                selectClass(com.example.data.source.RabiahCircleDataSeeder.CLASS_ID)
                _selectedDate.value = "2026-09-01"
                loadData()
                _isLoading.value = false
                onComplete()
            }.onFailure { e ->
                _errorMessage.value = "تعذر تهيئة حلقة ربيعة: ${e.localizedMessage}"
                _isLoading.value = false
            }
        }
    }

    private fun getCurrentDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun formatArabicDate(dateStr: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateStr) ?: return dateStr
            val arabicLocale = Locale("ar")
            val formatter = SimpleDateFormat("EEEE، d MMMM yyyy", arabicLocale)
            formatter.format(date)
        } catch (e: Exception) {
            dateStr
        }
    }
}
