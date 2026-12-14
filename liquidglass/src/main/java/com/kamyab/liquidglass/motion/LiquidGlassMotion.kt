package com.kamyab.liquidglass.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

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
