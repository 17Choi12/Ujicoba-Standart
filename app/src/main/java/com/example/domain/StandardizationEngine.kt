package com.example.domain

import com.example.model.AccreditationGrade
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import kotlin.math.roundToInt

data class StandardizationBreakdown(
    val rawScore: Double,
    val standardizedScore: Double,
    val deltaScore: Double,
    val compositeIndex: Double,
    val predicate: String,
    val accreditationFactor: Double,
    val raporPendidikanIndex: Double,
    val raporPendidikanFactor: Double,
    val kkmCalculated: Double,
    val subjectFactor: Double,
    val kkmAdjustment: Double,
    val weightAccreditationNorm: Double,
    val weightRaporNorm: Double,
    val weightKkmNorm: Double,
    val explanation: String,
)

object StandardizationEngine {

    fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    fun round3(value: Double): Double = (value * 1000.0).roundToInt() / 1000.0

    /**
     * Indeks Rapor Pendidikan (0 - 100) berbasis 6 indikator prioritas Kemendikbudristek:
     * Literasi (25%), Numerasi (25%), Karakter (15%), Kualitas Pembelajaran (20%),
     * Iklim Keamanan (8%), Iklim Kebinekaan (7%).
     */
    fun calculateRaporPendidikanIndex(school: SchoolProfile): Double {
        val raw = 0.25 * school.literacyScore.coerceIn(0.0, 100.0) +
            0.25 * school.numeracyScore.coerceIn(0.0, 100.0) +
            0.15 * school.characterIndex.coerceIn(0.0, 100.0) +
            0.20 * school.learningQuality.coerceIn(0.0, 100.0) +
            0.08 * school.safetyClimate.coerceIn(0.0, 100.0) +
            0.07 * school.diversityClimate.coerceIn(0.0, 100.0)
        return round1(raw.coerceIn(0.0, 100.0))
    }

    /**
     * Memetakan Indeks Rapor Pendidikan (0..100) ke faktor pengali kalibrasi (0.80 .. 1.02).
     */
    fun calculateRaporPendidikanFactor(raporIndex: Double): Double {
        val norm = (raporIndex / 100.0).coerceIn(0.0, 1.0)
        return round3(0.80 + 0.22 * norm)
    }

    fun calculateAccreditationFactor(accreditationCode: String): Double =
        AccreditationGrade.fromRaw(accreditationCode).factor

    /**
     * KKM / KKTP Ideal berdasarkan 3 pilar:
     * Intake Siswa + Daya Dukung + Skor Kemudahan dari Kompleksitas Materi (100 - 0.45 * Kompleksitas).
     */
    fun calculateKkm(intake: Double, support: Double, complexity: Double): Double {
        val intakeClamped = intake.coerceIn(0.0, 100.0)
        val supportClamped = support.coerceIn(0.0, 100.0)
        val complexityClamped = complexity.coerceIn(0.0, 100.0)
        val complexityEase = 100.0 - 0.45 * complexityClamped
        val kkm = (intakeClamped + supportClamped + complexityEase) / 3.0
        return round1(kkm.coerceIn(0.0, 100.0))
    }

    /**
     * Faktor Konteks Mata Pelajaran:
     * Mengakomodasi kesiapan intake siswa (35%), dukungan sarana/guru (30%),
     * serta bobot tingkat kesulitan/kompleksitas materi (35%).
     */
    fun calculateSubjectFactor(intake: Double, support: Double, complexity: Double): Double {
        val intakeNorm = 0.85 + 0.18 * (intake.coerceIn(0.0, 100.0) / 100.0)
        val supportNorm = 0.85 + 0.15 * (support.coerceIn(0.0, 100.0) / 100.0)
        val complexityBonus = 0.90 + 0.14 * (complexity.coerceIn(0.0, 100.0) / 100.0)
        return round3(0.35 * intakeNorm + 0.30 * supportNorm + 0.35 * complexityBonus)
    }

    fun predicateForScore(score: Double): String = when {
        score >= 90.0 -> "Sangat Baik (A)"
        score >= 80.0 -> "Baik (B)"
        score >= 70.0 -> "Cukup (C)"
        else -> "Perlu Bimbingan (D)"
    }

    fun calculateStandardization(
        rawScore: Double,
        school: SchoolProfile,
        subject: SubjectConfig,
    ): StandardizationBreakdown {
        val safeRaw = round1(rawScore.coerceIn(0.0, 100.0))

        val akrFactor = calculateAccreditationFactor(school.accreditation)
        val irp = calculateRaporPendidikanIndex(school)
        val rpFactor = calculateRaporPendidikanFactor(irp)

        val kkm = calculateKkm(subject.intakeScore, subject.supportCapacity, subject.materialComplexity)
        val subjFactor = calculateSubjectFactor(
            subject.intakeScore,
            subject.supportCapacity,
            subject.materialComplexity
        )

        val wSum = (school.weightAccreditation + school.weightRaporPendidikan + school.weightKkmContext)
            .takeIf { it > 0.001 } ?: 1.0
        val wAkr = school.weightAccreditation / wSum
        val wRp = school.weightRaporPendidikan / wSum
        val wKkm = school.weightKkmContext / wSum

        val composite = round3(wAkr * akrFactor + wRp * rpFactor + wKkm * subjFactor)
        val kkmAdj = (safeRaw - kkm) * 0.08 * akrFactor
        val rawStandardized = (safeRaw * composite + kkmAdj).coerceIn(0.0, 100.0)
        val standardized = round1(rawStandardized)
        val delta = round1(standardized - safeRaw)
        val predicate = predicateForScore(standardized)

        val directionLabel = when {
            delta > 0.3 -> "dikalibrasi naik +${delta} poin karena mutu akreditasi, Rapor Pendidikan, atau bobot kompleksitas materi yang tinggi"
            delta < -0.3 -> "disesuaikan ${delta} poin untuk menetralkan potensi inflasi nilai terhadap standar akreditasi & Rapor Pendidikan"
            else -> "relatif setara dengan standar nasional (${if (delta >= 0) "+$delta" else "$delta"} poin)"
        }

        val explanation = "Nilai mentah $safeRaw pada mapel ${subject.subjectName} (KKM $kkm) di ${school.schoolName} " +
            "(Akreditasi ${school.accreditation}, IRP $irp) menghasilkan indeks kalibrasi $composite dan $directionLabel."

        return StandardizationBreakdown(
            rawScore = safeRaw,
            standardizedScore = standardized,
            deltaScore = delta,
            compositeIndex = composite,
            predicate = predicate,
            accreditationFactor = akrFactor,
            raporPendidikanIndex = irp,
            raporPendidikanFactor = rpFactor,
            kkmCalculated = kkm,
            subjectFactor = subjFactor,
            kkmAdjustment = round1(kkmAdj),
            weightAccreditationNorm = round3(wAkr),
            weightRaporNorm = round3(wRp),
            weightKkmNorm = round3(wKkm),
            explanation = explanation
        )
    }
}
