package com.aha.wealth.presentation.asset.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.asset.labelRes
import java.math.BigDecimal

/** S6c "Xem lại và lưu", step 4/4 of the add flow: what will be saved and what it does to the total. */
@Composable
internal fun AddAssetReview(
    state: AssetFormUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    AhaStepScaffold(
        title = stringResource(R.string.asset_review_title),
        onNavigate = onBack,
        modifier = modifier,
        progress = StepProgress(stringResource(R.string.asset_add_step, 4), step = 4, count = 4),
        bottomBar = {
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight),
            ) { Text(stringResource(R.string.asset_review_save)) }
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xl),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
        ) {
            SummaryCard(reviewRows(state))
            ImpactCard(state.totalBefore ?: BigDecimal.ZERO, state.addedValue ?: BigDecimal.ZERO)
        }
    }
}

@Composable
private fun reviewRows(state: AssetFormUiState): List<Pair<String, String>> {
    val draft = state.draft
    val money = rememberMoneyFormatter()
    val unit = draft.unit?.let { stringResource(it.labelRes) }.orEmpty()
    val platform =
        state.platforms
            .firstOrNull { it.id == draft.platformId }
            ?.name
            .orEmpty()
    return buildList {
        add(stringResource(R.string.asset_review_category) to state.category?.label().orEmpty())
        add(stringResource(R.string.asset_review_name) to NameNormalizer.displayName(draft.name))
        add(stringResource(R.string.asset_review_platform) to platform)
        if (draft.valuationMethod == ValuationMethod.QUANTITY_PRICE) {
            DecimalInput.parse(draft.quantity)?.let {
                add(
                    stringResource(R.string.asset_form_quantity) to
                        stringResource(R.string.asset_review_quantity, AssetFormat.quantity(it), unit),
                )
            }
            val priceLabel =
                if (state.categoryId == "fund") {
                    stringResource(R.string.asset_form_current_unit_price_fund)
                } else {
                    stringResource(R.string.asset_form_current_unit_price, unit)
                }
            DecimalInput.parse(draft.unitPrice)?.let { add(priceLabel to money(it)) }
        }
        state.addedValue?.let { add(stringResource(R.string.asset_form_current_value) to money(it)) }
        add(
            stringResource(R.string.asset_review_date) to
                stringResource(R.string.asset_review_date_value, AssetFormat.date(draft.valuationDate)),
        )
        DecimalInput.parse(draft.costBasis)?.let { add(stringResource(R.string.asset_review_cost_basis) to money(it)) }
        val shares = state.goals.choices.mapNotNull { goal -> state.goals.percents[goal.id]?.let { goal.name to it } }
        val goalLines = shares.map { (name, percent) -> stringResource(R.string.asset_review_goal_line, name, percent) }
        add(
            stringResource(R.string.asset_review_goals) to
                goalLines.joinToString("\n").ifEmpty { stringResource(R.string.asset_review_no_goal) },
        )
    }
}

@Composable
private fun SummaryCard(rows: List<Pair<String, String>>) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(AhaRadius.card))
            .padding(horizontal = AhaSpace.cardPadding, vertical = AhaSpace.xs),
    ) {
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = AhaSpace.md),
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.lg),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ImpactCard(
    totalBefore: BigDecimal,
    added: BigDecimal,
) {
    val money = rememberMoneyFormatter()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(AhaRadius.card))
                .padding(AhaSpace.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        Text(stringResource(R.string.asset_review_impact), style = MaterialTheme.typography.titleSmall)
        Text(
            text = stringResource(R.string.asset_review_total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.asset_review_total_change, money(totalBefore), money(totalBefore + added)),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.asset_review_increase, money(added)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = AhaTheme.extendedColors.gain,
        )
    }
}
