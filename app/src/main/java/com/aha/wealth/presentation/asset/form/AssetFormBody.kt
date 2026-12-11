package com.aha.wealth.presentation.asset.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.ValuationMethod

@Composable
internal fun AssetFormBody(
    state: AssetFormUiState,
    actions: AssetFormActions,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft = state.draft
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        if (state.categories.size > 1) {
            CategoryChooser(state.category, state.categories, actions.onCategoryChange)
        } else {
            CategoryLine(state.category, Modifier.padding(bottom = AhaSpace.sm))
        }
        state.errors.messageFor(AssetField.CATEGORY)?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        AssetTextField(
            value = draft.name,
            onValueChange = actions.onNameChange,
            label = stringResource(R.string.asset_form_name),
            placeholder = stringResource(namePlaceholderRes(state.category)),
            error = state.errors.messageFor(AssetField.NAME),
            maxCount = AssetValidation.NAME_MAX_LENGTH,
        )
        PlatformChips(
            platforms = state.platforms,
            selectedId = draft.platformId,
            onSelect = actions.onPlatformChange,
            onAddPlatform = actions.onAddPlatform,
            error = state.errors.messageFor(AssetField.PLATFORM),
        )
        if (state.isEdit) {
            EditValuationFields(state, actions)
        } else {
            if (state.canChangeMethod) MethodSelector(draft.valuationMethod, actions.onMethodChange)
            if (draft.valuationMethod == ValuationMethod.QUANTITY_PRICE) {
                QuantityPriceFields(state, actions)
            } else {
                AssetTextField(
                    value = draft.totalValue,
                    onValueChange = actions.onTotalValueChange,
                    label = stringResource(amountLabelRes(state.categoryId)),
                    error = state.errors.messageFor(AssetField.AMOUNT),
                    numeric = NumericInput.AMOUNT,
                    modifier = Modifier.padding(top = AhaSpace.sm),
                )
            }
            if (state.asksForCostBasis) CostBasisSection(state, actions)
            DateField(
                draft.valuationDate,
                state.errors.messageFor(AssetField.DATE),
                onClick = onPickDate,
            )
        }
        MoreSection(state, actions)
    }
}
