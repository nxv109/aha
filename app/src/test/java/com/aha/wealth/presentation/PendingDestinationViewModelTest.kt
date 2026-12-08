package com.aha.wealth.presentation

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** R6 of F-019: the route a notification asked for, kept until the app has opened it once. */
class PendingDestinationViewModelTest {
    private val handle = SavedStateHandle()

    @Test
    fun theQuickUpdateDestinationIsKeptUntilConsumed() {
        val viewModel = PendingDestinationViewModel(handle)

        viewModel.offer("quick-update")
        assertEquals("quick-update", viewModel.destination.value)

        viewModel.consume()
        assertNull(viewModel.destination.value)
    }

    @Test
    fun itSurvivesTheActivityBeingRebuilt() {
        PendingDestinationViewModel(handle).offer("quick-update")

        assertEquals("quick-update", PendingDestinationViewModel(handle).destination.value)
    }

    @Test
    fun anyOtherDestinationOrNoneIsIgnored() {
        val viewModel = PendingDestinationViewModel(handle)

        viewModel.offer("settings")
        viewModel.offer(null)

        assertNull(viewModel.destination.value)
    }
}
