package com.aha.wealth.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.aha.wealth.core.navigation.QuickUpdateRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * R6 of F-019: the route a reminder's tap asked for, held by the activity until the app is unlocked and draws it.
 * Kept in the saved state, so it survives a rotation while the lock screen is up.
 */
@HiltViewModel
class PendingDestinationViewModel
    @Inject
    constructor(
        private val handle: SavedStateHandle,
    ) : ViewModel() {
        val destination: StateFlow<String?> = handle.getStateFlow(KEY, null)

        /** Only quick update is ever asked for (R6); anything else in an intent is ignored. */
        fun offer(destination: String?) {
            if (destination == QuickUpdateRoutes.QUICK_UPDATE) handle[KEY] = destination
        }

        /** The app has opened it: rotating the screen or locking and unlocking does not open it again. */
        fun consume() {
            handle[KEY] = null
        }

        private companion object {
            const val KEY = "pendingDestination"
        }
    }
