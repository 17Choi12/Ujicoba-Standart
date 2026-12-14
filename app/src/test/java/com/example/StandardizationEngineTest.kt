package com.example

import com.example.domain.StandardizationEngine
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardizationEngineTest {

    @Test
    fun kkm_calculation_integrates_intake_support_and_complexity() {
        val kkmEasy = StandardizationEngine.calculateKkm(
            intake = 80.0,
            support = 84.0,
            complexity = 20.0
        )
        val kkmHard = StandardizationEngine.calculateKkm(
            intake = 80.0,
            support = 84.0,
            complexity = 80.0
        )
        assertTrue(kkmEasy > kkmHard)
        assertTrue(kkmHard in 65.0..80.0)
    }

    @Test
    fun accredited_a_high_rapor_pendidikan_preserves_high_score_better_than_accredited_c() {
        val schoolA = SchoolProfile(
            id = "sA",
            schoolName = "SMA Unggul",
            accreditation = "A",
            literacyScore = 88.0,
            numeracyScore = 85.0,
            characterIndex = 86.0,
            learningQuality = 86.0,
            safetyClimate = 90.0,
            diversityClimate = 85.0
        )
        val schoolC = SchoolProfile(
            id = "sC",
            schoolName = "SMA Cukup",
            accreditation = "C",
            literacyScore = 58.0,
            numeracyScore = 54.0,
            characterIndex = 60.0,
            learningQuality = 56.0,
            safetyClimate = 64.0,
            diversityClimate = 60.0
        )
        val subjectHard = SubjectConfig(
            id = "sub1",
            schoolId = "sA",
            subjectName = "Matematika",
            intakeScore = 80.0,
            supportCapacity = 84.0,
            materialComplexity = 75.0
        )
        val subjectEasy = SubjectConfig(
            id = "sub2",
            schoolId = "sC",
            subjectName = "Matematika",
            intakeScore = 62.0,
            supportCapacity = 60.0,
            materialComplexity = 35.0
        )

        val resA = StandardizationEngine.calculateStandardization(88.0, schoolA, subjectHard)
        val resC = StandardizationEngine.calculateStandardization(88.0, schoolC, subjectEasy)

        assertTrue(resA.standardizedScore > resC.standardizedScore)
        assertEquals(1.0, resA.accreditationFactor, 0.001)
        assertEquals(0.88, resC.accreditationFactor, 0.001)
    }

    @Test
    fun standardized_score_is_clamped_within_0_to_100() {
        val schoolA = SchoolProfile(
            id = "sA",
            schoolName = "SMA Prima",
            accreditation = "A",
            literacyScore = 100.0,
            numeracyScore = 100.0,
            characterIndex = 100.0,
            learningQuality = 100.0,
            safetyClimate = 100.0,
            diversityClimate = 100.0
        )
        val subject = SubjectConfig(
            id = "sub1",
            schoolId = "sA",
            subjectName = "Fisika",
            intakeScore = 95.0,
            supportCapacity = 95.0,
            materialComplexity = 95.0
        )
        val resMax = StandardizationEngine.calculateStandardization(100.0, schoolA, subject)
        val resMin = StandardizationEngine.calculateStandardization(0.0, schoolA, subject)

        assertTrue(resMax.standardizedScore <= 100.0)
        assertTrue(resMin.standardizedScore >= 0.0)
    }
}
