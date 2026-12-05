package com.aha.wealth.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

val AhaShapes =
    Shapes(
        extraSmall = RoundedCornerShape(AhaRadius.xs),
        small = RoundedCornerShape(AhaRadius.sm),
        medium = RoundedCornerShape(AhaRadius.md),
        large = RoundedCornerShape(AhaRadius.lg),
        extraLarge = RoundedCornerShape(AhaRadius.bottomSheet),
    )
