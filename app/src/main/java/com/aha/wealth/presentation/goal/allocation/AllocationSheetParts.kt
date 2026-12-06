package com.aha.wealth.presentation.goal.allocation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.goal.AllocationChoice
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.domain.goal.allocation.AllocationRules
import java.math.BigDecimal

/** G-S4 and G-S5 in a bottom sheet of the theme's `surface`; nothing typed is kept when it closes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllocationSheet(
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        content()
    }
}

/** The scrolling column of a sheet, headed by [title]. */
@Composable
internal fun AllocationSheetColumn(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        content()
    }
}

/**
 * "Phần trăm phân bổ" with "%" after it. Below it the error, or else "≈ {số tiền}" of the typed percent (H6: not
 * masked, it comes straight from the field) and [note].
 */
@Composable
internal fun PercentField(
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    approx: BigDecimal?,
    note: String? = null,
) {
    val entered = rememberEnteredMoneyFormatter()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.allocate_percent)) },
        suffix = { Text(stringResource(R.string.allocate_percent_suffix)) },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(AhaRadius.input),
        supportingText = {
            Column {
                if (error != null) {
                    Text(error)
                } else {
                    approx?.let { Text(stringResource(R.string.allocate_approx, entered(it))) }
                    note?.let { Text(it) }
                }
            }
        },
        modifier = Modifier.fillMaxWidth().semantics { if (error != null) error(error) },
    )
}

/** What [percent] of the asset is worth now, or null while the field holds no whole percent. */
internal fun AllocationChoice.amountOf(percent: String): BigDecimal? =
    AllocationRules.parsePercent(percent)?.let { asset.copy(percent = it).amount }

/** The sentence under the field; G-S6's total and the goal's status are never reported on these sheets. */
@Composable
internal fun AllocationError.message(): String? =
    when (this) {
        AllocationError.NotWhole -> stringResource(R.string.allocate_error_whole)
        is AllocationError.Exceeds -> stringResource(R.string.allocate_error_exceeds, free)
        AllocationError.StoppedCannotGrow -> stringResource(R.string.allocation_stopped_note)
        AllocationError.TotalExceeds, AllocationError.GoalNotActive -> null
    }
