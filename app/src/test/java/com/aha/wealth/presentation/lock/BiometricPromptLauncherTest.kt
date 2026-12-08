package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.SystemBiometricPrompt
import com.aha.wealth.domain.lock.ExternalFlowGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** L6: the time the fingerprint prompt is on screen is not background time. */
@RunWith(RobolectricTestRunner::class)
class BiometricPromptLauncherTest {
    private val prompt = FakeSystemBiometricPrompt()
    private val guard = ExternalFlowGuard()
    private val launcher = BiometricPromptLauncher(prompt, guard)
    private val activity = Robolectric.buildActivity(FragmentActivity::class.java).create().get()
    private val results = mutableListOf<BiometricResult>()

    @Test
    fun theFlagIsSetWhileThePromptIsShownAndClearedWhenAResultComes() {
        launcher.authenticate(activity) { results += it }
        assertTrue(guard.inProgress)

        prompt.complete(BiometricResult.Success)

        assertFalse(guard.inProgress)
        assertEquals(listOf(BiometricResult.Success), results)
    }

    @Test
    fun aDismissedPromptClearsTheFlagToo() {
        launcher.authenticate(activity) { results += it }

        prompt.complete(BiometricResult.Dismissed)

        assertFalse(guard.inProgress)
        assertEquals(listOf(BiometricResult.Dismissed), results)
    }

    @Test
    fun cancellingClosesThePromptClearsTheFlagAndReportsDismissedOnce() {
        val cancel = launcher.authenticate(activity) { results += it }

        cancel()
        cancel()

        assertEquals(1, prompt.cancelled)
        assertFalse(guard.inProgress)
        assertEquals(listOf(BiometricResult.Dismissed), results)
    }

    @Test
    fun cancellingAfterTheResultChangesNothing() {
        val cancel = launcher.authenticate(activity) { results += it }
        prompt.complete(BiometricResult.Success)

        cancel()

        assertEquals(listOf(BiometricResult.Success), results)
        assertEquals(0, prompt.cancelled)
        assertFalse(guard.inProgress)
    }

    @Test
    fun aPromptThatFailsToOpenDoesNotLeaveTheFlagSet() {
        val failing =
            BiometricPromptLauncher(
                object : SystemBiometricPrompt {
                    override fun show(
                        activity: FragmentActivity,
                        onResult: (BiometricResult) -> Unit,
                    ): () -> Unit = error("no prompt")
                },
                guard,
            )

        runCatching { failing.authenticate(activity) { results += it } }

        assertFalse(guard.inProgress)
        assertTrue(results.isEmpty())
    }
}
