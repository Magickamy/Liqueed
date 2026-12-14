package com.kamyab.liquidglass.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Design tokens shared by all Liquid Glass components. */
data class LiquidGlassTokens(
    val tint: Color = Color(0xFFB9D7FF),
    val highlight: Color = Color.White,
    val edge: Color = Color.White.copy(alpha = .58f),
    val shadow: Color = Color(0xFF07152D).copy(alpha = .32f),
    val radius: Dp = 28.dp,
    /** Visual intensity hint; not a promise of physical backdrop blur. */
    val blurStrength: Float = .22f,
    /** Reserved renderer hint for future refraction implementations. */
    val refractionStrength: Float = .35f,
    val borderWidth: Dp = 1.dp,
    val surfaceAlpha: Float = .20f,
    val elevation: Dp = 16.dp,
) {
    init {
        require(blurStrength in 0f..1f)
        require(refractionStrength in 0f..1f)
        require(surfaceAlpha in 0f..1f)
    }
}

object LiquidGlassPresets {
    val Clear = LiquidGlassTokens(tint = Color(0xFFD8E9FF), blurStrength = .08f, surfaceAlpha = .12f)
    val Frosted = LiquidGlassTokens(tint = Color(0xFFB8CFFF), blurStrength = .30f, surfaceAlpha = .26f)
    val Aurora = LiquidGlassTokens(
        tint = Color(0xFFB7A7FF), highlight = Color(0xFFFFE6F5),
        edge = Color(0xFFDCEBFF).copy(alpha = .72f), blurStrength = .22f,
        refractionStrength = .52f, surfaceAlpha = .22f,
    )
    val Smoke = LiquidGlassTokens(tint = Color(0xFF17243A), highlight = Color(0xFFE5F1FF), surfaceAlpha = .38f)
}

/** Named style wrapper for readable call sites. */
object LiquidGlassStyle {
    val Clear = LiquidGlassPresets.Clear
    val Frosted = LiquidGlassPresets.Frosted
    val Aurora = LiquidGlassPresets.Aurora
    val Smoke = LiquidGlassPresets.Smoke
}
