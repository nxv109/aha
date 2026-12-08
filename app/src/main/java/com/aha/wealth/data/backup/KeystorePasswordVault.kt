package com.aha.wealth.data.backup

import android.util.Base64
import com.aha.wealth.domain.backup.PasswordVault
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

/** Where the one AES-256 key of the vault lives. Android keeps it in the Keystore; the tests keep it in memory. */
interface VaultKey {
    fun get(): SecretKey?

    fun create(): SecretKey

    fun delete()
}

/**
 * [PasswordVault] sealing with AES-256-GCM under the [VaultKey]. The sealed text is the 12-byte nonce followed by the
 * ciphertext and its tag, in Base64. Nothing here is logged.
 */
class KeystorePasswordVault
    @Inject
    constructor(
        private val key: VaultKey,
    ) : PasswordVault {
        override fun seal(password: String): String {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key.get() ?: key.create())
            val body = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
            return Base64.encodeToString(cipher.iv + body, Base64.NO_WRAP)
        }

        override fun open(sealed: String): String? =
            try {
                val bytes = Base64.decode(sealed, Base64.NO_WRAP)
                val secret = key.get()
                if (secret == null || bytes.size <= NONCE_SIZE) {
                    null
                } else {
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(TAG_BITS, bytes, 0, NONCE_SIZE))
                    String(cipher.doFinal(bytes, NONCE_SIZE, bytes.size - NONCE_SIZE), Charsets.UTF_8)
                }
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }

        override fun clear() = key.delete()

        private companion object {
            const val TRANSFORMATION = "AES/GCM/NoPadding"
            const val NONCE_SIZE = 12
            const val TAG_BITS = 128
        }
    }
