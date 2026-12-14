package com.kamyab.liquidglass.core

import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader as PlatformShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Draws a shared optical glass material.
 *
 * Inside [LiquidGlassBackdrop], Android 13+ uses AGSL for edge-volume refraction, selective
 * chromatic separation and spectral/rim response. Android 12 uses native blur; older versions
 * use the translucent fallback. Only the provider's explicit background slot is sampled.
 *
 * The first optical geometry model approximates [shape] as a rounded rectangle. Arbitrary
 * path-aware normals and physically based multi-layer transmission are not claimed.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Frosted,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalLiquidGlassBackdrop.current
    val backdropRenderLayer = rememberGraphicsLayer()
    val surfacePosition = remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val blurRadiusPx = with(density) { tokens.blurStrength * 24.dp.toPx() }

    val refractionShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createRefractionShader() else null
    }
    val refractionEffect = remember(refractionShader, blurRadiusPx) {
        if (refractionShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createRefractionEffect(refractionShader, blurRadiusPx)
        } else null
    }

    val tintAlpha = (tokens.surfaceAlpha * 0.54f + tokens.blurStrength * 0.045f)
        .coerceIn(0f, 0.38f)
    val edgeAlpha = (0.52f + tokens.refractionStrength * 0.32f).coerceIn(0f, 0.92f)

    val glassFill = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to tokens.highlight.copy(alpha = 0.13f),
            0.24f to tokens.tint.copy(alpha = tintAlpha),
            0.70f to tokens.tint.copy(alpha = tintAlpha * 0.42f),
            1.0f to Color.White.copy(alpha = 0.035f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    val edgeStroke = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to tokens.highlight.copy(alpha = 0.96f),
            0.28f to Color(0xFF9DEBFF).copy(alpha = edgeAlpha),
            0.58f to Color(0xFFE8B9FF).copy(alpha = edgeAlpha * 0.72f),
            0.82f to tokens.edge.copy(alpha = edgeAlpha),
            1.0f to Color(0xFFFFD6B2).copy(alpha = edgeAlpha * 0.62f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { surfacePosition.value = it.positionInRoot() }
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
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (tokens.blurStrength > 0f || tokens.refractionStrength > 0f)
                ) {
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = sourceLayer.size,
                    ) {
                        drawLayer(sourceLayer)
                    }

                    val backdropOffset = backdrop.positionInRoot - surfacePosition.value
                    backdropRenderLayer.topLeft = IntOffset(
                        x = backdropOffset.x.roundToInt(),
                        y = backdropOffset.y.roundToInt(),
                    )

                    if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        refractionShader != null &&
                        refractionEffect != null
                    ) {
                        val surfaceOrigin = -backdropOffset
                        val shortSide = minOf(size.width, size.height)
                        val cornerRadiusPx = tokens.radius.toPx()
                            .coerceAtMost(shortSide * 0.5f)
                        val edgeBandPx = maxOf(cornerRadiusPx * 0.82f, shortSide * 0.30f, 10f)

                        refractionShader.setFloatUniform(
                            "uSurfaceOrigin",
                            surfaceOrigin.x,
                            surfaceOrigin.y,
                        )
                        refractionShader.setFloatUniform(
                            "uSurfaceSize",
                            size.width,
                            size.height,
                        )
                        refractionShader.setFloatUniform("uCornerRadius", cornerRadiusPx)
                        refractionShader.setFloatUniform(
                            "uRefractionPx",
                            tokens.refractionStrength * shortSide * 0.25f,
                        )
                        refractionShader.setFloatUniform("uEdgeBandPx", edgeBandPx)
                        refractionShader.setFloatUniform(
                            "uChromaticPx",
                            tokens.chromaticAberration * tokens.refractionStrength * shortSide * 0.11f,
                        )
                        refractionShader.setFloatUniform("uIridescence", tokens.iridescence)
                        refractionShader.setFloatUniform("uOpticalThickness", tokens.opticalThickness)
                        refractionShader.setFloatUniform("uLightDirection", -0.58f, -0.81f)
                        backdropRenderLayer.renderEffect = refractionEffect
                    } else {
                        backdropRenderLayer.renderEffect = if (blurRadiusPx > 0f) {
                            BlurEffect(
                                radiusX = blurRadiusPx,
                                radiusY = blurRadiusPx,
                                edgeTreatment = TileMode.Decal,
                            )
                        } else null
                    }

                    drawLayer(backdropRenderLayer)
                }
            }
            .background(glassFill)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.105f),
                    0.16f to Color.White.copy(alpha = 0.025f),
                    0.48f to Color.Transparent,
                    0.86f to tokens.tint.copy(alpha = 0.035f),
                    1.0f to tokens.shadow.copy(alpha = 0.20f),
                )
            )
            .border(tokens.borderWidth, edgeStroke, shape)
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
    blurRadiusPx: Float,
): androidx.compose.ui.graphics.RenderEffect {
    val refraction = PlatformRenderEffect.createRuntimeShaderEffect(shader, "background")
    val combined = if (blurRadiusPx > 0f) {
        val blur = PlatformRenderEffect.createBlurEffect(
            blurRadiusPx,
            blurRadiusPx,
            PlatformShader.TileMode.DECAL,
        )
        PlatformRenderEffect.createChainEffect(refraction, blur)
    } else refraction
    return combined.asComposeRenderEffect()
}
