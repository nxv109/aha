package com.aha.wealth.presentation

import app.cash.turbine.test
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** F-009 H1 and H2: one state for the app, hidden until the setting has been read. */
class AmountVisibilityViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun amountsAreHiddenBeforeTheSettingIsReadThenShownWhenItIsOff() =
        runTest {
            val viewModel = AmountVisibilityViewModel(InMemoryAppSettingsRepository(hideAmounts = false))

            assertEquals(AmountVisibility.HIDDEN, viewModel.visibility.value)
            viewModel.visibility.test {
                val first = awaitItem()
                val read = if (first == AmountVisibility.HIDDEN) awaitItem() else first
                assertEquals(AmountVisibility.VISIBLE, read)
            }
        }

    @Test
    fun turningTheSettingOnAndOffIsFollowed() =
        runTest {
            val settings = InMemoryAppSettingsRepository(hideAmounts = true)
            val viewModel = AmountVisibilityViewModel(settings)

            viewModel.visibility.test {
                assertEquals(AmountVisibility.HIDDEN, awaitItem())

                settings.setHideAmounts(false)
                assertEquals(AmountVisibility.VISIBLE, awaitItem())

                settings.setHideAmounts(true)
                assertEquals(AmountVisibility.HIDDEN, awaitItem())
            }
        }
}
