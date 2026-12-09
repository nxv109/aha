package com.aha.wealth.presentation.csvimport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberMoneyFormatter

/** I-S2: the picked file, rows with errors first; saving is offered only when no row has an error (C7). */
@Composable
fun ImportPreviewContent(
    step: ImportStep.Preview,
    isBusy: Boolean,
    onPickAgain: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = step.preview
    val money = rememberMoneyFormatter()
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding =
                PaddingValues(
                    start = AhaSpace.screenPadding,
                    top = AhaSpace.sm,
                    end = AhaSpace.screenPadding,
                    bottom = AhaSpace.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
                    if (step.fileName.isNotEmpty()) Text(step.fileName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text =
                            stringResource(
                                R.string.import_summary,
                                preview.rows.size,
                                preview.errorCount,
                                preview.newPlatforms.size,
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                if (preview.isReady) {
                    Strip(
                        text =
                            stringResource(
                                R.string.import_ready_strip,
                                preview.rows.size,
                                money(preview.total),
                            ),
                        container = MaterialTheme.colorScheme.surfaceContainer,
                        content = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    Strip(
                        text = stringResource(R.string.import_errors_strip),
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            items(preview.rows, key = { it.line }) { ImportRowItem(it) }
        }
        Button(
            onClick = if (preview.isReady) onImport else onPickAgain,
            enabled = !isBusy,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.md)
                    .height(AhaSize.buttonHeight),
        ) {
            Text(
                if (preview.isReady) {
                    stringResource(R.string.import_commit, preview.rows.size)
                } else {
                    stringResource(R.string.import_pick_again)
                },
            )
        }
    }
}

@Composable
private fun Strip(
    text: String,
    container: Color,
    content: Color,
) {
    Card(
        shape = RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = AhaSpace.lg, vertical = AhaSpace.md),
        )
    }
}
