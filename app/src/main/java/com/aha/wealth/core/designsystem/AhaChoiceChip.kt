package com.aha.wealth.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign

/**
 * The prototype's pill for picking one of a few options (period, platform, unit, transaction type): `primary` with
 * `onPrimary` text when selected, an `outline` border otherwise. Put a row of them in a `selectableGroup()`.
 */
@Composable
fun AhaChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AhaRadius.full)
    val colors = MaterialTheme.colorScheme
    val look =
        if (selected) {
            Modifier.background(colors.primary, shape)
        } else {
            // M3's outlined-button border width, with the colour pinned to `outline` as the tokens ask.
            Modifier.border(
                ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = SolidColor(colors.outline)),
                shape,
            )
        }
    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = AhaSize.chip)
                .then(look)
                .clip(shape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimary else colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = AhaSpace.lg),
        )
    }
}
