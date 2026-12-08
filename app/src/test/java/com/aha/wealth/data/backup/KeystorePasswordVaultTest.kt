package com.aha.wealth.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** The key in memory: the Android Keystore itself only exists on a device (checked in T13). */
class InMemoryVaultKey : VaultKey {
    private var secret: SecretKey? = null

    override fun get(): SecretKey? = secret

    override fun create(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also {
            secret =
                it
        }

    override fun delete() {
        secret = null
    }
}

/** B12 of F-017: the password goes in sealed, comes out whole, and is gone once the key is. */
@RunWith(RobolectricTestRunner::class)
class KeystorePasswordVaultTest {
    private val vault = KeystorePasswordVault(InMemoryVaultKey())

    @Test
    fun aSealedPasswordOpensToTheSameText() {
        val sealed = vault.seal("mật khẩu 123")

        assertEquals("mật khẩu 123", vault.open(sealed))
    }

    @Test
    fun theSealedTextDoesNotContainThePassword() {
        val sealed = vault.seal("matkhau123")

        assertNotEquals("matkhau123", sealed)
        assertEquals(false, sealed.contains("matkhau"))
    }

    @Test
    fun sealingTheSameTextTwiceGivesDifferentSealedText() {
        assertNotEquals(vault.seal("matkhau123"), vault.seal("matkhau123"))
    }

    @Test
    fun onceTheKeyIsClearedNothingSealedBeforeOpens() {
        val sealed = vault.seal("matkhau123")

        vault.clear()

        assertNull(vault.open(sealed))
    }

    @Test
    fun aNewKeyCannotOpenWhatTheOldOneSealed() {
        val old = vault.seal("matkhau123")
        vault.clear()
        val fresh = vault.seal("matkhau456")

        assertNull(vault.open(old))
        assertEquals("matkhau456", vault.open(fresh))
    }

    @Test
    fun textThatWasNeverSealedOrWasCutShortOpensToNull() {
        vault.seal("matkhau123")

        assertNull(vault.open("khong-phai-base64!!"))
        assertNull(vault.open(""))
        assertNull(vault.open("AAAA"))
    }

    @Test
    fun aTamperedSealedTextOpensToNull() {
        val sealed = vault.seal("matkhau123")
        val bytes = android.util.Base64.decode(sealed, android.util.Base64.NO_WRAP)
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()

        assertNull(vault.open(android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)))
    }

    @Test
    fun clearingWithoutAKeyIsHarmless() {
        vault.clear()
        vault.clear()
    }
}
