package com.aha.wealth.presentation.csvimport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace

/** I-S1: the three steps, from the template to picking the filled file, and the note under them. */
@Composable
fun ImportGuide(
    isBusy: Boolean,
    onSaveTemplate: () -> Unit,
    onPickFile: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = AhaSpace.screenPadding,
                    top = AhaSpace.sm,
                    end = AhaSpace.screenPadding,
                    bottom = AhaSpace.xl,
                ),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
    ) {
        Card(
            shape = RoundedCornerShape(AhaRadius.card),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(AhaSpace.cardPadding),
                verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
            ) {
                GuideStep(1, stringResource(R.string.import_step_template)) {
                    OutlinedButton(
                        onClick = onSaveTemplate,
                        enabled = !isBusy,
                        modifier = Modifier.height(AhaSize.buttonHeight),
                    ) {
                        Text(stringResource(R.string.import_template_button))
                    }
                }
                GuideStep(2, stringResource(R.string.import_step_save))
                GuideStep(3, stringResource(R.string.import_step_pick)) {
                    Button(
                        onClick = onPickFile,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
                    ) {
                        Text(stringResource(R.string.import_pick_button))
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.import_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AhaSpace.xs),
        )
    }
}

@Composable
private fun GuideStep(
    number: Int,
    text: String,
    action: @Composable () -> Unit = {},
) {
    Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.md)) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            action()
        }
    }
}
