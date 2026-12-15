package com.kamyab.liquidglass.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/** Shared motion recipes; use the same timing language across independent components. */
object LiquidGlassMotion {
    val StandardEasing = CubicBezierEasing(.2f, .8f, .2f, 1f)
    fun <T> morph(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
    fun <T> quick(): FiniteAnimationSpec<T> = tween(durationMillis = 180, easing = StandardEasing)
    fun <T> settle(): FiniteAnimationSpec<T> = tween(durationMillis = 420, easing = StandardEasing)
}

/**
 * Jelly-like press feedback: the surface widens and flattens while pressed, and a low-damped
 * spring makes it overshoot (briefly tall and narrow) before settling on release.
 */
fun Modifier.liquidPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val amount by animateFloatAsState(
        targetValue = if (enabled && pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "liquidPress",
    )
    graphicsLayer {
        scaleX = 1f + 0.055f * amount
        scaleY = 1f - 0.075f * amount
    }
}
