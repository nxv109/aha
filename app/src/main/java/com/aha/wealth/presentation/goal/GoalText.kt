package com.aha.wealth.presentation.goal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.goal.allocation.PaceHint
import java.math.BigDecimal
import java.time.YearMonth
import java.time.format.DateTimeFormatter

internal val monthFormatter = DateTimeFormatter.ofPattern("MM/yyyy")

/** One bar for a goal: what it holds in `primary` (`gain` once enough), full at 100% even past it. */
@Composable
internal fun GoalProgressBar(
    percent: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.goal_progress_description, percent)
    LinearProgressIndicator(
        progress = { percent.coerceIn(0, 100) / 100f },
        modifier =
            modifier
                .fillMaxWidth()
                .height(AhaSize.progressBarHeight)
                .semantics { contentDescription = description },
        color = if (percent >= 100) AhaTheme.extendedColors.gain else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** "Hạn MM/yyyy · còn {a} năm {b} tháng", "· tháng này", "· đã quá hạn", or "Không đặt hạn". */
@Composable
internal fun deadlineText(
    month: YearMonth?,
    monthsLeft: Int?,
): String {
    if (month == null || monthsLeft == null) return stringResource(R.string.goal_deadline_none)
    val shown = month.format(monthFormatter)
    return when {
        monthsLeft < 0 -> {
            stringResource(R.string.goal_deadline_overdue, shown)
        }

        monthsLeft == 0 -> {
            stringResource(R.string.goal_deadline_this_month, shown)
        }

        else -> {
            val parts =
                listOfNotNull(
                    (monthsLeft / 12).takeIf { it > 0 }?.let { stringResource(R.string.goal_years, it) },
                    (monthsLeft % 12).takeIf { it > 0 }?.let { stringResource(R.string.goal_months, it) },
                )
            stringResource(R.string.goal_deadline_left, shown, parts.joinToString(" "))
        }
    }
}

/** M9 as a sentence; the amount goes through [MoneySentence]. */
@Composable
internal fun PaceText(
    pace: PaceHint,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    when (pace) {
        is PaceHint.PerMonth -> {
            MoneySentence(
                R.string.goal_pace,
                pace.amount,
                style = style,
                color = color,
                modifier = modifier,
            )
        }

        PaceHint.Overdue -> {
            Text(stringResource(R.string.goal_overdue_hint), modifier, color = color, style = style)
        }
    }
}

/**
 * A sentence with amounts in it ([args] that are [BigDecimal]): masked while amounts are hidden (F-009 H4) and then
 * read as "Số tiền đã ẩn" rather than the dots (H3). Other [args] are put in as they are.
 */
@Composable
internal fun MoneySentence(
    @StringRes id: Int,
    vararg args: Any,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val money = rememberMoneyFormatter()
    val hidden = LocalAmountVisibility.current == AmountVisibility.HIDDEN
    val text = stringResource(id, *args.map { if (it is BigDecimal) money(it) else it }.toTypedArray())
    val hiddenWord = stringResource(R.string.amount_hidden)
    val spoken = stringResource(id, *args.map { if (it is BigDecimal) hiddenWord else it }.toTypedArray())
    Text(
        text = text,
        modifier = if (hidden) modifier.semantics { contentDescription = spoken } else modifier,
        color = color,
        style = style,
    )
}
