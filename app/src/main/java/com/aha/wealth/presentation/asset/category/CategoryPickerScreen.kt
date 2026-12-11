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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.StepNavigation
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.platform.list.DashedAddButton

@Composable
fun CategoryPickerRoute(
    onPick: (categoryId: String) -> Unit,
    onClose: () -> Unit,
    onAddCategory: () -> Unit,
    onManageCategories: () -> Unit,
    viewModel: CategoryPickerViewModel = hiltViewModel(),
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    CategoryPickerScreen(
        categories = categories,
        onPick = onPick,
        onClose = onClose,
        onAddCategory = onAddCategory,
        onManageCategories = onManageCategories,
    )
}

@Composable
fun CategoryPickerScreen(
    categories: List<AssetCategory>,
    onPick: (categoryId: String) -> Unit,
    onClose: () -> Unit,
    onAddCategory: () -> Unit,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AhaStepScaffold(
        title = stringResource(R.string.asset_picker_title),
        onNavigate = onClose,
        modifier = modifier,
        progress = StepProgress(stringResource(R.string.asset_add_step, 1), step = 1, count = 4),
        navigation = StepNavigation.CLOSE,
        actions = { TextButton(onClick = onManageCategories) { Text(stringResource(R.string.category_manage)) } },
        bottomBar = {
            Text(
                text = stringResource(R.string.asset_picker_footer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight).wrapContentHeight(),
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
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
            categories.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
                ) {
                    row.forEach { category ->
                        CategoryCard(
                            category,
                            onClick = { onPick(category.id) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            DashedAddButton(text = stringResource(R.string.category_new), onClick = onAddCategory)
        }
    }
}

@Composable
private fun CategoryCard(
    category: AssetCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categoryId = category.id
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
            Text(text = category.label(), style = MaterialTheme.typography.titleSmall)
            Text(
                text =
                    stringResource(
                        if (category.isDefault) categoryHintRes(categoryId) else R.string.asset_category_hint_custom,
                    ),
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
