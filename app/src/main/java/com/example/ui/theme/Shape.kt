package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive shape scale with clean, generous outer corners.
 */
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Corner radii and tight gap token matching the Dayfall grouped Settings card aesthetic.
 */
object ExpressiveSegmentedShapes {
    val OuterRadius = 26.dp
    val InnerRadius = 6.dp
    val GroupedGap = 2.5.dp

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
