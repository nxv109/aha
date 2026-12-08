package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.security.BiometricAvailability
import com.aha.wealth.core.security.BiometricModule
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.core.security.SystemBiometricPrompt
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Inject
import javax.inject.Singleton

/** What the sensor reports, set by the test. Hilt tests start with no sensor, so the flows that are not about it stay as they are. */
@Singleton
class FakeBiometricAvailability @Inject constructor() : BiometricAvailability {
    var status = BiometricStatus.NoHardware

    override fun status() = status
}

/** The system prompt, driven by the test: [complete] plays what the owner did with it. */
@Singleton
class FakeSystemBiometricPrompt @Inject constructor() : SystemBiometricPrompt {
    var shown = 0
        private set
    var cancelled = 0
        private set
    private var pending: ((BiometricResult) -> Unit)? = null

    val isShowing get() = pending != null

    override fun show(
        activity: FragmentActivity,
        onResult: (BiometricResult) -> Unit,
    ): () -> Unit {
        shown++
        pending = onResult
        return {
            cancelled++
            pending = null
        }
    }

    fun complete(result: BiometricResult) {
        val callback = checkNotNull(pending) { "No prompt is showing" }
        pending = null
        callback(result)
    }
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BiometricModule::class])
abstract class TestBiometricModule {
    @Binds
    abstract fun bindAvailability(availability: FakeBiometricAvailability): BiometricAvailability

    @Binds
    abstract fun bindPrompt(prompt: FakeSystemBiometricPrompt): SystemBiometricPrompt
}
