package com.example.presentation.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val title: String) {
    TODAY("اليوم"),
    THIS_WEEK("هذا الأسبوع"),
    THIS_MONTH("هذا الشهر"),
    SEMESTER("الفصل الدراسي")
}

data class StudentAttendanceStat(
    val student: Student,
    val totalDays: Int,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val excusedCount: Int,
    val attendanceRate: Float
)

data class ClassAttendanceReport(
    val totalRecords: Int = 0,
    val totalDaysRecorded: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val excusedCount: Int = 0,
    val attendanceRate: Float = 0f,
    val absenceRate: Float = 0f,
    val topAttendees: List<StudentAttendanceStat> = emptyList(),
    val highAbsenteeism: List<StudentAttendanceStat> = emptyList(),
    val allStudentStats: List<StudentAttendanceStat> = emptyList()
)

enum class ReportType(val title: String) {
    CLASS_REPORT("تقرير حضور الفصل"),
    STUDENT_REPORT("تقرير حضور طالب محدد")
}

data class StudentDetailedReport(
    val student: Student? = null,
    val totalDays: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val excusedCount: Int = 0,
    val attendanceRate: Float = 0f,
    val records: List<AttendanceRecord> = emptyList()
)

class AttendanceReportsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val teacherId = auth.currentUser?.uid ?: ""

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .map { list ->
            list.filter {
                val tid = auth.currentUser?.uid ?: teacherId
                tid.isEmpty() || it.teacherId.isEmpty() || it.teacherId == "amjad_teacher_default" || it.teacherId == tid
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<Student>> = combine(
        repository.getStudents(),
        com.example.domain.section.EducationalSectionManager.currentSection
    ) { list, section ->
        when (section) {
            com.example.domain.section.EducationalSection.QURAN -> list.filter { it.isQuranStudent }
            com.example.domain.section.EducationalSection.SCHOOL -> list.filter { it.isSchoolStudent }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedReportType = MutableStateFlow(ReportType.CLASS_REPORT)
    val selectedReportType = _selectedReportType.asStateFlow()

    private val _selectedClassId = MutableStateFlow<String?>(null)
    val selectedClassId = _selectedClassId.asStateFlow()

    private val _selectedStudentId = MutableStateFlow<String?>(null)
    val selectedStudentId = _selectedStudentId.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(ReportPeriod.THIS_MONTH)
    val selectedPeriod = _selectedPeriod.asStateFlow()

    private val _report = MutableStateFlow(ClassAttendanceReport())
    val report = _report.asStateFlow()

    private val _studentReport = MutableStateFlow(StudentDetailedReport())
    val studentReport = _studentReport.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            classes.collect { clsList ->
                if (clsList.isNotEmpty() && _selectedClassId.value == null) {
                    selectClass(clsList.first().id)
                }
            }
        }
    }

    fun selectReportType(type: ReportType) {
        _selectedReportType.value = type
        generateReport()
    }

    fun selectClass(classId: String) {
        _selectedClassId.value = classId
        // Automatically select first student in this class if student report mode
        viewModelScope.launch {
            val classStudents = students.value.filter { it.classId == classId || it.classRoom == classId }
            if (classStudents.isNotEmpty() && (_selectedStudentId.value == null || classStudents.none { it.id == _selectedStudentId.value })) {
                _selectedStudentId.value = classStudents.first().id
            }
            generateReport()
        }
    }

    fun selectStudent(studentId: String) {
        _selectedStudentId.value = studentId
        generateReport()
    }

    fun selectPeriod(period: ReportPeriod) {
        _selectedPeriod.value = period
        generateReport()
    }

    fun generateReport() {
        val classId = _selectedClassId.value ?: return
        _isLoading.value = true

        viewModelScope.launch {
            try {
                combine(
                    repository.getStudents(),
                    repository.getAttendanceByClass(classId)
                ) { allStudents, classRecords ->
                    val classStudents = allStudents.filter { it.classId == classId || it.classRoom == classId }
                    val filteredRecords = filterRecordsByPeriod(classRecords, _selectedPeriod.value)
                    
                    val classReport = calculateReport(classStudents, filteredRecords)
                    
                    val currentStudentId = _selectedStudentId.value ?: classStudents.firstOrNull()?.id
                    val std = allStudents.find { it.id == currentStudentId }
                    val stdRecords = filteredRecords.filter { it.studentId == currentStudentId }.sortedByDescending { it.date }
                    val stdTotal = stdRecords.size
                    val stdPresent = stdRecords.count { it.status == AttendanceStatus.PRESENT }
                    val stdAbsent = stdRecords.count { it.status == AttendanceStatus.ABSENT }
                    val stdLate = stdRecords.count { it.status == AttendanceStatus.LATE }
                    val stdExcused = stdRecords.count { it.status == AttendanceStatus.EXCUSED }
                    val stdRate = if (stdTotal > 0) (stdPresent.toFloat() / stdTotal) * 100f else 0f

                    val detailedStudentReport = StudentDetailedReport(
                        student = std,
                        totalDays = stdTotal,
                        presentCount = stdPresent,
                        absentCount = stdAbsent,
                        lateCount = stdLate,
                        excusedCount = stdExcused,
                        attendanceRate = stdRate,
                        records = stdRecords
                    )

                    Pair(classReport, detailedStudentReport)
                }.collect { (calcReport, calcStudentReport) ->
                    _report.value = calcReport
                    _studentReport.value = calcStudentReport
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
            }
        }
    }

    private fun filterRecordsByPeriod(records: List<AttendanceRecord>, period: ReportPeriod): List<AttendanceRecord> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val now = Calendar.getInstance()

        return records.filter { record ->
            try {
                val recordDate = sdf.parse(record.date) ?: return@filter false
                val cal = Calendar.getInstance().apply { time = recordDate }

                when (period) {
                    ReportPeriod.TODAY -> {
                        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                                cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
                    }
                    ReportPeriod.THIS_WEEK -> {
                        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                                cal.get(Calendar.WEEK_OF_YEAR) == now.get(Calendar.WEEK_OF_YEAR)
                    }
                    ReportPeriod.THIS_MONTH -> {
                        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                                cal.get(Calendar.MONTH) == now.get(Calendar.MONTH)
                    }
                    ReportPeriod.SEMESTER -> true
                }
            } catch (e: Exception) {
                false
            }
        }
    }

    private fun calculateReport(
        students: List<Student>,
        records: List<AttendanceRecord>
    ): ClassAttendanceReport {
        if (students.isEmpty() || records.isEmpty()) {
            val emptyStats = students.map {
                StudentAttendanceStat(
                    student = it,
                    totalDays = 0,
                    presentCount = 0,
                    absentCount = 0,
                    lateCount = 0,
                    excusedCount = 0,
                    attendanceRate = 0f
                )
            }
            return ClassAttendanceReport(allStudentStats = emptyStats)
        }

        val totalRecords = records.size
        val presentCount = records.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = records.count { it.status == AttendanceStatus.ABSENT }
        val lateCount = records.count { it.status == AttendanceStatus.LATE }
        val excusedCount = records.count { it.status == AttendanceStatus.EXCUSED }
        val totalDaysRecorded = records.map { it.date }.distinct().size

        val attendanceRate = if (totalRecords > 0) (presentCount.toFloat() / totalRecords) * 100f else 0f
        val absenceRate = if (totalRecords > 0) (absentCount.toFloat() / totalRecords) * 100f else 0f

        val studentStats = students.map { student ->
            val stdRecords = records.filter { it.studentId == student.id }
            val stdTotal = stdRecords.size
            val stdPresent = stdRecords.count { it.status == AttendanceStatus.PRESENT }
            val stdAbsent = stdRecords.count { it.status == AttendanceStatus.ABSENT }
            val stdLate = stdRecords.count { it.status == AttendanceStatus.LATE }
            val stdExcused = stdRecords.count { it.status == AttendanceStatus.EXCUSED }
            val stdRate = if (stdTotal > 0) (stdPresent.toFloat() / stdTotal) * 100f else 0f

            StudentAttendanceStat(
                student = student,
                totalDays = stdTotal,
                presentCount = stdPresent,
                absentCount = stdAbsent,
                lateCount = stdLate,
                excusedCount = stdExcused,
                attendanceRate = stdRate
            )
        }

        val topAttendees = studentStats
            .filter { it.totalDays > 0 }
            .sortedWith(compareByDescending<StudentAttendanceStat> { it.attendanceRate }.thenByDescending { it.presentCount })
            .take(5)

        val highAbsenteeism = studentStats
            .filter { it.absentCount > 0 || (it.totalDays > 0 && it.attendanceRate < 75f) }
            .sortedByDescending { it.absentCount }

        return ClassAttendanceReport(
            totalRecords = totalRecords,
            totalDaysRecorded = totalDaysRecorded,
            presentCount = presentCount,
            absentCount = absentCount,
            lateCount = lateCount,
            excusedCount = excusedCount,
            attendanceRate = attendanceRate,
            absenceRate = absenceRate,
            topAttendees = topAttendees,
            highAbsenteeism = highAbsenteeism,
            allStudentStats = studentStats.sortedByDescending { it.attendanceRate }
        )
    }
}
