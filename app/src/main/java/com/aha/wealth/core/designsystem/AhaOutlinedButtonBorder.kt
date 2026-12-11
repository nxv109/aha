package com.aha.wealth.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.SolidColor

/** M3's outlined-button border width with the colour pinned to `outline`, as the tokens ask and as an outlined field draws it. */
@Composable
fun ahaOutlinedButtonBorder(): BorderStroke =
    ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = SolidColor(MaterialTheme.colorScheme.outline))
