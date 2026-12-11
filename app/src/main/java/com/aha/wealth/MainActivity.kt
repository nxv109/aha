package com.aha.wealth

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.aha.wealth.core.navigation.AppDestination
import com.aha.wealth.core.security.SecureWindow
import com.aha.wealth.domain.lock.AppLockManager
import com.aha.wealth.domain.reminder.SyncReminderScheduleUseCase
import com.aha.wealth.domain.settings.ThemeSettings
import com.aha.wealth.presentation.AhaApp
import com.aha.wealth.presentation.AhaThemeHost
import com.aha.wealth.presentation.PendingDestinationViewModel
import com.aha.wealth.presentation.lock.AppLockGate
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var appLockManager: AppLockManager

    @Inject lateinit var syncReminderSchedule: SyncReminderScheduleUseCase

    @Inject lateinit var themeSettings: ThemeSettings

    private val destinations: PendingDestinationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A rebuilt activity has already taken its intent's destination and synced the reminder (R4, R6 of F-019).
        // Every start of the app, the restart after a restore too, opens a fresh activity.
        if (savedInstanceState == null) {
            takeDestination(intent)
            lifecycleScope.launch { syncReminderSchedule() }
        }
        SecureWindow.apply(window, resources.getBoolean(R.bool.secure_window))
        setContent {
            AhaThemeHost(themeSettings, onDarkChanged = ::matchSystemBars) {
                AppLockGate(appLockManager) { AhaApp() }
            }
        }
    }

    /** R10 of F-019: bar icons follow the palette of the app, which the owner may set apart from the phone's. */
    private fun matchSystemBars(dark: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_NAV_SCRIM, DARK_NAV_SCRIM) { dark },
        )
    }

    /** Public so a test can hand it a reminder's intent, as Android does when the app is already open. */
    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeDestination(intent)
    }

    /** R6 of F-019: the route a reminder asked for waits in [destinations] until the app is unlocked and drawn. */
    private fun takeDestination(intent: Intent) {
        destinations.offer(intent.getStringExtra(AppDestination.EXTRA))
        intent.removeExtra(AppDestination.EXTRA)
    }

    override fun onStart() {
        // Before super: the collectors that draw the app start on ON_START, and must already see a lock.
        appLockManager.onStart()
        super.onStart()
    }

    override fun onStop() {
        super.onStop()
        appLockManager.onStop(isChangingConfigurations)
    }
}

// The scrims `enableEdgeToEdge()` uses by default for the navigation bar, kept so only the icon colour changes.
private val LIGHT_NAV_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_NAV_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
