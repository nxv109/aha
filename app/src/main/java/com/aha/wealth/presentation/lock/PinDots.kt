package com.aha.wealth.presentation.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.lock.PinRules
import kotlin.math.roundToInt

private const val SHAKE_STEP_MS = 50
private val SHAKE_STEPS = listOf(-1f, 1f, -0.6f, 0.6f, 0f)

/** The six dots of a PIN entry: filled for a digit typed, outlined for one to come. Shakes when [errorCount] grows. */
@Composable
fun PinDots(
    entered: Int,
    modifier: Modifier = Modifier,
    errorCount: Int = 0,
) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(errorCount) {
        if (errorCount > 0) SHAKE_STEPS.forEach { shake.animateTo(it, tween(SHAKE_STEP_MS)) }
    }
    val description = stringResource(R.string.lock_pin_dots_description, entered, PinRules.LENGTH)
    val filled = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.outline
    Row(
        modifier =
            modifier
                .offset { IntOffset((shake.value * AhaSpace.sm.toPx()).roundToInt(), 0) }
                .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(PinRules.LENGTH) { index ->
            val dot = Modifier.size(AhaSpace.lg).clip(CircleShape)
            Box(if (index < entered) dot.background(filled) else dot.border(AhaSpace.xxs, empty, CircleShape))
        }
    }
}
