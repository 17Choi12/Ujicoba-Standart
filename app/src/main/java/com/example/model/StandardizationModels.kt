package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EducationLevel(val code: String, val label: String) {
    SD("SD", "SD / MI"),
    SMP("SMP", "SMP / MTs"),
    SMA("SMA", "SMA / MA"),
    SMK("SMK", "SMK / MAK");

    companion object {
        fun fromRaw(raw: String): EducationLevel =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: SMA
    }
}

enum class AccreditationGrade(val code: String, val label: String, val factor: Double) {
    A("A", "Akreditasi A (Unggul)", 1.00),
    B("B", "Akreditasi B (Baik)", 0.94),
    C("C", "Akreditasi C (Cukup)", 0.88),
    TT("TT", "Belum Terakreditasi", 0.82);

    companion object {
        fun fromRaw(raw: String): AccreditationGrade =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: B
    }
}

@Keep
@IgnoreExtraProperties
data class SchoolProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schoolName: String = "",
    val npsn: String = "",
    val educationLevel: String = "SMA",
    val accreditation: String = "A",
    val literacyScore: Double = 80.0,
    val numeracyScore: Double = 78.0,
    val characterIndex: Double = 80.0,
    val learningQuality: Double = 82.0,
    val safetyClimate: Double = 85.0,
    val diversityClimate: Double = 82.0,
    val weightAccreditation: Double = 0.25,
    val weightRaporPendidikan: Double = 0.25,
    val weightKkmContext: Double = 0.50,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubjectConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schoolId: String = "",
    val subjectName: String = "",
    val gradeLevel: String = "Kelas XII",
    val semester: String = "Ganjil 2025/2026",
    val intakeScore: Double = 76.0,
    val supportCapacity: Double = 80.0,
    val materialComplexity: Double = 65.0,
    val kkmCalculated: Double = 75.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GradeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val studentName: String = "",
    val nisn: String = "",
    val className: String = "",
    val rawScore: Double = 0.0,
    val standardizedScore: Double = 0.0,
    val compositeIndex: Double = 1.0,
    val deltaScore: Double = 0.0,
    val predicate: String = "",
    val accreditationSnapshot: String = "A",
    val raporPendidikanIndexSnapshot: Double = 0.0,
    val kkmSnapshot: Double = 75.0,
    val intakeSnapshot: Double = 75.0,
    val supportSnapshot: Double = 75.0,
    val complexitySnapshot: Double = 60.0,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
