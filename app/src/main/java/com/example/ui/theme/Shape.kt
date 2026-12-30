package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive shape scale with bolder, rounder corner geometry.
 */
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/**
 * Helper corner shapes for Material 3 Expressive segmented setting lists.
 */
object ExpressiveSegmentedShapes {
    private val OuterRadius = 24.dp
    private val InnerRadius = 6.dp

    val top = RoundedCornerShape(
        topStart = OuterRadius,
        topEnd = OuterRadius,
        bottomStart = InnerRadius,
        bottomEnd = InnerRadius
    )
    val middle = RoundedCornerShape(InnerRadius)
    val bottom = RoundedCornerShape(
        topStart = InnerRadius,
        topEnd = InnerRadius,
        bottomStart = OuterRadius,
        bottomEnd = OuterRadius
    )
    val single = RoundedCornerShape(OuterRadius)
}
