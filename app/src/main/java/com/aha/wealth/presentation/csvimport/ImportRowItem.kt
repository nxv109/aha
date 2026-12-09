package com.aha.wealth.presentation.csvimport

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.csvimport.PreviewRow
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

/** I-S2: one row of the file, with its line, where it goes, its amount, and every error in `error`. */
@Composable
fun ImportRowItem(
    row: PreviewRow,
    modifier: Modifier = Modifier,
) {
    val hasErrors = row.errors.isNotEmpty()
    val borderWidth = CardDefaults.outlinedCardBorder().width
    Card(
        shape = RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (hasErrors) BorderStroke(borderWidth, MaterialTheme.colorScheme.error) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            Text(
                text = stringResource(R.string.import_row_line, row.line),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (row.name.isNotEmpty()) {
                Text(
                    row.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.import_row_place, row.categoryName, row.platformName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (row.isNewPlatform) NewTag()
            }
            RowAmount(row)
            row.errors.forEach {
                Text(
                    rowErrorText(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun RowAmount(row: PreviewRow) {
    val quantity = row.quantity
    val unit = row.unit
    val price = row.unitPrice
    val money = rememberMoneyFormatter()
    when {
        quantity != null && unit != null && price != null -> {
            Text(
                text =
                    stringResource(
                        R.string.import_row_quantity,
                        AssetFormat.quantity(quantity),
                        stringResource(unit.labelRes),
                        money(price),
                    ),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        row.value != null -> {
            MoneyText(row.value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun NewTag() {
    Surface(
        shape = RoundedCornerShape(AhaRadius.full),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = stringResource(R.string.import_row_new),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = AhaSpace.sm, vertical = AhaSpace.xxs),
        )
    }
}
