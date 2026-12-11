package com.aha.wealth.presentation.platform.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace

@Composable
internal fun GroupedRow(
    index: Int,
    count: Int,
    content: @Composable () -> Unit,
) {
    val top = if (index == 0) AhaRadius.card else 0.dp
    val bottom = if (index == count - 1) AhaRadius.card else 0.dp
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
    ) {
        Column {
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = AhaSpace.lg),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            content()
        }
    }
}

@Composable
internal fun DashedAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(AhaSize.buttonHeight)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    drawRoundRect(
                        color = outline,
                        cornerRadius = CornerRadius(size.height / 2),
                        style =
                            Stroke(
                                width = stroke,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                            ),
                    )
                }.clip(RoundedCornerShape(AhaRadius.button))
                .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.padding(start = AhaSpace.xs),
        )
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
