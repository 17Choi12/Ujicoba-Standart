package com.example.auth

import java.security.MessageDigest

object PasscodeValidator {
    // SHA-256 digest of the configured system access password
    private const val EXPECTED_DIGEST =
        "6d38b0476e14042900e198ca7ba1c5896abb0dce3abed326830e03baadd4192e"

    fun verify(input: String): Boolean {
        val normalized = input.trim()
        if (normalized.isEmpty()) return false
        val digestBytes = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        val hex = digestBytes.joinToString("") { "%02x".format(it) }
        return hex == EXPECTED_DIGEST
    }
}
