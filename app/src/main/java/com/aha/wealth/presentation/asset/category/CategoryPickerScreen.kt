package com.aha.wealth.presentation.asset.category

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.categoryLabelRes

@Composable
fun CategoryPickerScreen(
    onPick: (categoryId: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        AhaTopAppBar(
            title = stringResource(R.string.asset_picker_title),
            onBack = onClose,
            navigationIcon = Icons.Filled.Close,
            navigationLabel = stringResource(R.string.navigate_close),
        )
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xxl),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        ) {
            Text(
                text = stringResource(R.string.asset_picker_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = AhaSpace.sm),
            )
            DefaultAssetCategories.all.map { it.id }.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
                ) {
                    row.forEach { id ->
                        CategoryCard(id, onClick = { onPick(id) }, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    categoryId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(AhaRadius.card),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(categoryId), CircleShape))
            Text(text = stringResource(categoryLabelRes(categoryId)), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(categoryHintRes(categoryId)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@StringRes
private fun categoryHintRes(categoryId: String): Int =
    when (categoryId) {
        "cash" -> R.string.asset_category_hint_cash
        "deposit" -> R.string.asset_category_hint_deposit
        "gold" -> R.string.asset_category_hint_gold
        "stock" -> R.string.asset_category_hint_stock
        "etf" -> R.string.asset_category_hint_etf
        "fund" -> R.string.asset_category_hint_fund
        "bond" -> R.string.asset_category_hint_bond
        "real_estate" -> R.string.asset_category_hint_real_estate
        else -> R.string.asset_category_hint_other
    }
