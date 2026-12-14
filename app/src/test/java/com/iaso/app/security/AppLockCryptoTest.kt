package com.iaso.app.security

import com.iaso.app.core.security.AppLockCrypto
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class AppLockCryptoTest {

    @Test
    fun hashAndVerify_roundTripsCorrectlyAndUsesRandomSalt() {
        val hash1 = AppLockCrypto.hashPin("4829")
        val hash2 = AppLockCrypto.hashPin("4829")

        assertThat(hash1).startsWith("v1:")
        assertThat(hash1).isNotEqualTo(hash2)
        assertThat(hash1).doesNotContain("4829")

        assertThat(AppLockCrypto.verifyPin("4829", hash1)).isTrue()
        assertThat(AppLockCrypto.verifyPin("4829", hash2)).isTrue()
        assertThat(AppLockCrypto.verifyPin("1234", hash1)).isFalse()
        assertThat(AppLockCrypto.verifyPin("", hash1)).isFalse()
        assertThat(AppLockCrypto.verifyPin("4829", null)).isFalse()
        assertThat(AppLockCrypto.verifyPin("4829", "4829")).isFalse()
    }

    @Test
    fun hashPin_rejectsNon4DigitInputs() {
        assertThrows(IllegalArgumentException::class.java) {
            AppLockCrypto.hashPin("123")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppLockCrypto.hashPin("12a4")
        }
    }
}
