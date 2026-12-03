package com.example.presentation.honor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.FirestoreCertificateDataSource
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class CertificateFormState(
    val selectedStudent: Student? = null,
    val certificateType: CertificateType = CertificateType.QURAN_EXCELLENCE,
    val title: String = CertificateType.QURAN_EXCELLENCE.defaultTitle,
    val badgeTitle: String = CertificateType.QURAN_EXCELLENCE.defaultBadge,
    val appreciationText: String = CertificateType.QURAN_EXCELLENCE.defaultAppreciationText,
    val teacherName: String = "الأستاذ أمجد",
    val teacherTitle: String = "المعلم والمشرف التربوي",
    val issueDate: String = "",
    val frameTheme: CertificateFrameTheme = CertificateFrameTheme.ROYAL_GOLD,
    val rankOrScoreNote: String = "بتقدير ممتاز مع مرتبة الشرف",
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val errorMessage: String? = null
)

class CertificatesViewModel(
    private val repository: AppRepository,
    private val certificateDataSource: FirestoreCertificateDataSource
) : ViewModel() {

    private val _formState = MutableStateFlow(CertificateFormState())
    val formState: StateFlow<CertificateFormState> = _formState.asStateFlow()

    private val _searchStudentQuery = MutableStateFlow("")
    val searchStudentQuery: StateFlow<String> = _searchStudentQuery.asStateFlow()

    val students: StateFlow<List<Student>> = repository.getStudents()
        .map { list -> list.distinctBy { it.name.trim() }.filter { it.status == StudentStatus.ACTIVE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val issuedCertificates: StateFlow<List<StudentCertificate>> = certificateDataSource.getAllCertificates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        val hijriDateStr = try {
            val sdf = SimpleDateFormat("yyyy/MM/dd", Locale("ar"))
            "1447/1448 هـ - ${sdf.format(Date())}"
        } catch (e: Exception) {
            "1447/1448 هـ"
        }
        _formState.update { it.copy(issueDate = hijriDateStr) }
    }

    fun preselectStudentById(studentId: String?) {
        if (studentId.isNullOrBlank()) return
        viewModelScope.launch {
            students.collectLatest { list ->
                val matching = list.firstOrNull { it.id == studentId }
                if (matching != null) {
                    selectStudent(matching)
                }
            }
        }
    }

    fun selectStudent(student: Student) {
        val defaultType = if (student.isQuranStudent) {
            CertificateType.QURAN_EXCELLENCE
        } else {
            CertificateType.ACADEMIC_EXCELLENCE
        }

        val rankNote = if (student.averageScore >= 95.0) {
            "بتقدير ممتاز مع مرتبة الشرف (${student.averageScore}%)"
        } else {
            "بتقدير ممتاز (${student.averageScore}%)"
        }

        _formState.update { current ->
            current.copy(
                selectedStudent = student,
                certificateType = defaultType,
                title = defaultType.defaultTitle,
                badgeTitle = defaultType.defaultBadge,
                appreciationText = generateAppreciationText(student, defaultType),
                rankOrScoreNote = rankNote,
                teacherTitle = if (student.isQuranStudent) "معلم ومربي حلقة التحفيظ" else "معلم الصف والمشرف التربوي"
            )
        }
    }

    fun selectCertificateType(type: CertificateType) {
        val currentStudent = _formState.value.selectedStudent
        _formState.update { current ->
            current.copy(
                certificateType = type,
                title = type.defaultTitle,
                badgeTitle = type.defaultBadge,
                appreciationText = currentStudent?.let { generateAppreciationText(it, type) } ?: type.defaultAppreciationText
            )
        }
    }

    fun selectFrameTheme(theme: CertificateFrameTheme) {
        _formState.update { it.copy(frameTheme = theme) }
    }

    fun updateTitle(newTitle: String) {
        _formState.update { it.copy(title = newTitle) }
    }

    fun updateBadgeTitle(newBadge: String) {
        _formState.update { it.copy(badgeTitle = newBadge) }
    }

    fun updateAppreciationText(newText: String) {
        _formState.update { it.copy(appreciationText = newText) }
    }

    fun updateTeacherName(newName: String) {
        _formState.update { it.copy(teacherName = newName) }
    }

    fun updateTeacherTitle(newTitle: String) {
        _formState.update { it.copy(teacherTitle = newTitle) }
    }

    fun updateIssueDate(newDate: String) {
        _formState.update { it.copy(issueDate = newDate) }
    }

    fun updateRankOrScoreNote(newNote: String) {
        _formState.update { it.copy(rankOrScoreNote = newNote) }
    }

    fun setSearchStudentQuery(query: String) {
        _searchStudentQuery.value = query
    }

    fun saveCertificate(onSuccess: (String) -> Unit) {
        val state = _formState.value
        val student = state.selectedStudent
        if (student == null) {
            _formState.update { it.copy(errorMessage = "يرجى اختيار الطالب أولاً") }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val cert = StudentCertificate(
                    studentId = student.id,
                    studentName = student.name,
                    studentNumber = student.studentNumber,
                    sectionName = student.sectionDisplayName,
                    certificateType = state.certificateType,
                    title = state.title.ifBlank { state.certificateType.defaultTitle },
                    badgeTitle = state.badgeTitle.ifBlank { state.certificateType.defaultBadge },
                    appreciationText = state.appreciationText.ifBlank { state.certificateType.defaultAppreciationText },
                    issueDate = state.issueDate,
                    teacherName = state.teacherName.ifBlank { "الأستاذ أمجد" },
                    teacherTitle = state.teacherTitle,
                    frameTheme = state.frameTheme,
                    rankOrScoreNote = state.rankOrScoreNote,
                    createdAt = System.currentTimeMillis()
                )

                val id = certificateDataSource.saveCertificate(cert)
                _formState.update { it.copy(isSaving = false, saveSuccess = true) }
                onSuccess(id)
            } catch (e: Exception) {
                _formState.update { it.copy(isSaving = false, errorMessage = "حدث خطأ أثناء حفظ الشهادة: ${e.message}") }
            }
        }
    }

    fun deleteCertificate(certificateId: String) {
        viewModelScope.launch {
            certificateDataSource.deleteCertificate(certificateId)
        }
    }

    fun resetSaveSuccess() {
        _formState.update { it.copy(saveSuccess = false, errorMessage = null) }
    }

    private fun generateAppreciationText(student: Student, type: CertificateType): String {
        return when (type) {
            CertificateType.QURAN_EXCELLENCE ->
                "يسر حلقة ربيعة بن كعب الأسلمي لتحفيظ القرآن الكريم أن تمنح هذه الشهادة المباركة للطالب المتميز (${student.name}) تقديراً لجهوده الطيبة وعلو همته في حفظ ومراجعة كتاب الله وإتقان التلاوة والتجويد، سائلين الله له التوفيق والسداد."
            CertificateType.ACADEMIC_EXCELLENCE ->
                "تتقدم إدارة المدرسة والمعلم بخالص التقدير والاعتزاز للطالب المتفوق (${student.name}) على تميزه الدراسي الباهر وحصوله على أعلى المراتب في الاختبارات والواجبات المدرسية، متمنين له مستقبلاً زاهراً حافلاً بالعلم والإنجاز."
            CertificateType.PERFECT_ATTENDANCE ->
                "تمنح هذه الشهادة للطالب (${student.name}) نظير التزامه النموذجي ومواظبته التامة وحضوره اليومي المنتظم دون أي غياب، وتمتعه بروح المسؤولية العالية التي تجعله قدوة حسنة لزملائه."
            CertificateType.MORAL_EXCELLENCE ->
                "وسام شكر وتقدير للطالب (${student.name}) تقديراً لأخلاقه الفاضلة وسلوكه المثالي وتعامله الراقي مع زملائه ومعلميه، وتجسيده للقيم الإسلامية النبيلة وحرصه على التعاون والخير."
            CertificateType.CUSTOM ->
                "شهادة شكر وتقدير للطالب (${student.name}) تقديراً للمشاركة الفعالة والاجتهاد المستمر والحرص الدائم على التميز وبذل أقصى درجات العطاء والهمة العالية في مختلف الأنشطة التعليمية."
        }
    }

    fun getShareableCertificateText(cert: StudentCertificate): String {
        return """
            📜 *${cert.title}*
            ━━━━━━━━━━━━━━━━━━━━━
            🏅 *${cert.badgeTitle}*
            
            تُمنح هذه الشهادة بكل فخر واعتزاز إلى:
            👤 *الطالب: ${cert.studentName}* (${cert.studentNumber})
            🏫 *القسم: ${cert.sectionName}*
            📊 *التقدير: ${cert.rankOrScoreNote}*
            
            📝 *نص التكريم:*
            "${cert.appreciationText}"
            
            📅 *التاريخ:* ${cert.issueDate}
            ✍️ *المعلم:* ${cert.teacherName} (${cert.teacherTitle})
            ━━━━━━━━━━━━━━━━━━━━━
            🎓 نظام الأستاذ أمجد التعليمي
        """.trimIndent()
    }
}
