package com.aha.wealth.presentation.goal.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import java.time.YearMonth

private const val YEARS_AHEAD = 50
private const val VISIBLE_ROWS = 4
private const val MONTHS = 12

/**
 * Picks the goal's deadline month: months on the left, years from [current]'s to 50 years on (enough for "Nghỉ hưu")
 * on the right. The months already gone this year are not offered (M2). "Bỏ hạn" leaves the goal without a deadline.
 */
@Composable
fun MonthYearPickerDialog(
    month: YearMonth?,
    current: YearMonth,
    onPick: (YearMonth) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val start = month?.takeIf { it >= current } ?: current
    var year by rememberSaveable { mutableIntStateOf(start.year) }
    var monthValue by rememberSaveable { mutableIntStateOf(start.monthValue) }
    val firstMonth = if (year == current.year) current.monthValue else 1
    val shownMonth = maxOf(monthValue, firstMonth)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goal_month_picker_title)) },
        text = {
            Row(
                Modifier.fillMaxWidth().height(AhaSize.touchTarget * VISIBLE_ROWS),
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            ) {
                PickerColumn(
                    values = (firstMonth..MONTHS).toList(),
                    selected = shownMonth,
                    label = { stringResource(R.string.goal_month_label, it) },
                    onSelect = { monthValue = it },
                    modifier = Modifier.weight(1f),
                )
                PickerColumn(
                    values = (current.year..current.year + YEARS_AHEAD).toList(),
                    selected = year,
                    label = { it.toString() },
                    onSelect = { year = it },
                    modifier = Modifier.weight(1f),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(YearMonth.of(year, shownMonth)) }) {
                Text(stringResource(R.string.action_choose))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClear) { Text(stringResource(R.string.goal_month_clear)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

@Composable
private fun PickerColumn(
    values: List<Int>,
    selected: Int,
    label: @Composable (Int) -> String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = values.indexOf(selected).coerceAtLeast(0))
    LazyColumn(modifier, state = listState) {
        items(values, key = { it }) { value ->
            val isSelected = value == selected
            Text(
                text = label(value),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.Unspecified,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = AhaSize.touchTarget)
                        .clip(RoundedCornerShape(AhaRadius.sm))
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(value) }
                        .wrapContentHeight(Alignment.CenterVertically),
            )
        }
    }
}
