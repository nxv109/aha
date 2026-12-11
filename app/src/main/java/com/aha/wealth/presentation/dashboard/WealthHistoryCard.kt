package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaChoiceChip
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LineChart
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.history.HistoryPeriod
import com.aha.wealth.domain.history.MonthlyPoint
import com.aha.wealth.domain.history.PeriodChange
import java.math.BigDecimal
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val monthFormatter = DateTimeFormatter.ofPattern("MM/yyyy")

private fun YearMonth.label(): String = format(monthFormatter)

/**
 * "Biến động tổng tài sản" on S0 (F-010): the change over the period, the line of monthly totals, the first and last
 * months, the lowest and highest totals, then the period buttons. Below 2 points (W8) only a hint stays.
 */
@Composable
internal fun WealthHistoryCard(
    points: List<MonthlyPoint>,
    period: HistoryPeriod,
    onSelectPeriod: (HistoryPeriod) -> Unit,
) {
    // A period keeps at least 6 points, so it has 2 exactly when the whole history has (W6, W8).
    val shown = period.slice(points)
    val model = WealthHistoryChartModel.of(shown)
    val change = PeriodChange.of(shown)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            if (model == null || change == null) {
                Title()
                Text(
                    text = stringResource(R.string.history_too_few),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Chart(model, change, periodLabel(period, model))
                PeriodSwitch(period, onSelectPeriod)
            }
        }
    }
}

@Composable
private fun Title() {
    Text(
        text = stringResource(R.string.history_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

/** "6 tháng qua" / "12 tháng qua" for the period picked, whatever the number of points; "Từ MM/yyyy" for all. */
@Composable
private fun periodLabel(
    period: HistoryPeriod,
    model: WealthHistoryChartModel,
): String =
    when (period) {
        HistoryPeriod.SIX_MONTHS -> stringResource(R.string.history_label_six_months)
        HistoryPeriod.ONE_YEAR -> stringResource(R.string.history_label_one_year)
        HistoryPeriod.ALL -> stringResource(R.string.history_label_since, model.first.month.label())
    }

@Composable
private fun Chart(
    model: WealthHistoryChartModel,
    change: PeriodChange,
    label: String,
) {
    val money = rememberMoneyFormatter()
    val hidden = LocalAmountVisibility.current == AmountVisibility.HIDDEN
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
        Title()
        Subtitle(label, change, money.takeUnless { hidden })
    }
    val description =
        if (hidden) {
            stringResource(R.string.history_description_hidden, label)
        } else {
            stringResource(R.string.history_description, label, money(model.first.value), money(model.last.value))
        }
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        LineChart(
            model.points,
            description,
            markEveryPoint = false,
            height = AhaSize.trendChartHeight,
            fillArea = true,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(model.first.month.label(), style = MaterialTheme.typography.labelSmall, color = muted)
            Text(model.last.month.label(), style = MaterialTheme.typography.labelSmall, color = muted)
        }
    }
    // F-009: masked through the shared formatter, and read as "Số tiền đã ẩn" while hidden (H3).
    val hiddenRange = stringResource(R.string.amount_hidden).let { stringResource(R.string.history_range, it, it) }
    Text(
        text = stringResource(R.string.history_range, money(model.min), money(model.max)),
        style = MaterialTheme.typography.bodySmall,
        color = muted,
        modifier = if (hidden) Modifier.semantics { contentDescription = hiddenRange } else Modifier,
    )
}

/**
 * W7: "{period} · ▲ +79.000.000 ₫ (+36,7%)" in the gain colour, "▼ −…" in the loss colour, or "Không đổi" muted.
 * While amounts are hidden ([money] is null) only the arrow and the percent stay.
 */
@Composable
private fun Subtitle(
    label: String,
    change: PeriodChange,
    money: ((BigDecimal) -> String)?,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val sign = change.amount.signum()
    val changeText =
        if (sign ==
            0
        ) {
            stringResource(R.string.history_no_change)
        } else {
            changeAmountText(change.amount, change.percent, money)
        }
    val changeColor =
        when {
            sign > 0 -> AhaTheme.extendedColors.gain
            sign < 0 -> AhaTheme.extendedColors.loss
            else -> muted
        }
    Text(
        text =
            buildAnnotatedString {
                withStyle(SpanStyle(color = muted)) { append("$label · ") }
                withStyle(SpanStyle(color = changeColor, fontWeight = FontWeight.SemiBold)) { append(changeText) }
            },
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun PeriodSwitch(
    period: HistoryPeriod,
    onSelectPeriod: (HistoryPeriod) -> Unit,
) {
    val group = stringResource(R.string.history_periods)
    Row(
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = group }.selectableGroup(),
    ) {
        HistoryPeriod.entries.forEach { item ->
            AhaChoiceChip(
                selected = period == item,
                onClick = { onSelectPeriod(item) },
                label = stringResource(item.labelRes),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val HistoryPeriod.labelRes: Int
    get() =
        when (this) {
            HistoryPeriod.SIX_MONTHS -> R.string.history_period_six_months
            HistoryPeriod.ONE_YEAR -> R.string.history_period_one_year
            HistoryPeriod.ALL -> R.string.history_period_all
        }
