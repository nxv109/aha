package com.aha.wealth.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.domain.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-019 R10: `theme_mode` lives in the device file, so a backup never carries it. */
@RunWith(RobolectricTestRunner::class)
class DeviceSettingsStoreThemeTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs get() = context.getSharedPreferences("aha_device", Context.MODE_PRIVATE)

    @Test
    fun withoutAValueTheModeFollowsTheSystem() {
        assertEquals(ThemeMode.SYSTEM, DeviceSettingsStore(context).themeMode.value)
    }

    @Test
    fun eachModeIsKeptUnderTheSpecKeyAndReadByANewInstance() {
        val keys = mapOf(ThemeMode.LIGHT to "light", ThemeMode.DARK to "dark", ThemeMode.SYSTEM to "system")
        keys.forEach { (mode, text) ->
            DeviceSettingsStore(context).setThemeMode(mode)

            assertEquals(text, prefs.getString("theme_mode", null))
            assertEquals(mode, DeviceSettingsStore(context).themeMode.value)
        }
    }

    @Test
    fun anUnknownValueFollowsTheSystem() {
        prefs.edit().putString("theme_mode", "sepia").commit()

        assertEquals(ThemeMode.SYSTEM, DeviceSettingsStore(context).themeMode.value)
    }

    @Test
    fun theFlowEmitsTheNewModeAtOnce() {
        val store = DeviceSettingsStore(context)

        store.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, store.themeMode.value)
    }
}
