package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.SystemBiometricPrompt
import com.aha.wealth.domain.lock.ExternalFlowGuard
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Opens the fingerprint prompt as a system screen of the app's own (L6): the flag is set before it opens and cleared
 * when it ends, however it ends, so time in the prompt never counts towards the auto-lock.
 */
@Singleton
class BiometricPromptLauncher @Inject constructor(
    private val prompt: SystemBiometricPrompt,
    private val externalFlow: ExternalFlowGuard,
) {
    /** [onResult] runs once. The returned function closes a prompt that is still open and reports it dismissed. */
    fun authenticate(
        activity: FragmentActivity,
        onResult: (BiometricResult) -> Unit,
    ): () -> Unit {
        var finished = false

        fun finish(result: BiometricResult) {
            if (finished) return
            finished = true
            externalFlow.end()
            onResult(result)
        }
        externalFlow.begin()
        val cancel =
            try {
                prompt.show(activity, ::finish)
            } catch (e: Throwable) {
                finished = true
                externalFlow.end()
                throw e
            }
        return {
            if (!finished) {
                cancel()
                finish(BiometricResult.Dismissed)
            }
        }
    }
}
