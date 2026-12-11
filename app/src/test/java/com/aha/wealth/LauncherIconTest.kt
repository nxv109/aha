package com.aha.wealth

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The home screen shows the Aha logo: an adaptive icon (forest background, ivory A with a gold apex) that also has a
 * single-colour layer for the themed icon of Android 13+. Without `android:icon` the launcher shows the system default.
 */
@RunWith(RobolectricTestRunner::class)
class LauncherIconTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun launcherIcon() = context.getDrawable(context.applicationInfo.icon)!!

    @Test
    fun theApplicationDeclaresAnIcon() {
        assertNotEquals(0, context.applicationInfo.icon)
    }

    @Test
    fun theIconIsAnAdaptiveIconWithBothLayers() {
        val icon = launcherIcon()

        assertTrue("expected an adaptive icon but was ${icon::class.java.name}", icon is AdaptiveIconDrawable)
        icon as AdaptiveIconDrawable
        assertNotNull(icon.background)
        assertNotNull(icon.foreground)
    }

    @Test
    fun theIconHasAMonochromeLayerForThemedIcons() {
        val icon = launcherIcon() as AdaptiveIconDrawable

        assertNotNull(icon.monochrome)
    }
}
