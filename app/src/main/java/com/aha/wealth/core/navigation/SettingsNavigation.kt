package com.aha.wealth.core.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.lock.ChangePinRoute
import com.aha.wealth.presentation.lock.TurnOffLockRoute
import com.aha.wealth.presentation.settings.SettingsRoute
import com.aha.wealth.presentation.settings.backup.AutoBackupRoute
import com.aha.wealth.presentation.settings.backup.BackupRoute
import com.aha.wealth.presentation.settings.stale.StaleThresholdsRoute

/** F-019's settings, opened from the gear on S0; F-008 brings its first screens. */
object SettingsRoutes {
    const val SETTINGS = "settings"
    const val STALE_THRESHOLDS = "settings/stale-thresholds"
    const val CHANGE_PIN = "settings/change-pin"
    const val TURN_OFF_LOCK = "settings/turn-off-lock"
    const val BACKUP = "settings/backup"
    const val BACKUP_AUTO = "settings/backup/auto"

    /** Set on S-S1's saved state by the change-PIN screen so S-S1 shows "Đã đổi mã PIN" once. */
    const val PIN_CHANGED = "pinChanged"
}

internal fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable(SettingsRoutes.SETTINGS) { entry ->
        val pinChanged by entry.savedStateHandle.getStateFlow(SettingsRoutes.PIN_CHANGED, false).collectAsState()
        SettingsRoute(
            onBack = { navController.popBackStack() },
            onOpenStaleThresholds = { navController.navigate(SettingsRoutes.STALE_THRESHOLDS) },
            onOpenCategories = { navController.navigate(CategoryRoutes.MANAGE) },
            onOpenChangePin = { navController.navigate(SettingsRoutes.CHANGE_PIN) },
            onOpenTurnOffLock = { navController.navigate(SettingsRoutes.TURN_OFF_LOCK) },
            onOpenBackup = { navController.navigate(SettingsRoutes.BACKUP) },
            onOpenAutoBackup = { navController.navigate(SettingsRoutes.BACKUP_AUTO) },
            onOpenImportCsv = { navController.navigate(ImportRoutes.CSV) },
            pinChanged = pinChanged,
            onPinChangedShown = { entry.savedStateHandle[SettingsRoutes.PIN_CHANGED] = false },
        )
    }
    composable(SettingsRoutes.CHANGE_PIN) {
        ChangePinRoute(
            onBack = { navController.popBackStack() },
            onFinished = {
                navController.previousBackStackEntry?.savedStateHandle?.set(SettingsRoutes.PIN_CHANGED, true)
                navController.popBackStack()
            },
        )
    }
    composable(SettingsRoutes.TURN_OFF_LOCK) {
        TurnOffLockRoute(
            onBack = { navController.popBackStack() },
            onFinished = { navController.popBackStack() },
        )
    }
    composable(SettingsRoutes.BACKUP) {
        BackupRoute(
            onBack = { navController.popBackStack() },
            onOpenAuto = { navController.navigate(SettingsRoutes.BACKUP_AUTO) },
        )
    }
    composable(SettingsRoutes.BACKUP_AUTO) {
        AutoBackupRoute(onBack = { navController.popBackStack() })
    }
    composable(SettingsRoutes.STALE_THRESHOLDS) {
        StaleThresholdsRoute(onBack = { navController.popBackStack() })
    }
}
