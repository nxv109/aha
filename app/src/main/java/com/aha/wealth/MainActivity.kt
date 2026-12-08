package com.aha.wealth

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.security.SecureWindow
import com.aha.wealth.domain.lock.AppLockManager
import com.aha.wealth.presentation.AhaApp
import com.aha.wealth.presentation.lock.AppLockGate
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var appLockManager: AppLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SecureWindow.apply(window, resources.getBoolean(R.bool.secure_window))
        setContent {
            AhaTheme {
                AppLockGate(appLockManager) { AhaApp() }
            }
        }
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
