package com.aha.wealth

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.security.SecureWindow
import com.aha.wealth.presentation.AhaApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SecureWindow.apply(window, resources.getBoolean(R.bool.secure_window))
        setContent {
            AhaTheme {
                AhaApp()
            }
        }
    }
}
