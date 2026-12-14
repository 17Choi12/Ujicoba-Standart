package com.example

import com.example.auth.PasscodeValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasscodeValidatorTest {

    @Test
    fun accepts_exact_system_password() {
        assertTrue(PasscodeValidator.verify("standar1"))
    }

    @Test
    fun rejects_incorrect_or_empty_passwords() {
        assertFalse(PasscodeValidator.verify(""))
        assertFalse(PasscodeValidator.verify("standar2"))
        assertFalse(PasscodeValidator.verify("STANDAR1"))
        assertFalse(PasscodeValidator.verify("admin123"))
    }
}
