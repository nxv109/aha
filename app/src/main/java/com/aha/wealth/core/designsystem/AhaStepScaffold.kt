package com.aha.wealth.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R

/** Where a flow stands: [label] is the line above the title ("Bước 2/4", "Ghi giao dịch · Bước 1/3"). */
data class StepProgress(
    val label: String,
    val step: Int,
    val count: Int,
)

/** The first step of a flow closes it; later steps go back one step. */
enum class StepNavigation { CLOSE, BACK }

/**
 * One step of a multi-step flow, as the AddAsset and RecordTransaction prototypes draw it: the step line and
 * title, a segmented progress bar, and a bottom bar pinned under scrolling content. Without [progress] it is a
 * plain single screen (an edit form) with the same pinned bottom bar. The whole step sits above the soft keyboard,
 * so the bottom bar stays reachable while a text field has focus.
 */
@Composable
fun AhaStepScaffold(
    title: String,
    onNavigate: () -> Unit,
    bottomBar: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    progress: StepProgress? = null,
    navigation: StepNavigation = StepNavigation.BACK,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier.imePadding(),
        contentWindowInsets = WindowInsets(0),
        topBar = { StepHeader(title, progress, navigation, onNavigate, actions) },
        bottomBar = { StepBottomBar(bottomBar) },
        content = content,
    )
}

@Composable
private fun StepHeader(
    title: String,
    progress: StepProgress?,
    navigation: StepNavigation,
    onNavigate: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier.fillMaxWidth().padding(
                start = AhaSpace.sm,
                end = AhaSpace.sm,
                top = AhaSpace.sm,
                bottom = AhaSpace.md,
            ),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
            IconButton(onClick = onNavigate) {
                val closes = navigation == StepNavigation.CLOSE
                Icon(
                    painter = painterResource(if (closes) R.drawable.ic_close else R.drawable.ic_back),
                    contentDescription =
                        stringResource(
                            if (closes) R.string.navigate_close else R.string.navigate_back,
                        ),
                )
            }
            Column(Modifier.weight(1f)) {
                progress?.let {
                    Text(
                        text = it.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            }
            actions()
        }
        progress?.let { StepBar(it, Modifier.padding(horizontal = AhaSpace.sm)) }
    }
}

@Composable
private fun StepBar(
    progress: StepProgress,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier.fillMaxWidth().semantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo(progress.step.toFloat(), 0f..progress.count.toFloat(), progress.count - 1)
            },
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        val colors = MaterialTheme.colorScheme
        repeat(progress.count) { index ->
            val reached = index < progress.step
            Row(
                Modifier
                    .weight(1f)
                    .height(AhaSize.stepBarHeight)
                    .background(
                        if (reached) colors.primary else colors.outlineVariant,
                        RoundedCornerShape(AhaRadius.full),
                    ),
            ) {}
        }
    }
}

/** The pinned bottom bar of a step: `background`, an `outlineVariant` rule on top, the buttons stacked. */
@Composable
internal fun StepBottomBar(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier =
                Modifier.fillMaxWidth().padding(
                    start = AhaSpace.screenPadding,
                    end = AhaSpace.screenPadding,
                    top = AhaSpace.md,
                    bottom = AhaSpace.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            content = content,
        )
    }
}
