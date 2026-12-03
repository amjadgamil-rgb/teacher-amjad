package com.example.presentation.dailyfollowup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranData
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.domain.model.StudentNote
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DailyFollowUpFilter(val title: String) {
    ALL("الكل"),
    COMPLETED("المكتملون"),
    PENDING("قيد الرصد"),
    ABSENT("الغياب")
}

data class StudentFollowUpItemState(
    val student: Student,
    // Attendance
    val attendanceStatus: AttendanceStatus = AttendanceStatus.PRESENT,
    val attendanceNote: String = "",
    val existingAttendanceRecordId: String = "",

    // Quran Section fields (for Quran Circle)
    val hasMemorization: Boolean = false,
    val memorizationSurah: String = "الفاتحة",
    val memorizationFromAyah: Int = 1,
    val memorizationToAyah: Int = 7,
    val memorizationScore: Int = 100,
    val existingMemorizationRecordId: String = "",

    val hasRevision: Boolean = false,
    val revisionSurah: String = "الفاتحة",
    val revisionFromAyah: Int = 1,
    val revisionToAyah: Int = 7,
    val revisionScore: Int = 100,
    val existingRevisionRecordId: String = "",

    // School Section fields (for Government School)
    val participationScore: Int = 5,
    val participationLevel: String = "ممتاز",

    // Quick teacher note
    val quickNote: String = "",

    // Local state tracking
    val isRecorded: Boolean = false,
    val isSaving: Boolean = false,
    val isDirty: Boolean = false
)

data class DailyFollowUpStats(
    val totalStudents: Int = 0,
    val recordedStudents: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val excusedCount: Int = 0,
    val memorizationCount: Int = 0,
    val revisionCount: Int = 0,
    val completionPercentage: Int = 0
)

data class DailyFollowUpUiState(
    val date: String = "",
    val formattedArabicDate: String = "",
    val section: EducationalSection = EducationalSection.QURAN,
    val studentsList: List<StudentFollowUpItemState> = emptyList(),
    val filteredStudentsList: List<StudentFollowUpItemState> = emptyList(),
    val stats: DailyFollowUpStats = DailyFollowUpStats(),
    val quranStudentsCount: Int = 0,
    val schoolStudentsCount: Int = 0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

class TeacherDailyFollowUpViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val currentTeacherId: String
        get() = auth.currentUser?.uid ?: ""

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val arabicDateFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))

    private val _selectedDate = MutableStateFlow(dateFormat.format(Date()))
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _currentSection = MutableStateFlow(EducationalSectionManager.currentSection.value)
    val currentSection: StateFlow<EducationalSection> = _currentSection.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(DailyFollowUpFilter.ALL)
    val selectedFilter: StateFlow<DailyFollowUpFilter> = _selectedFilter.asStateFlow()

    private val _userEdits = MutableStateFlow<Map<String, StudentFollowUpItemState>>(emptyMap())

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val uiState: StateFlow<DailyFollowUpUiState> = combine(
        _selectedDate,
        _currentSection,
        _searchQuery,
        _selectedFilter,
        _userEdits,
        repository.getStudents(),
        repository.getAllAttendanceRecords(),
        repository.getQuranRecitations()
    ) { args: Array<Any?> ->
        val date = args[0] as String
        val section = args[1] as EducationalSection
        val query = (args[2] as String).trim()
        val filter = args[3] as DailyFollowUpFilter
        @Suppress("UNCHECKED_CAST")
        val edits = args[4] as Map<String, StudentFollowUpItemState>
        @Suppress("UNCHECKED_CAST")
        val allStudents = args[5] as List<Student>
        @Suppress("UNCHECKED_CAST")
        val allAttendance = args[6] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val allRecitations = args[7] as List<QuranRecitationRecord>

        val formattedDate = try {
            val parsed = dateFormat.parse(date)
            if (parsed != null) arabicDateFormat.format(parsed) else date
        } catch (e: Exception) {
            date
        }

        // 1. Filter students strictly by section
        // CRITICAL: Strict separation between Quran Circle and Government School
        // Exclude "توفيق" and "علي" strictly from Quran Circle
        val quranStudents = allStudents.filter { student ->
            student.isQuranStudent &&
                    !student.name.contains("توفيق", ignoreCase = true) &&
                    !student.name.contains("علي", ignoreCase = true)
        }
        val schoolStudents = allStudents.filter { it.isSchoolStudent }

        val sectionStudents = (if (section == EducationalSection.QURAN) quranStudents else schoolStudents)
            .sortedBy { it.name }

        // 2. Map each student with attendance and recitation records for selected date
        val attendanceForDate = allAttendance.filter { it.date == date }
        val recitationsForDate = allRecitations.filter { it.date == date }

        val studentStates = sectionStudents.map { student ->
            // Check if user has active local in-progress edits for this student
            val userEdit = edits[student.id]
            if (userEdit != null) {
                userEdit
            } else {
                // Read from existing system records
                val existingAttendance = attendanceForDate.find {
                    it.studentId == student.id ||
                            it.id == "${student.id}_$date" ||
                            it.attendanceId == "${student.id}_$date"
                }

                val existingMem = recitationsForDate.find {
                    it.studentId == student.id && it.type == RecitationType.NEW_MEMORIZATION
                }
                val existingRev = recitationsForDate.find {
                    it.studentId == student.id && it.type == RecitationType.REVISION
                }

                val isRecorded = existingAttendance != null || existingMem != null || existingRev != null

                StudentFollowUpItemState(
                    student = student,
                    attendanceStatus = existingAttendance?.status ?: AttendanceStatus.PRESENT,
                    attendanceNote = existingAttendance?.notes?.ifBlank { existingAttendance.note } ?: "",
                    existingAttendanceRecordId = existingAttendance?.id ?: "",

                    hasMemorization = existingMem != null,
                    memorizationSurah = existingMem?.surahName?.ifBlank { existingMem.surah } ?: "الفاتحة",
                    memorizationFromAyah = existingMem?.fromAyah ?: 1,
                    memorizationToAyah = existingMem?.toAyah ?: 7,
                    memorizationScore = existingMem?.score ?: 100,
                    existingMemorizationRecordId = existingMem?.id ?: "",

                    hasRevision = existingRev != null,
                    revisionSurah = existingRev?.surahName?.ifBlank { existingRev.surah } ?: "الفاتحة",
                    revisionFromAyah = existingRev?.fromAyah ?: 1,
                    revisionToAyah = existingRev?.toAyah ?: 7,
                    revisionScore = existingRev?.score ?: 100,
                    existingRevisionRecordId = existingRev?.id ?: "",

                    quickNote = existingAttendance?.notes?.ifBlank { existingAttendance.note }
                        ?: existingMem?.notes?.ifBlank { existingMem.teacherNotes }
                        ?: existingRev?.notes?.ifBlank { existingRev.teacherNotes }
                        ?: "",
                    isRecorded = isRecorded,
                    isDirty = false
                )
            }
        }

        // 3. Compute statistics
        val total = studentStates.size
        val recorded = studentStates.count { it.isRecorded || it.isDirty }
        val present = studentStates.count { (it.isRecorded || it.isDirty) && it.attendanceStatus == AttendanceStatus.PRESENT }
        val absent = studentStates.count { (it.isRecorded || it.isDirty) && it.attendanceStatus == AttendanceStatus.ABSENT }
        val late = studentStates.count { (it.isRecorded || it.isDirty) && it.attendanceStatus == AttendanceStatus.LATE }
        val excused = studentStates.count { (it.isRecorded || it.isDirty) && it.attendanceStatus == AttendanceStatus.EXCUSED }
        val memCount = studentStates.count { it.hasMemorization }
        val revCount = studentStates.count { it.hasRevision }
        val percentage = if (total > 0) (recorded * 100) / total else 0

        val stats = DailyFollowUpStats(
            totalStudents = total,
            recordedStudents = recorded,
            presentCount = present,
            absentCount = absent,
            lateCount = late,
            excusedCount = excused,
            memorizationCount = memCount,
            revisionCount = revCount,
            completionPercentage = percentage
        )

        // 4. Apply search & filter
        val filtered = studentStates.filter { item ->
            val matchQuery = query.isBlank() ||
                    item.student.name.contains(query, ignoreCase = true) ||
                    item.student.studentNumber.contains(query, ignoreCase = true)

            val matchFilter = when (filter) {
                DailyFollowUpFilter.ALL -> true
                DailyFollowUpFilter.COMPLETED -> item.isRecorded || item.isDirty
                DailyFollowUpFilter.PENDING -> !item.isRecorded && !item.isDirty
                DailyFollowUpFilter.ABSENT -> item.attendanceStatus == AttendanceStatus.ABSENT && (item.isRecorded || item.isDirty)
            }

            matchQuery && matchFilter
        }

        val hasDirty = edits.values.any { it.isDirty }

        DailyFollowUpUiState(
            date = date,
            formattedArabicDate = formattedDate,
            section = section,
            studentsList = studentStates,
            filteredStudentsList = filtered,
            stats = stats,
            quranStudentsCount = quranStudents.size,
            schoolStudentsCount = schoolStudents.size,
            isLoading = false,
            isSaving = _isSaving.value,
            hasUnsavedChanges = hasDirty,
            message = _message.value,
            errorMessage = _errorMessage.value
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(30000),
        initialValue = DailyFollowUpUiState()
    )

    init {
        // Sync with EducationalSectionManager
        viewModelScope.launch {
            EducationalSectionManager.currentSection.collect { section ->
                _currentSection.value = section
            }
        }
    }

    fun selectSection(section: EducationalSection) {
        if (_currentSection.value != section) {
            _currentSection.value = section
            EducationalSectionManager.selectSection(section)
            _userEdits.value = emptyMap() // clear edits on section change
        }
    }

    fun setDate(dateStr: String) {
        if (_selectedDate.value != dateStr) {
            _selectedDate.value = dateStr
            _userEdits.value = emptyMap() // clear edits on date change
        }
    }

    fun goToPreviousDay() {
        try {
            val cal = Calendar.getInstance()
            val parsed = dateFormat.parse(_selectedDate.value)
            if (parsed != null) {
                cal.time = parsed
                cal.add(Calendar.DAY_OF_YEAR, -1)
                setDate(dateFormat.format(cal.time))
            }
        } catch (e: Exception) {
            // fallback
        }
    }

    fun goToNextDay() {
        try {
            val cal = Calendar.getInstance()
            val parsed = dateFormat.parse(_selectedDate.value)
            if (parsed != null) {
                cal.time = parsed
                cal.add(Calendar.DAY_OF_YEAR, 1)
                setDate(dateFormat.format(cal.time))
            }
        } catch (e: Exception) {
            // fallback
        }
    }

    fun goToToday() {
        setDate(dateFormat.format(Date()))
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: DailyFollowUpFilter) {
        _selectedFilter.value = filter
    }

    private fun getOrCreateEdit(studentId: String): StudentFollowUpItemState {
        val currentEdits = _userEdits.value
        return currentEdits[studentId]
            ?: uiState.value.studentsList.find { it.student.id == studentId }
            ?: StudentFollowUpItemState(
                student = Student(id = studentId, name = "")
            )
    }

    fun updateAttendanceStatus(studentId: String, status: AttendanceStatus) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            attendanceStatus = status,
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun updateAttendanceNote(studentId: String, note: String) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            attendanceNote = note,
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun toggleMemorization(studentId: String, enabled: Boolean) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            hasMemorization = enabled,
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun updateMemorization(
        studentId: String,
        surah: String,
        fromAyah: Int,
        toAyah: Int,
        score: Int
    ) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            hasMemorization = true,
            memorizationSurah = surah,
            memorizationFromAyah = fromAyah,
            memorizationToAyah = toAyah,
            memorizationScore = score.coerceIn(0, 100),
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun toggleRevision(studentId: String, enabled: Boolean) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            hasRevision = enabled,
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun updateRevision(
        studentId: String,
        surah: String,
        fromAyah: Int,
        toAyah: Int,
        score: Int
    ) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            hasRevision = true,
            revisionSurah = surah,
            revisionFromAyah = fromAyah,
            revisionToAyah = toAyah,
            revisionScore = score.coerceIn(0, 100),
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun updateSchoolParticipation(studentId: String, score: Int, level: String) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            participationScore = score,
            participationLevel = level,
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun updateQuickNote(studentId: String, note: String) {
        val current = getOrCreateEdit(studentId)
        val updated = current.copy(
            quickNote = note,
            isDirty = true
        )
        _userEdits.value = _userEdits.value + (studentId to updated)
    }

    fun markAllPresent() {
        val list = uiState.value.studentsList
        val map = _userEdits.value.toMutableMap()
        list.forEach { item ->
            val cur = map[item.student.id] ?: item
            map[item.student.id] = cur.copy(
                attendanceStatus = AttendanceStatus.PRESENT,
                isDirty = true
            )
        }
        _userEdits.value = map
        _message.value = "تم تحديد جميع الطلاب كحاضرين، اضغط 'حفظ المتابعة' للتأكيد."
    }

    fun discardUnsavedChanges() {
        _userEdits.value = emptyMap()
        _message.value = "تم إلغاء التعديلات غير المحفوظة."
    }

    fun clearMessages() {
        _message.value = null
        _errorMessage.value = null
    }

    /**
     * Save daily follow-up for a single student idempotently into existing systems.
     * Prevents duplicate entries by using deterministic IDs and update logic.
     */
    fun saveSingleStudent(studentId: String) {
        viewModelScope.launch {
            val item = uiState.value.studentsList.find { it.student.id == studentId } ?: return@launch
            _isSaving.value = true
            try {
                saveStudentData(item, _selectedDate.value, _currentSection.value)
                // Clear dirty from edits map
                val map = _userEdits.value.toMutableMap()
                map[studentId] = item.copy(isDirty = false, isRecorded = true)
                _userEdits.value = map
                _message.value = "تم حفظ متابعة ${item.student.name} بنجاح ✅"
            } catch (e: Exception) {
                _errorMessage.value = "خطأ أثناء الحفظ: ${e.localizedMessage ?: e.message}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    /**
     * Save daily follow-up for all students in section idempotently into existing systems.
     * Guaranteed no duplicates via deterministic IDs and update queries.
     */
    fun saveAllFollowUp() {
        viewModelScope.launch {
            val list = uiState.value.studentsList
            if (list.isEmpty()) return@launch

            _isSaving.value = true
            try {
                val date = _selectedDate.value
                val section = _currentSection.value

                // 1. Batch save attendance records
                val attendanceRecords = list.map { item ->
                    val detId = "${item.student.id}_$date"
                    AttendanceRecord(
                        id = if (item.existingAttendanceRecordId.isNotBlank()) item.existingAttendanceRecordId else detId,
                        attendanceId = detId,
                        studentId = item.student.id,
                        studentName = item.student.name,
                        classId = item.student.classId.ifBlank { if (section == EducationalSection.QURAN) "class_quran_rabiah" else "class_school_main" },
                        classRoomId = item.student.classRoom.ifBlank { if (section == EducationalSection.QURAN) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية" },
                        teacherId = currentTeacherId,
                        studentType = if (section == EducationalSection.QURAN) "quran" else "school",
                        date = date,
                        status = item.attendanceStatus,
                        note = item.quickNote.ifBlank { item.attendanceNote },
                        notes = item.quickNote.ifBlank { item.attendanceNote },
                        modifiedBy = currentTeacherId,
                        updatedAt = System.currentTimeMillis()
                    )
                }

                repository.saveAttendanceRecords(attendanceRecords)

                // 2. If Quran section, save memorization & revision records to Quran collection
                if (section == EducationalSection.QURAN) {
                    list.forEach { item ->
                        // Save Memorization if enabled
                        if (item.hasMemorization) {
                            val memId = if (item.existingMemorizationRecordId.isNotBlank()) {
                                item.existingMemorizationRecordId
                            } else {
                                "qrec_${item.student.id}_${date}_MEM"
                            }
                            val memRecord = QuranRecitationRecord(
                                id = memId,
                                studentId = item.student.id,
                                studentName = item.student.name,
                                classId = item.student.classId.ifBlank { "class_quran_rabiah" },
                                teacherId = currentTeacherId,
                                surah = item.memorizationSurah,
                                surahName = item.memorizationSurah,
                                fromAyah = item.memorizationFromAyah,
                                toAyah = item.memorizationToAyah,
                                type = RecitationType.NEW_MEMORIZATION,
                                date = date,
                                score = item.memorizationScore,
                                performanceLevel = PerformanceLevel.fromScore(item.memorizationScore),
                                notes = item.quickNote,
                                teacherNotes = item.quickNote,
                                updatedAt = System.currentTimeMillis()
                            )
                            repository.saveQuranRecitation(memRecord)
                        }

                        // Save Revision if enabled
                        if (item.hasRevision) {
                            val revId = if (item.existingRevisionRecordId.isNotBlank()) {
                                item.existingRevisionRecordId
                            } else {
                                "qrec_${item.student.id}_${date}_REV"
                            }
                            val revRecord = QuranRecitationRecord(
                                id = revId,
                                studentId = item.student.id,
                                studentName = item.student.name,
                                classId = item.student.classId.ifBlank { "class_quran_rabiah" },
                                teacherId = currentTeacherId,
                                surah = item.revisionSurah,
                                surahName = item.revisionSurah,
                                fromAyah = item.revisionFromAyah,
                                toAyah = item.revisionToAyah,
                                type = RecitationType.REVISION,
                                date = date,
                                score = item.revisionScore,
                                performanceLevel = PerformanceLevel.fromScore(item.revisionScore),
                                notes = item.quickNote,
                                teacherNotes = item.quickNote,
                                updatedAt = System.currentTimeMillis()
                            )
                            repository.saveQuranRecitation(revRecord)
                        }
                    }
                }

                // 3. Save quick student notes if present
                list.filter { it.quickNote.isNotBlank() }.forEach { item ->
                    try {
                        val note = StudentNote(
                            id = "note_${item.student.id}_$date",
                            studentId = item.student.id,
                            teacherId = currentTeacherId,
                            text = item.quickNote,
                            content = item.quickNote,
                            date = date,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        repository.addStudentNote(note)
                    } catch (e: Exception) {
                        // ignore note exception
                    }
                }

                // 4. Reset edits map
                _userEdits.value = emptyMap()
                _message.value = "تم حفظ المتابعة اليومية بنجاح لجميع الطلاب (${list.size} طالب) 🎯"
            } catch (e: Exception) {
                _errorMessage.value = "حدث خطأ أثناء حفظ البيانات: ${e.localizedMessage ?: e.message}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    private suspend fun saveStudentData(
        item: StudentFollowUpItemState,
        date: String,
        section: EducationalSection
    ) {
        // Attendance
        val detId = "${item.student.id}_$date"
        val record = AttendanceRecord(
            id = if (item.existingAttendanceRecordId.isNotBlank()) item.existingAttendanceRecordId else detId,
            attendanceId = detId,
            studentId = item.student.id,
            studentName = item.student.name,
            classId = item.student.classId.ifBlank { if (section == EducationalSection.QURAN) "class_quran_rabiah" else "class_school_main" },
            classRoomId = item.student.classRoom.ifBlank { if (section == EducationalSection.QURAN) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية" },
            teacherId = currentTeacherId,
            studentType = if (section == EducationalSection.QURAN) "quran" else "school",
            date = date,
            status = item.attendanceStatus,
            note = item.quickNote.ifBlank { item.attendanceNote },
            notes = item.quickNote.ifBlank { item.attendanceNote },
            modifiedBy = currentTeacherId,
            updatedAt = System.currentTimeMillis()
        )
        repository.saveAttendanceRecords(listOf(record))

        // Quran recitations if applicable
        if (section == EducationalSection.QURAN) {
            if (item.hasMemorization) {
                val memId = if (item.existingMemorizationRecordId.isNotBlank()) {
                    item.existingMemorizationRecordId
                } else {
                    "qrec_${item.student.id}_${date}_MEM"
                }
                val memRecord = QuranRecitationRecord(
                    id = memId,
                    studentId = item.student.id,
                    studentName = item.student.name,
                    classId = item.student.classId.ifBlank { "class_quran_rabiah" },
                    teacherId = currentTeacherId,
                    surah = item.memorizationSurah,
                    surahName = item.memorizationSurah,
                    fromAyah = item.memorizationFromAyah,
                    toAyah = item.memorizationToAyah,
                    type = RecitationType.NEW_MEMORIZATION,
                    date = date,
                    score = item.memorizationScore,
                    performanceLevel = PerformanceLevel.fromScore(item.memorizationScore),
                    notes = item.quickNote,
                    teacherNotes = item.quickNote,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveQuranRecitation(memRecord)
            }

            if (item.hasRevision) {
                val revId = if (item.existingRevisionRecordId.isNotBlank()) {
                    item.existingRevisionRecordId
                } else {
                    "qrec_${item.student.id}_${date}_REV"
                }
                val revRecord = QuranRecitationRecord(
                    id = revId,
                    studentId = item.student.id,
                    studentName = item.student.name,
                    classId = item.student.classId.ifBlank { "class_quran_rabiah" },
                    teacherId = currentTeacherId,
                    surah = item.revisionSurah,
                    surahName = item.revisionSurah,
                    fromAyah = item.revisionFromAyah,
                    toAyah = item.revisionToAyah,
                    type = RecitationType.REVISION,
                    date = date,
                    score = item.revisionScore,
                    performanceLevel = PerformanceLevel.fromScore(item.revisionScore),
                    notes = item.quickNote,
                    teacherNotes = item.quickNote,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveQuranRecitation(revRecord)
            }
        }

        // Note
        if (item.quickNote.isNotBlank()) {
            try {
                val note = StudentNote(
                    id = "note_${item.student.id}_$date",
                    studentId = item.student.id,
                    teacherId = currentTeacherId,
                    text = item.quickNote,
                    content = item.quickNote,
                    date = date,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                repository.addStudentNote(note)
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}
