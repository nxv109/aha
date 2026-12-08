package com.aha.wealth.core.security

import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.aha.wealth.R
import javax.inject.Inject

/** How a fingerprint prompt ended: the owner was recognised, or it closed for any other reason. */
enum class BiometricResult { Success, Dismissed }

/** The system's fingerprint prompt. A fingerprint it does not recognise is the system's to limit (L4), not ours. */
interface SystemBiometricPrompt {
    /** Shows the prompt and reports how it ended, once. The returned function closes it. */
    fun show(
        activity: FragmentActivity,
        onResult: (BiometricResult) -> Unit,
    ): () -> Unit
}

/** L9: `BIOMETRIC_STRONG` only and no `CryptoObject`; the negative button is the way back to the PIN. */
class AndroidSystemBiometricPrompt @Inject constructor() : SystemBiometricPrompt {
    override fun show(
        activity: FragmentActivity,
        onResult: (BiometricResult) -> Unit,
    ): () -> Unit {
        val prompt =
            BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                        onResult(BiometricResult.Success)

                    override fun onAuthenticationError(
                        errorCode: Int,
                        errString: CharSequence,
                    ) = onResult(BiometricResult.Dismissed)
                },
            )
        val info =
            BiometricPrompt.PromptInfo
                .Builder()
                .setTitle(activity.getString(R.string.lock_biometric_title))
                .setNegativeButtonText(activity.getString(R.string.lock_biometric_negative))
                .setAllowedAuthenticators(BIOMETRIC_STRONG)
                .build()
        prompt.authenticate(info)
        return prompt::cancelAuthentication
    }
}
