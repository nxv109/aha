package com.aha.wealth.presentation.asset.form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.label

@Composable
internal fun CategoryLine(
    category: AssetCategory?,
    modifier: Modifier = Modifier,
) {
    val categoryId = category?.id.orEmpty()
    val prefix = stringResource(R.string.asset_form_category)
    val name = category?.label().orEmpty()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        modifier = modifier,
    ) {
        Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(categoryId), CircleShape))
        Text(
            text =
                buildAnnotatedString {
                    append("$prefix ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
internal fun MoreSection(
    state: AssetFormUiState,
    actions: AssetFormActions,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .clickable(role = Role.Button, onClick = actions.onToggleMore),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.asset_form_more),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (state.moreExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
        )
    }
    if (state.moreExpanded) {
        // The add form asks for the cost basis up front instead (CostBasisSection).
        if (state.isEdit) CostBasisField(state, actions)
        AssetTextField(
            value = state.draft.note,
            onValueChange = actions.onNoteChange,
            label = stringResource(R.string.asset_form_note),
            error = state.errors.messageFor(AssetField.NOTE),
            maxCount = AssetValidation.NOTE_MAX_LENGTH,
            singleLine = false,
        )
    }
}

/** The add form's cost basis, between the value and the date, for invested groups only. */
@Composable
internal fun CostBasisSection(
    state: AssetFormUiState,
    actions: AssetFormActions,
) {
    val offer = state.costBasisOffer
    // The question takes the field's own supporting line, so the link sits right under it.
    CostBasisField(state, actions, hint = offer?.let { stringResource(R.string.asset_form_cost_basis_offer_question) })
    if (offer != null) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .heightIn(min = AhaSize.touchTarget)
                    .clickable(role = Role.Button, onClick = actions.onUseValueAsCostBasis)
                    // The field's supporting line is inset by 16dp; the link text lines up with it.
                    .padding(horizontal = AhaSpace.lg),
        ) {
            // F-009 H6: an amount worked out from the form's own fields shows even while amounts are hidden.
            Text(
                text = stringResource(R.string.asset_form_cost_basis_offer, rememberEnteredMoneyFormatter()(offer)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

@Composable
private fun CostBasisField(
    state: AssetFormUiState,
    actions: AssetFormActions,
    hint: String? = null,
) {
    AssetTextField(
        value = state.draft.costBasis,
        onValueChange = actions.onCostBasisChange,
        label = stringResource(R.string.asset_form_cost_basis),
        placeholder = stringResource(R.string.asset_form_cost_basis_hint),
        error = state.errors.messageFor(AssetField.COST_BASIS),
        hint = hint,
        numeric = NumericInput.AMOUNT,
    )
}

@Composable
internal fun DiscardDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.discard_changes_title)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.discard_changes_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.discard_changes_keep_editing))
            }
        },
    )
}
