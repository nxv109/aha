package com.aha.wealth.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign

/**
 * The prototype's switch between views of the same content ("Nhóm | Nền tảng | Mục tiêu"): a `surfaceContainer`
 * track holding equal options, the selected one a `surface` thumb. One option is always selected.
 */
@Composable
fun <T> AhaSegmentedSwitch(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AhaRadius.full)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(AhaSpace.xs)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = AhaSize.chip)
                        .clip(shape)
                        .background(if (on) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = AhaSpace.sm),
                )
            }
        }
    }
}
