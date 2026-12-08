package com.aha.wealth.presentation

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.reminder.RecordingReminderScheduler
import com.aha.wealth.domain.settings.AppSettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** R4 of F-019: each start of the app (also the restart after a restore) brings the schedule in line. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ReminderStartupFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var scheduler: RecordingReminderScheduler

    @Inject lateinit var settings: AppSettingsRepository

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun startAndWait(): ActivityScenario<MainActivity> {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Tổng quan")).fetchSemanticsNodes().isNotEmpty() &&
                scheduler.syncs.isNotEmpty()
        }
        return scenario
    }

    @Test
    fun aStartWithTheDefaultTurnsTheCheckOnOnceAndARotationDoesNotSyncAgain() {
        val scenario = startAndWait()

        scenario.recreate()
        composeRule.waitForIdle()

        assertEquals(listOf(true), scheduler.syncs)
    }

    @Test
    fun aStartAfterTurningItOffCancelsTheCheck() {
        runBlocking { settings.setReminderDays(0) }

        startAndWait()

        assertEquals(listOf(false), scheduler.syncs)
    }
}
