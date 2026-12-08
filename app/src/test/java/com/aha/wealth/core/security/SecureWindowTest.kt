package com.aha.wealth.core.security

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SecureWindowTest {
    private val window =
        Robolectric
            .buildActivity(Activity::class.java)
            .create()
            .get()
            .window

    private fun isSecure() = window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    @Test
    fun enabledSetsFlagSecure() {
        SecureWindow.apply(window, enabled = true)

        assertTrue(isSecure())
    }

    @Test
    fun disabledClearsFlagSecure() {
        SecureWindow.apply(window, enabled = true)

        SecureWindow.apply(window, enabled = false)

        assertFalse(isSecure())
    }

    @Test
    fun disabledLeavesAWindowWithoutTheFlagAlone() {
        SecureWindow.apply(window, enabled = false)

        assertFalse(isSecure())
    }

    @Test
    fun theDebugBuildKeepsTheFlagOffSoScreenshotsWorkOnADevice() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertFalse(context.resources.getBoolean(R.bool.secure_window))
    }
}
