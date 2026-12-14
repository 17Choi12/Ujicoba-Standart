package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RaporRepository
import com.example.domain.StandardizationBreakdown
import com.example.domain.StandardizationEngine
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class RaporViewModel(
    private val repository: RaporRepository,
    val currentUserId: String,
) : ViewModel() {

    val schoolsState: StateFlow<UiState<List<SchoolProfile>>> =
        repository.observeSchools(currentUserId)
            .map<List<SchoolProfile>, UiState<List<SchoolProfile>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing schools", fsError)
                emit(UiState.Error(fsError.localizedMessage ?: "Gagal memuat data sekolah"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val subjectsState: StateFlow<UiState<List<SubjectConfig>>> =
        repository.observeSubjects(currentUserId)
            .map<List<SubjectConfig>, UiState<List<SubjectConfig>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing subjects", fsError)
                emit(UiState.Error(fsError.localizedMessage ?: "Gagal memuat parameter mapel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val gradesState: StateFlow<UiState<List<GradeRecord>>> =
        repository.observeGrades(currentUserId)
            .map<List<GradeRecord>, UiState<List<GradeRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing grades", fsError)
                emit(UiState.Error(fsError.localizedMessage ?: "Gagal memuat daftar nilai"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _selectedSchoolId = MutableStateFlow<String?>(null)
    val selectedSchoolId: StateFlow<String?> = _selectedSchoolId.asStateFlow()

    private val _selectedSubjectId = MutableStateFlow<String?>(null)
    val selectedSubjectId: StateFlow<String?> = _selectedSubjectId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    fun selectSchool(schoolId: String?) {
        _selectedSchoolId.value = schoolId
        _selectedSubjectId.value = null
    }

    fun selectSubject(subjectId: String?) {
        _selectedSubjectId.value = subjectId
    }

    fun saveSchool(school: SchoolProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveSchool(school)
            _isBusy.value = false
            result.onSuccess { newId ->
                _selectedSchoolId.value = newId
                _snackbarMessage.tryEmit(
                    if (school.id.isBlank()) "Profil sekolah berhasil disimpan"
                    else "Profil sekolah diperbarui"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal menyimpan profil sekolah")
            }
        }
    }

    fun deleteSchool(schoolId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteSchool(schoolId)
            _isBusy.value = false
            result.onSuccess {
                if (_selectedSchoolId.value == schoolId) {
                    _selectedSchoolId.value = null
                    _selectedSubjectId.value = null
                }
                _snackbarMessage.tryEmit("Sekolah beserta mapel & nilai terkait dihapus")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal menghapus sekolah")
            }
        }
    }

    fun saveSubject(subject: SubjectConfig, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveSubject(subject)
            _isBusy.value = false
            result.onSuccess { newId ->
                _selectedSubjectId.value = newId
                _snackbarMessage.tryEmit(
                    if (subject.id.isBlank()) "Parameter mata pelajaran disimpan"
                    else "Parameter mata pelajaran diperbarui"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal menyimpan mata pelajaran")
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteSubject(subjectId)
            _isBusy.value = false
            result.onSuccess {
                if (_selectedSubjectId.value == subjectId) {
                    _selectedSubjectId.value = null
                }
                _snackbarMessage.tryEmit("Mata pelajaran dihapus")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal menghapus mata pelajaran")
            }
        }
    }

    fun saveStandardizedGrade(
        school: SchoolProfile,
        subject: SubjectConfig,
        studentName: String,
        nisn: String,
        className: String,
        rawScore: Double,
        notes: String?,
        breakdown: StandardizationBreakdown,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val record = GradeRecord(
                userId = currentUserId,
                schoolId = school.id,
                schoolName = school.schoolName,
                subjectId = subject.id,
                subjectName = subject.subjectName,
                studentName = studentName.trim(),
                nisn = nisn.trim(),
                className = className.trim(),
                rawScore = breakdown.rawScore,
                standardizedScore = breakdown.standardizedScore,
                compositeIndex = breakdown.compositeIndex,
                deltaScore = breakdown.deltaScore,
                predicate = breakdown.predicate,
                accreditationSnapshot = school.accreditation,
                raporPendidikanIndexSnapshot = breakdown.raporPendidikanIndex,
                kkmSnapshot = breakdown.kkmCalculated,
                intakeSnapshot = subject.intakeScore,
                supportSnapshot = subject.supportCapacity,
                complexitySnapshot = subject.materialComplexity,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            )
            val result = repository.saveGrade(record)
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit(
                    "Nilai ${record.studentName} terstandarisasi (${breakdown.standardizedScore}) disimpan"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal menyimpan nilai raport")
            }
        }
    }

    fun deleteGrade(gradeId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteGrade(gradeId)
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit("Data nilai raport dihapus")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal menghapus data nilai")
            }
        }
    }

    fun createQuickSetupTemplate() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createQuickSetupTemplate()
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit("Templat SMA Negeri 1 Nusantara & 2 mapel siap digunakan")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Gagal membuat templat awal")
            }
        }
    }

    fun computeBreakdown(
        rawScore: Double,
        school: SchoolProfile,
        subject: SubjectConfig,
    ): StandardizationBreakdown =
        StandardizationEngine.calculateStandardization(rawScore, school, subject)

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "RaporViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
