package com.aha.wealth.data.backup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.inject.Inject

/**
 * [VaultKey] as the key `aha_auto_backup` of the Android Keystore: it cannot be exported from the device, and it
 * needs no unlock because the automatic backup runs while the app is locked.
 */
class AndroidKeystoreKey
    @Inject
    constructor() : VaultKey {
        override fun get(): SecretKey? = keyStore().getKey(ALIAS, null) as? SecretKey

        override fun create(): SecretKey =
            KeyGenerator
                .getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
                .apply {
                    init(
                        KeyGenParameterSpec
                            .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                            .setKeySize(KEY_BITS)
                            .setUserAuthenticationRequired(false)
                            .build(),
                    )
                }.generateKey()

        override fun delete() {
            val store = keyStore()
            if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
        }

        private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

        private companion object {
            const val PROVIDER = "AndroidKeyStore"
            const val ALIAS = "aha_auto_backup"
            const val KEY_BITS = 256
        }
    }
