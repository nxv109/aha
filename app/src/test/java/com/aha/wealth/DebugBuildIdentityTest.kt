package com.aha.wealth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The debug build installs next to the real app (MVP release R3): its own package, so testing on the owner's phone
 * never touches the real data, and its own name on the home screen.
 */
@RunWith(RobolectricTestRunner::class)
class DebugBuildIdentityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun theDebugBuildHasItsOwnPackage() {
        assertEquals("com.aha.wealth.debug", context.packageName)
    }

    @Test
    fun theDebugBuildIsNamedSoOnTheHomeScreen() {
        assertEquals("Aha (debug)", context.getString(R.string.app_name))
    }
}
