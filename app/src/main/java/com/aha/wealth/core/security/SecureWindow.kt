package com.aha.wealth.core.security

import android.view.Window
import android.view.WindowManager

object SecureWindow {
    /** L8: with [enabled], the window cannot be captured, recorded or shown in the recents screen. */
    fun apply(
        window: Window,
        enabled: Boolean,
    ) {
        if (enabled) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
