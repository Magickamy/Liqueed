package com.kamyab.liquidglass.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared tokens for Liqueed's water-like convex glass material.
 * Normalized optical controls are active on Android 13+; earlier versions use the documented
 * native-blur or translucent fallback.
 */
data class LiquidGlassTokens(
    val tint: Color = Color(0xFFB9D7FF),
    val highlight: Color = Color.White,
    val edge: Color = Color(0xFFD8F1FF).copy(alpha = 0.72f),
    val shadow: Color = Color(0xFF07152D).copy(alpha = 0.32f),
    val radius: Dp = 30.dp,
    val blurStrength: Float = 0.18f,
    val refractionStrength: Float = 0.78f,
    val borderWidth: Dp = 0.5.dp,
    val surfaceAlpha: Float = 0.09f,
    val elevation: Dp = 20.dp,
    val chromaticAberration: Float = 0.10f,
    val iridescence: Float = 0.24f,
    val opticalThickness: Float = 0.86f,
    /** Magnification/deformation along the entire capsule perimeter, normalized 0..1. */
    val perimeterLensStrength: Float = 0.82f,
    /** Twists the rim distortion sideways along the perimeter, normalized 0..1 (0 = none). */
    val swirl: Float = 0f,
    /** Diagnostic pass: 0 material, 1 raw, 2 blur, 3 fixed sample shift, 4 lens displacement, 5 shader probe, 6 AGSL brush, 7 solid Compose, 8 synthetic RenderEffect, 9 production shader on synthetic input, 10 captured backdrop, 11 padded backdrop copy, 12 identity RenderEffect. */
    val opticalDebugMode: Float = 0f,
) {
    init {
        require(blurStrength.isFinite() && blurStrength in 0f..1f) { "blurStrength must be between 0 and 1." }
        require(refractionStrength.isFinite() && refractionStrength in 0f..1f) { "refractionStrength must be between 0 and 1." }
        require(surfaceAlpha.isFinite() && surfaceAlpha in 0f..1f) { "surfaceAlpha must be between 0 and 1." }
        require(chromaticAberration.isFinite() && chromaticAberration in 0f..1f) { "chromaticAberration must be between 0 and 1." }
        require(iridescence.isFinite() && iridescence in 0f..1f) { "iridescence must be between 0 and 1." }
        require(opticalThickness.isFinite() && opticalThickness in 0f..1f) { "opticalThickness must be between 0 and 1." }
        require(perimeterLensStrength.isFinite() && perimeterLensStrength in 0f..1f) { "perimeterLensStrength must be between 0 and 1." }
        require(swirl.isFinite() && swirl in 0f..1f) { "swirl must be between 0 and 1." }
        require(opticalDebugMode.isFinite() && opticalDebugMode in 0f..15f) { "opticalDebugMode must be between 0 and 15." }
        require(radius.value.isFinite() && radius.value >= 0f) { "radius must be finite and non-negative." }
        require(borderWidth.value.isFinite() && borderWidth.value >= 0f) { "borderWidth must be finite and non-negative." }
        require(elevation.value.isFinite() && elevation.value >= 0f) { "elevation must be finite and non-negative." }
    }
}

object LiquidGlassPresets {
    val Clear = LiquidGlassTokens(
        tint = Color(0xFFD8E9FF),
        blurStrength = 0.18f,
        refractionStrength = 0.96f,
        chromaticAberration = 0.10f,
        iridescence = 0.24f,
        opticalThickness = 0.96f,
        perimeterLensStrength = 1.0f,
        surfaceAlpha = 0.07f,
        elevation = 20.dp,
    )

    val Frosted = LiquidGlassTokens(
        tint = Color(0xFFB8CFFF),
        blurStrength = 0.42f,
        refractionStrength = 0.48f,
        chromaticAberration = 0.06f,
        iridescence = 0.12f,
        opticalThickness = 0.56f,
        perimeterLensStrength = 0.30f,
        surfaceAlpha = 0.18f,
    )

    val Aurora = LiquidGlassTokens(
        tint = Color(0xFF9BC8F4),
        highlight = Color(0xFFFFF1F8),
        edge = Color(0xFFD5F0FF).copy(alpha = 0.88f),
        blurStrength = 0.18f,
        refractionStrength = 0.96f,
        chromaticAberration = 0.20f,
        iridescence = 0.54f,
        opticalThickness = 0.96f,
        perimeterLensStrength = 1.0f,
        surfaceAlpha = 0.07f,
        elevation = 22.dp,
    )

    val Smoke = LiquidGlassTokens(
        tint = Color(0xFF17243A),
        highlight = Color(0xFFE5F1FF),
        edge = Color(0xFFC6D9F0).copy(alpha = 0.68f),
        blurStrength = 0.32f,
        refractionStrength = 0.58f,
        chromaticAberration = 0.05f,
        iridescence = 0.08f,
        opticalThickness = 0.74f,
        perimeterLensStrength = 0.42f,
        surfaceAlpha = 0.28f,
    )
}

/** Named style wrapper for readable call sites. */
object LiquidGlassStyle {
    val Clear = LiquidGlassPresets.Clear
    val Frosted = LiquidGlassPresets.Frosted
    val Aurora = LiquidGlassPresets.Aurora
    val Smoke = LiquidGlassPresets.Smoke
}
