package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.StandardizationEngine
import com.example.model.AccreditationGrade
import com.example.model.EducationLevel
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RaporRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "Pengguna harus masuk dengan Google terlebih dahulu sebelum mengakses data."
        }
        return uid
    }

    fun observeSchools(userId: String): Flow<List<SchoolProfile>> = flow {
        require(userId.isNotBlank()) { "User ID kosong" }
        val path = "users/$userId/schools"
        emitAll(
            db.collection("users").document(userId).collection("schools")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SchoolProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubjects(userId: String): Flow<List<SubjectConfig>> = flow {
        require(userId.isNotBlank()) { "User ID kosong" }
        val path = "users/$userId/subjects"
        emitAll(
            db.collection("users").document(userId).collection("subjects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SubjectConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGrades(userId: String): Flow<List<GradeRecord>> = flow {
        require(userId.isNotBlank()) { "User ID kosong" }
        val path = "users/$userId/grades"
        emitAll(
            db.collection("users").document(userId).collection("grades")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GradeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSchool(school: SchoolProfile): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schools"
        return try {
            val uid = requireUserId()
            val name = school.schoolName.trim()
            val npsn = school.npsn.trim()
            require(name.length in 2..120) { "Nama sekolah harus 2–120 karakter." }
            require(npsn.length <= 20) { "NPSN maksimal 20 karakter." }

            val level = EducationLevel.fromRaw(school.educationLevel).code
            val accred = AccreditationGrade.fromRaw(school.accreditation).code

            val literacy = school.literacyScore.coerceIn(0.0, 100.0)
            val numeracy = school.numeracyScore.coerceIn(0.0, 100.0)
            val character = school.characterIndex.coerceIn(0.0, 100.0)
            val learning = school.learningQuality.coerceIn(0.0, 100.0)
            val safety = school.safetyClimate.coerceIn(0.0, 100.0)
            val diversity = school.diversityClimate.coerceIn(0.0, 100.0)
            val wAkr = school.weightAccreditation.coerceIn(0.0, 1.0)
            val wRp = school.weightRaporPendidikan.coerceIn(0.0, 1.0)
            val wKkm = school.weightKkmContext.coerceIn(0.0, 1.0)

            val colRef = db.collection("users").document(uid).collection("schools")
            if (school.id.isBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "schoolName" to name,
                    "npsn" to npsn,
                    "educationLevel" to level,
                    "accreditation" to accred,
                    "literacyScore" to literacy,
                    "numeracyScore" to numeracy,
                    "characterIndex" to character,
                    "learningQuality" to learning,
                    "safetyClimate" to safety,
                    "diversityClimate" to diversity,
                    "weightAccreditation" to wAkr,
                    "weightRaporPendidikan" to wRp,
                    "weightKkmContext" to wKkm,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = colRef.document(school.id)
                docPath = docRef.path
                val updates = mapOf(
                    "schoolName" to name,
                    "npsn" to npsn,
                    "educationLevel" to level,
                    "accreditation" to accred,
                    "literacyScore" to literacy,
                    "numeracyScore" to numeracy,
                    "characterIndex" to character,
                    "learningQuality" to learning,
                    "safetyClimate" to safety,
                    "diversityClimate" to diversity,
                    "weightAccreditation" to wAkr,
                    "weightRaporPendidikan" to wRp,
                    "weightKkmContext" to wKkm,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
                Result.success(school.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (school.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteSchool(schoolId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schools/$schoolId"
        return try {
            val uid = requireUserId()
            require(schoolId.isNotBlank()) { "ID sekolah kosong." }
            val userDoc = db.collection("users").document(uid)
            docPath = "users/$uid/schools/$schoolId"

            val relatedGrades = userDoc.collection("grades")
                .whereEqualTo("schoolId", schoolId)
                .get().await()
            val relatedSubjects = userDoc.collection("subjects")
                .whereEqualTo("schoolId", schoolId)
                .get().await()

            val batch = db.batch()
            relatedGrades.documents.forEach { batch.delete(it.reference) }
            relatedSubjects.documents.forEach { batch.delete(it.reference) }
            batch.delete(userDoc.collection("schools").document(schoolId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSubject(subject: SubjectConfig): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subjects"
        return try {
            val uid = requireUserId()
            require(subject.schoolId.isNotBlank()) { "Pilih sekolah terlebih dahulu." }
            val subjName = subject.subjectName.trim()
            val gradeLevel = subject.gradeLevel.trim()
            val semester = subject.semester.trim()
            require(subjName.length in 2..100) { "Nama mata pelajaran harus 2–100 karakter." }
            require(gradeLevel.length in 1..40) { "Tingkat kelas harus 1–40 karakter." }
            require(semester.length in 1..40) { "Semester harus 1–40 karakter." }

            val intake = subject.intakeScore.coerceIn(0.0, 100.0)
            val support = subject.supportCapacity.coerceIn(0.0, 100.0)
            val complexity = subject.materialComplexity.coerceIn(0.0, 100.0)
            val kkm = StandardizationEngine.calculateKkm(intake, support, complexity)

            val colRef = db.collection("users").document(uid).collection("subjects")
            if (subject.id.isBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "schoolId" to subject.schoolId,
                    "subjectName" to subjName,
                    "gradeLevel" to gradeLevel,
                    "semester" to semester,
                    "intakeScore" to intake,
                    "supportCapacity" to support,
                    "materialComplexity" to complexity,
                    "kkmCalculated" to kkm,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = colRef.document(subject.id)
                docPath = docRef.path
                val updates = mapOf(
                    "subjectName" to subjName,
                    "gradeLevel" to gradeLevel,
                    "semester" to semester,
                    "intakeScore" to intake,
                    "supportCapacity" to support,
                    "materialComplexity" to complexity,
                    "kkmCalculated" to kkm,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
                Result.success(subject.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (subject.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            require(subjectId.isNotBlank()) { "ID mapel kosong." }
            val userDoc = db.collection("users").document(uid)
            docPath = "users/$uid/subjects/$subjectId"

            val relatedGrades = userDoc.collection("grades")
                .whereEqualTo("subjectId", subjectId)
                .get().await()
            val batch = db.batch()
            relatedGrades.documents.forEach { batch.delete(it.reference) }
            batch.delete(userDoc.collection("subjects").document(subjectId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveGrade(grade: GradeRecord): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/grades"
        return try {
            val uid = requireUserId()
            require(grade.schoolId.isNotBlank()) { "Sekolah belum dipilih." }
            require(grade.subjectId.isNotBlank()) { "Mata pelajaran belum dipilih." }
            val studentName = grade.studentName.trim()
            val nisn = grade.nisn.trim()
            val className = grade.className.trim()
            require(studentName.length in 2..100) { "Nama siswa harus 2–100 karakter." }
            require(nisn.length <= 20) { "NISN maksimal 20 karakter." }
            require(className.length in 1..40) { "Kelas harus 1–40 karakter." }

            val cleanNotes = grade.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val colRef = db.collection("users").document(uid).collection("grades")

            if (grade.id.isBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("schoolId", grade.schoolId)
                    put("schoolName", grade.schoolName.trim().take(120))
                    put("subjectId", grade.subjectId)
                    put("subjectName", grade.subjectName.trim().take(100))
                    put("studentName", studentName)
                    put("nisn", nisn)
                    put("className", className)
                    put("rawScore", grade.rawScore.coerceIn(0.0, 100.0))
                    put("standardizedScore", grade.standardizedScore.coerceIn(0.0, 100.0))
                    put("compositeIndex", grade.compositeIndex.coerceIn(0.0, 2.0))
                    put("deltaScore", grade.deltaScore.coerceIn(-100.0, 100.0))
                    put("predicate", grade.predicate.trim().take(40))
                    put("accreditationSnapshot", AccreditationGrade.fromRaw(grade.accreditationSnapshot).code)
                    put("raporPendidikanIndexSnapshot", grade.raporPendidikanIndexSnapshot.coerceIn(0.0, 100.0))
                    put("kkmSnapshot", grade.kkmSnapshot.coerceIn(0.0, 100.0))
                    put("intakeSnapshot", grade.intakeSnapshot.coerceIn(0.0, 100.0))
                    put("supportSnapshot", grade.supportSnapshot.coerceIn(0.0, 100.0))
                    put("complexitySnapshot", grade.complexitySnapshot.coerceIn(0.0, 100.0))
                    if (cleanNotes != null) put("notes", cleanNotes)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = colRef.document(grade.id)
                docPath = docRef.path
                val updates = buildMap<String, Any> {
                    put("schoolName", grade.schoolName.trim().take(120))
                    put("subjectName", grade.subjectName.trim().take(100))
                    put("studentName", studentName)
                    put("nisn", nisn)
                    put("className", className)
                    put("rawScore", grade.rawScore.coerceIn(0.0, 100.0))
                    put("standardizedScore", grade.standardizedScore.coerceIn(0.0, 100.0))
                    put("compositeIndex", grade.compositeIndex.coerceIn(0.0, 2.0))
                    put("deltaScore", grade.deltaScore.coerceIn(-100.0, 100.0))
                    put("predicate", grade.predicate.trim().take(40))
                    put("accreditationSnapshot", AccreditationGrade.fromRaw(grade.accreditationSnapshot).code)
                    put("raporPendidikanIndexSnapshot", grade.raporPendidikanIndexSnapshot.coerceIn(0.0, 100.0))
                    put("kkmSnapshot", grade.kkmSnapshot.coerceIn(0.0, 100.0))
                    put("intakeSnapshot", grade.intakeSnapshot.coerceIn(0.0, 100.0))
                    put("supportSnapshot", grade.supportSnapshot.coerceIn(0.0, 100.0))
                    put("complexitySnapshot", grade.complexitySnapshot.coerceIn(0.0, 100.0))
                    if (cleanNotes != null) put("notes", cleanNotes)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
                Result.success(grade.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (grade.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteGrade(gradeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/grades/$gradeId"
        return try {
            val uid = requireUserId()
            require(gradeId.isNotBlank()) { "ID nilai kosong." }
            val docRef = db.collection("users").document(uid).collection("grades").document(gradeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createQuickSetupTemplate(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schools"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val schoolRef = userDoc.collection("schools").document()
            docPath = schoolRef.path
            val schoolPayload = mapOf(
                "userId" to uid,
                "schoolName" to "SMA Negeri 1 Nusantara",
                "npsn" to "20100101",
                "educationLevel" to "SMA",
                "accreditation" to "A",
                "literacyScore" to 86.5,
                "numeracyScore" to 83.0,
                "characterIndex" to 84.5,
                "learningQuality" to 85.0,
                "safetyClimate" to 89.0,
                "diversityClimate" to 84.0,
                "weightAccreditation" to 0.25,
                "weightRaporPendidikan" to 0.25,
                "weightKkmContext" to 0.50,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            schoolRef.set(schoolPayload).await()

            val mathRef = userDoc.collection("subjects").document()
            docPath = mathRef.path
            val mathKkm = StandardizationEngine.calculateKkm(78.0, 84.0, 72.0)
            mathRef.set(
                mapOf(
                    "userId" to uid,
                    "schoolId" to schoolRef.id,
                    "subjectName" to "Matematika Wajib",
                    "gradeLevel" to "Kelas XII",
                    "semester" to "Ganjil 2025/2026",
                    "intakeScore" to 78.0,
                    "supportCapacity" to 84.0,
                    "materialComplexity" to 72.0,
                    "kkmCalculated" to mathKkm,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val indoRef = userDoc.collection("subjects").document()
            docPath = indoRef.path
            val indoKkm = StandardizationEngine.calculateKkm(81.0, 85.0, 56.0)
            indoRef.set(
                mapOf(
                    "userId" to uid,
                    "schoolId" to schoolRef.id,
                    "subjectName" to "Bahasa Indonesia",
                    "gradeLevel" to "Kelas XII",
                    "semester" to "Ganjil 2025/2026",
                    "intakeScore" to 81.0,
                    "supportCapacity" to 85.0,
                    "materialComplexity" to 56.0,
                    "kkmCalculated" to indoKkm,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
