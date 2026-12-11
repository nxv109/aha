package com.aha.wealth.presentation.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.common.TextSearch
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.core.designsystem.StepNavigation
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.labelRes

/** TX-S0 "Chọn tài sản", step 1/3 of a new transaction from S0 (F-013 rev 3): the tracked assets, searchable. */
@Composable
internal fun ChooseAssetStep(
    items: List<AssetListItem>,
    onPick: (assetId: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    var query by rememberSaveable { mutableStateOf("") }
    val shown = items.filter { TextSearch.matches(query, it.asset.name, it.platformName) }
    AhaStepScaffold(
        title = stringResource(R.string.transaction_asset_picker_title),
        onNavigate = onClose,
        modifier = modifier,
        progress = StepProgress(stringResource(R.string.transaction_step, 1), step = 1, count = 3),
        navigation = StepNavigation.CLOSE,
        bottomBar = {
            Text(
                text = stringResource(R.string.transaction_choose_footer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight).padding(top = AhaSpace.md),
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xl),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
        ) {
            val label = stringResource(R.string.transaction_choose_search)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.transaction_asset_picker_search)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(AhaRadius.full),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
            if (shown.isEmpty()) {
                Text(
                    text = stringResource(R.string.transaction_asset_picker_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(AhaRadius.card)),
                ) {
                    shown.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ChoiceRow(item, onClick = { onPick(item.asset.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    item: AssetListItem,
    onClick: () -> Unit,
) {
    val quantity = item.current.quantity
    val unit = item.asset.unit
    val holding =
        if (quantity != null && unit != null) {
            stringResource(
                R.string.transaction_choose_quantity,
                AssetFormat.quantity(quantity),
                stringResource(unit.labelRes),
            )
        } else {
            stringResource(R.string.transaction_choose_balance)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .heightIn(min = AhaSize.inputHeight)
                .padding(horizontal = AhaSpace.cardPadding, vertical = AhaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(item.asset.categoryId), CircleShape))
        Column(Modifier.weight(1f)) {
            Text(item.asset.name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = item.platformName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(item.current.value, style = MaterialTheme.typography.labelLarge)
            Text(
                holding,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
