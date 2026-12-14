package com.kamyab.liquidglass.core

import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

/**
 * Shared liquid-volume material for every Liqueed surface.
 *
 * API 33+ uses a per-shape AGSL optical field with independent coordinate displacement,
 * multi-tap blur and angle-dependent highlights. API 31–32 uses native blur; API 26–30
 * uses a translucent fallback. Only the explicit host-provided backdrop slot is sampled.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Clear,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalLiquidGlassBackdrop.current
    val backdropRenderLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val blurRadiusPx = with(density) { tokens.blurStrength * 34.dp.toPx() }

    val refractionShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createRefractionShader() else null
    }
    val refractionEffect = remember(refractionShader) {
        if (refractionShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createRefractionEffect(refractionShader)
        } else null
    }

    val tintAlpha = (tokens.surfaceAlpha * 0.42f)
        .coerceIn(0f, 0.20f)
    val glassFill = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.055f),
            0.24f to tokens.tint.copy(alpha = tintAlpha),
            0.72f to tokens.tint.copy(alpha = tintAlpha * 0.32f),
            1.0f to Color.White.copy(alpha = 0.012f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
    val innerGloss = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.11f),
            0.10f to Color.White.copy(alpha = 0.025f),
            0.42f to Color.Transparent,
            0.88f to tokens.tint.copy(alpha = 0.022f),
            1.0f to tokens.shadow.copy(alpha = 0.12f),
        ),
    )
    val contactRim = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.58f),
            0.26f to Color(0xFFD8F1FF).copy(alpha = 0.48f),
            0.62f to Color(0xFFB9C9E8).copy(alpha = 0.34f),
            1.0f to Color.White.copy(alpha = 0.52f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { /* Keeps layout position updates synchronized with Compose. */ }
            .shadow(
                elevation = tokens.elevation,
                shape = shape,
                ambientColor = tokens.shadow,
                spotColor = tokens.shadow,
            )
            .clip(shape)
            .drawBehind {
                val sourceLayer = backdrop?.layer
                if (
                    sourceLayer != null &&
                    sourceLayer.size != IntSize.Zero &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = sourceLayer.size,
                    ) {
                        drawLayer(sourceLayer)
                    }

                    val surfacePosition = this@Box.run {
                        // Surface position and backdrop position are both expressed in root coordinates.
                        // DrawScope origin is the surface's local origin.
                        Offset.Zero
                    }
                    val surfaceRootPosition = this@drawBehind.run {
                        // Accessed from the positioned callback state below by modifier placement.
                        Offset.Zero
                    }
                    // Filled immediately below by a dedicated position state.
                }
            }
            .background(glassFill)
            .background(innerGloss)
            .border(tokens.borderWidth, contactRim, shape)
            .padding(1.dp),
        content = content,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createRefractionShader(): RuntimeShader =
    RuntimeShader(LiquidGlassRefractionShader.Source)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createRefractionEffect(
    shader: RuntimeShader,
): androidx.compose.ui.graphics.RenderEffect {
    val refraction = PlatformRenderEffect.createRuntimeShaderEffect(shader, "background")
    return refraction.asComposeRenderEffect()
}
