package com.aha.wealth.core.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AhaStepScaffoldTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var navigated = 0

    private fun show(
        progress: StepProgress?,
        navigation: StepNavigation = StepNavigation.BACK,
        rows: Int = 3,
    ) {
        composeRule.setContent {
            AhaTheme {
                AhaStepScaffold(
                    title = "Thông tin tài sản",
                    progress = progress,
                    navigation = navigation,
                    onNavigate = { navigated++ },
                    bottomBar = {
                        Button(onClick = {}, modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight)) {
                            Text("Tiếp tục")
                        }
                    },
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
                        repeat(rows) { Text("Dòng ${it + 1}", Modifier.heightIn(min = AhaSize.touchTarget)) }
                    }
                }
            }
        }
    }

    @Test
    fun aStepShowsItsNumberTitleAndProgress() {
        show(StepProgress(label = "Bước 2/4", step = 2, count = 4))

        composeRule.onNodeWithText("Bước 2/4").assertIsDisplayed()
        composeRule.onNodeWithText("Thông tin tài sản").assertIsDisplayed()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(2f, 0f..4f, 3))).assertExists()
    }

    @Test
    fun theBottomBarStaysInViewWhileTheContentScrolls() {
        show(StepProgress(label = "Bước 2/4", step = 2, count = 4), rows = 40)

        composeRule.onNodeWithText("Dòng 40").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Tiếp tục").assertIsDisplayed()
    }

    @Test
    fun withoutProgressThereIsNoStepLineOrBar() {
        show(progress = null)

        composeRule.onNodeWithText("Thông tin tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("Bước", substring = true).assertDoesNotExist()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(2f, 0f..4f, 3))).assertDoesNotExist()
    }

    @Test
    fun theFirstStepClosesTheFlow() {
        show(StepProgress(label = "Bước 1/4", step = 1, count = 4), navigation = StepNavigation.CLOSE)

        composeRule.onNodeWithContentDescription("Đóng").performClick()

        assertEquals(1, navigated)
    }

    @Test
    fun aLaterStepGoesBack() {
        show(StepProgress(label = "Bước 3/4", step = 3, count = 4))

        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(1, navigated)
    }
}
