package com.aha.wealth.data.reminder

import android.Manifest
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** R7 of F-019: Android 13+ has a notification permission to ask for; Android 8–12 has none. */
@RunWith(RobolectricTestRunner::class)
class AndroidNotificationAccessTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val access = AndroidNotificationAccess(context)

    @Test
    @Config(sdk = [33])
    fun android13WithoutThePermissionCanAsk() {
        assertTrue(access.canAsk())
    }

    @Test
    @Config(sdk = [33])
    fun android13WithThePermissionHasNothingToAsk() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertFalse(access.canAsk())
    }

    @Test
    @Config(sdk = [32])
    fun android12HasNoPermissionToAskFor() {
        assertFalse(access.canAsk())
    }
}
