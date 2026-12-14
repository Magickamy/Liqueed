package com.kamyab.liquidglass.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Design tokens shared by Liqueed components.
 *
 * `blurStrength` is normalized from 0 to 1. Inside [com.kamyab.liquidglass.core.LiquidGlassBackdrop],
 * it controls backdrop blur up to 24.dp on Android 12+; without a provider or on older devices,
 * the library falls back to its translucent renderer. `refractionStrength` controls the first AGSL backdrop-displacement pass on Android 13+.
 * That pass currently approximates surfaces as rounded rectangles; older Android versions
 * retain the blur/translucent fallback.
 */
data class LiquidGlassTokens(
    val tint: Color = Color(0xFFB9D7FF),
    val highlight: Color = Color.White,
    val edge: Color = Color.White.copy(alpha = 0.58f),
    val shadow: Color = Color(0xFF07152D).copy(alpha = 0.32f),
    val radius: Dp = 28.dp,
    val blurStrength: Float = 0.22f,
    val refractionStrength: Float = 0.35f,
    val borderWidth: Dp = 1.dp,
    val surfaceAlpha: Float = 0.20f,
    val elevation: Dp = 16.dp,
) {
    init {
        require(blurStrength.isFinite() && blurStrength in 0f..1f) {
            "blurStrength must be a finite value between 0 and 1."
        }
        require(refractionStrength.isFinite() && refractionStrength in 0f..1f) {
            "refractionStrength must be a finite value between 0 and 1."
        }
        require(surfaceAlpha.isFinite() && surfaceAlpha in 0f..1f) {
            "surfaceAlpha must be a finite value between 0 and 1."
        }
        require(radius.value.isFinite() && radius.value >= 0f) {
            "radius must be finite and non-negative."
        }
        require(borderWidth.value.isFinite() && borderWidth.value >= 0f) {
            "borderWidth must be finite and non-negative."
        }
        require(elevation.value.isFinite() && elevation.value >= 0f) {
            "elevation must be finite and non-negative."
        }
    }
}

object LiquidGlassPresets {
    val Clear = LiquidGlassTokens(
        tint = Color(0xFFD8E9FF),
        blurStrength = 0.08f,
        surfaceAlpha = 0.12f,
    )

    val Frosted = LiquidGlassTokens(
        tint = Color(0xFFB8CFFF),
        blurStrength = 0.30f,
        surfaceAlpha = 0.26f,
    )

    val Aurora = LiquidGlassTokens(
        tint = Color(0xFFB7A7FF),
        highlight = Color(0xFFFFE6F5),
        edge = Color(0xFFDCEBFF).copy(alpha = 0.72f),
        blurStrength = 0.22f,
        refractionStrength = 0.52f,
        surfaceAlpha = 0.22f,
    )

    val Smoke = LiquidGlassTokens(
        tint = Color(0xFF17243A),
        highlight = Color(0xFFE5F1FF),
        surfaceAlpha = 0.38f,
    )
}

/** Named style wrapper for readable call sites. */
object LiquidGlassStyle {
    val Clear = LiquidGlassPresets.Clear
    val Frosted = LiquidGlassPresets.Frosted
    val Aurora = LiquidGlassPresets.Aurora
    val Smoke = LiquidGlassPresets.Smoke
}
