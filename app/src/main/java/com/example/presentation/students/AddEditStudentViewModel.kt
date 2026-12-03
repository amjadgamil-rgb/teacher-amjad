package com.example.presentation.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.model.StudentStatus
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AddEditStudentViewModel(private val repository: AppRepository) : ViewModel() {
    
    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var currentDocId: String? = null

    val name = MutableStateFlow("")
    val studentNumber = MutableStateFlow("")
    val email = MutableStateFlow("")
    val phone = MutableStateFlow("")
    val selectedClassId = MutableStateFlow("")
    val selectedClassName = MutableStateFlow("")
    val selectedGrade = MutableStateFlow("")
    val studentType: MutableStateFlow<String> = MutableStateFlow(com.example.domain.section.EducationalSectionManager.currentSection.value.id)

    val availableClasses: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun loadStudent(id: String?) {
        if (id == null) {
            _isEditing.value = false
            currentDocId = null
            studentType.value = com.example.domain.section.EducationalSectionManager.currentSection.value.id
            return
        }
        _isEditing.value = true
        currentDocId = id
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val student = repository.getStudentById(id).firstOrNull()
                student?.let {
                    name.value = it.name
                    studentNumber.value = it.studentNumber.ifBlank { it.id }
                    email.value = it.email
                    phone.value = it.phone
                    selectedClassId.value = it.classId
                    selectedClassName.value = it.classRoom
                    selectedGrade.value = it.grade
                    studentType.value = it.studentType.ifBlank { "school" }
                }
            } catch (e: Exception) {
                _error.value = "فشل في تحميل بيانات الطالب"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onClassSelected(classRoom: ClassRoom) {
        selectedClassId.value = classRoom.id
        selectedClassName.value = classRoom.name
        selectedGrade.value = classRoom.grade
    }

    fun saveStudent(onComplete: () -> Unit) {
        val trimmedName = name.value.trim()
        val trimmedNumber = studentNumber.value.trim()
        val trimmedEmail = email.value.trim()
        val trimmedPhone = phone.value.trim()

        if (trimmedName.isBlank()) {
            _error.value = "يرجى إدخال اسم الطالب"
            return
        }

        val finalClassId = selectedClassId.value.ifBlank {
            availableClasses.value.firstOrNull()?.id ?: ""
        }
        val finalClassName = selectedClassName.value.ifBlank {
            availableClasses.value.firstOrNull { it.id == finalClassId }?.name ?: selectedGrade.value
        }
        val finalGrade = selectedGrade.value.ifBlank {
            availableClasses.value.firstOrNull { it.id == finalClassId }?.grade ?: ""
        }
        
        val finalStudentType = studentType.value.ifBlank { com.example.domain.section.EducationalSectionManager.currentSection.value.id }
        
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (_isEditing.value && currentDocId != null) {
                    val existing = repository.getStudentById(currentDocId!!).firstOrNull()
                    val finalStudent = existing?.copy(
                        name = trimmedName,
                        email = trimmedEmail,
                        phone = trimmedPhone,
                        studentNumber = trimmedNumber,
                        classId = finalClassId,
                        classRoom = finalClassName,
                        grade = finalGrade,
                        studentType = finalStudentType
                    ) ?: Student(
                        id = currentDocId!!,
                        name = trimmedName,
                        grade = finalGrade,
                        classRoom = finalClassName,
                        classId = finalClassId,
                        phone = trimmedPhone,
                        email = trimmedEmail,
                        studentNumber = trimmedNumber,
                        studentType = finalStudentType
                    )
                    repository.updateStudent(finalStudent)
                } else {
                    val student = Student(
                        name = trimmedName,
                        grade = finalGrade,
                        classRoom = finalClassName,
                        classId = finalClassId,
                        phone = trimmedPhone,
                        email = trimmedEmail,
                        studentNumber = trimmedNumber,
                        averageScore = 0.0,
                        status = StudentStatus.ACTIVE,
                        studentType = finalStudentType
                    )
                    repository.addStudent(student)
                }
                onComplete()
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء الحفظ"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}

