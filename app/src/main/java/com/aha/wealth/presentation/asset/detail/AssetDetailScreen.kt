package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.core.designsystem.AmountLarge
import com.aha.wealth.core.designsystem.MoneyFormatter
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.categoryLabelRes
import com.aha.wealth.presentation.asset.labelRes
import java.util.Locale

class AssetDetailActions(
    val onBack: () -> Unit,
    val onOpenPlatform: (platformId: String) -> Unit,
    val onEdit: (assetId: String) -> Unit,
    val onStop: () -> Unit,
    val onConfirmStop: () -> Unit,
    val onReopen: () -> Unit,
    val onDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDialog: () -> Unit,
)

@Composable
fun AssetDetailRoute(
    onBack: () -> Unit,
    onOpenPlatform: (platformId: String) -> Unit,
    onEdit: (assetId: String) -> Unit,
    viewModel: AssetDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val missing = state == AssetDetailUiState.Missing
    LaunchedEffect(missing) { if (missing) onBack() }
    AssetDetailScreen(
        state = state,
        dialog = dialog,
        actions =
            AssetDetailActions(
                onBack = onBack,
                onOpenPlatform = onOpenPlatform,
                onEdit = onEdit,
                onStop = viewModel::requestStop,
                onConfirmStop = viewModel::confirmStop,
                onReopen = viewModel::reopen,
                onDelete = viewModel::requestDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDialog = viewModel::dismissDialog,
            ),
    )
}

@Composable
fun AssetDetailScreen(
    state: AssetDetailUiState,
    actions: AssetDetailActions,
    modifier: Modifier = Modifier,
    dialog: AssetDetailDialog? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        AhaTopAppBar(
            title = "",
            onBack = actions.onBack,
            actions = { if (state is AssetDetailUiState.Loaded) AssetDetailMenu(state.detail, actions) },
        )
        if (state is AssetDetailUiState.Loaded) {
            AssetDetailContent(state.detail, actions)
            AssetDetailDialogHost(dialog, state.detail, actions)
        }
    }
}

@Composable
private fun AssetDetailContent(
    detail: AssetDetail,
    actions: AssetDetailActions,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        if (detail.asset.status == AssetStatus.STOPPED) StoppedBanner(actions.onReopen)
        AssetHeader(detail)
        AssetStats(detail)
        ValuationHistory(detail)
        AssetInfo(detail, actions.onOpenPlatform)
    }
}

@Composable
private fun StoppedBanner(onReopen: () -> Unit) {
    val title = stringResource(R.string.asset_stopped_banner_title)
    val body = stringResource(R.string.asset_stopped_banner_body)
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.padding(
                    start = AhaSpace.lg,
                    end = AhaSpace.xs,
                    top = AhaSpace.xs,
                    bottom = AhaSpace.xs,
                ),
        ) {
            Text(
                text =
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title) }
                        append(" ")
                        append(body)
                    },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = AhaSpace.sm),
            )
            TextButton(onClick = onReopen) { Text(stringResource(R.string.asset_reopen)) }
        }
    }
}

@Composable
private fun AssetHeader(detail: AssetDetail) {
    val asset = detail.asset
    Column(
        modifier = Modifier.padding(top = AhaSpace.xs, bottom = AhaSpace.sm),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        ) {
            Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(asset.categoryId), CircleShape))
            Text(
                text =
                    stringResource(
                        R.string.asset_detail_subtitle,
                        stringResource(categoryLabelRes(asset.categoryId)),
                        detail.platformName,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = asset.name,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        MoneyText(
            amount = detail.current.value,
            style = AmountLarge,
            modifier = Modifier.padding(top = AhaSpace.sm),
        )
        Text(
            text = valuationLine(detail),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun valuationLine(detail: AssetDetail): String {
    val current = detail.current
    val date = AssetFormat.date(current.valuationDate)
    val source = stringResource(current.source.labelRes).lowercase(Locale.forLanguageTag("vi-VN"))
    val unitPrice = current.unitPrice
    val unit = detail.asset.unit
    return if (detail.asset.valuationMethod == ValuationMethod.QUANTITY_PRICE && unitPrice != null && unit != null) {
        stringResource(
            R.string.asset_detail_valuation_unit,
            MoneyFormatter.formatVnd(unitPrice),
            stringResource(unit.labelRes),
            date,
            source,
        )
    } else {
        stringResource(R.string.asset_detail_valuation_total, date, source)
    }
}

@Composable
private fun AssetStats(detail: AssetDetail) {
    val asset = detail.asset
    val quantity = detail.current.quantity
    val unit = asset.unit
    val tiles =
        buildList<Pair<String, @Composable () -> Unit>> {
            if (asset.valuationMethod == ValuationMethod.QUANTITY_PRICE && quantity != null && unit != null) {
                val text =
                    stringResource(
                        R.string.asset_detail_quantity_value,
                        AssetFormat.quantity(quantity),
                        stringResource(unit.labelRes),
                    )
                add(stringResource(R.string.asset_detail_quantity) to { StatValue(text) })
            }
            detail.averageCost?.let {
                add(stringResource(R.string.asset_detail_average_cost) to { MoneyText(it, style = statStyle()) })
            }
            asset.costBasis?.let {
                add(stringResource(R.string.asset_detail_cost_basis) to { MoneyText(it, style = statStyle()) })
            }
        }
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                row.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun statStyle() = MaterialTheme.typography.titleMedium

@Composable
private fun StatValue(text: String) {
    Text(text = text, style = statStyle())
}

@Composable
private fun StatTile(
    label: String,
    value: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AhaSpace.lg, vertical = AhaSpace.md),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            value()
        }
    }
}
