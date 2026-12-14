package com.kamyab.liquidglass.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Design tokens shared by Liqueed components.
 *
 * Intensity values are normalized to 0..1. On Android 13+ the optical values drive the shared
 * AGSL material field; older Android versions retain the documented blur/translucent fallback.
 */
data class LiquidGlassTokens(
    val tint: Color = Color(0xFFB9D7FF),
    val highlight: Color = Color.White,
    val edge: Color = Color(0xFFBCEBFF).copy(alpha = 0.72f),
    val shadow: Color = Color(0xFF07152D).copy(alpha = 0.32f),
    val radius: Dp = 28.dp,
    val blurStrength: Float = 0.22f,
    val refractionStrength: Float = 0.35f,
    val borderWidth: Dp = 1.dp,
    val surfaceAlpha: Float = 0.20f,
    val elevation: Dp = 16.dp,
    val chromaticAberration: Float = 0.32f,
    val iridescence: Float = 0.42f,
    val opticalThickness: Float = 0.62f,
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
        require(chromaticAberration.isFinite() && chromaticAberration in 0f..1f) {
            "chromaticAberration must be a finite value between 0 and 1."
        }
        require(iridescence.isFinite() && iridescence in 0f..1f) {
            "iridescence must be a finite value between 0 and 1."
        }
        require(opticalThickness.isFinite() && opticalThickness in 0f..1f) {
            "opticalThickness must be a finite value between 0 and 1."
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
        blurStrength = 0.04f,
        refractionStrength = 0.62f,
        chromaticAberration = 0.34f,
        iridescence = 0.28f,
        opticalThickness = 0.56f,
        surfaceAlpha = 0.10f,
    )

    val Frosted = LiquidGlassTokens(
        tint = Color(0xFFB8CFFF),
        blurStrength = 0.30f,
        refractionStrength = 0.28f,
        chromaticAberration = 0.12f,
        iridescence = 0.16f,
        opticalThickness = 0.44f,
        surfaceAlpha = 0.20f,
    )

    val Aurora = LiquidGlassTokens(
        tint = Color(0xFF8EB9F2),
        highlight = Color(0xFFFFE6F5),
        edge = Color(0xFFB8E9FF).copy(alpha = 0.84f),
        blurStrength = 0.10f,
        refractionStrength = 0.82f,
        chromaticAberration = 0.72f,
        iridescence = 0.82f,
        opticalThickness = 0.86f,
        surfaceAlpha = 0.12f,
    )

    val Smoke = LiquidGlassTokens(
        tint = Color(0xFF17243A),
        highlight = Color(0xFFE5F1FF),
        edge = Color(0xFFC6D9F0).copy(alpha = 0.68f),
        blurStrength = 0.18f,
        refractionStrength = 0.38f,
        chromaticAberration = 0.16f,
        iridescence = 0.12f,
        opticalThickness = 0.72f,
        surfaceAlpha = 0.30f,
    )
}

/** Named style wrapper for readable call sites. */
object LiquidGlassStyle {
    val Clear = LiquidGlassPresets.Clear
    val Frosted = LiquidGlassPresets.Frosted
    val Aurora = LiquidGlassPresets.Aurora
    val Smoke = LiquidGlassPresets.Smoke
}
