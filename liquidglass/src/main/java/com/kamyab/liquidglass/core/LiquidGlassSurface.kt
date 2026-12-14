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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

/**
 * Draws a glass surface with a shared optical material pipeline.
 *
 * Inside [LiquidGlassBackdrop], Android 13+ uses AGSL to displace sampled backdrop pixels
 * near the rounded surface boundary. Android 12 uses native blur; older versions use the
 * translucent renderer. Only the provider's explicit background slot is sampled.
 *
 * The first refraction pass approximates the supplied Shape as a rounded rectangle using
 * [LiquidGlassTokens.radius]. Arbitrary path-aware normals and chromatic effects are later work.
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createRefractionShader()
        } else {
            null
        }
    }
    val refractionEffect = remember(refractionShader, blurRadiusPx) {
        if (refractionShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createRefractionEffect(refractionShader, blurRadiusPx)
        } else {
            null
        }
    }

    val tintAlpha = (tokens.surfaceAlpha + tokens.blurStrength * 0.12f).coerceIn(0f, 1f)
    val edgeAlpha = (0.34f + tokens.refractionStrength * 0.24f).coerceIn(0f, 1f)

    val glassFill = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to tokens.highlight.copy(alpha = 0.30f),
            0.22f to tokens.tint.copy(alpha = tintAlpha),
            0.68f to tokens.tint.copy(alpha = (tintAlpha * 0.62f).coerceIn(0f, 1f)),
            1.0f to Color.White.copy(alpha = 0.075f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    val edgeStroke = Brush.linearGradient(
        colors = listOf(
            tokens.highlight.copy(alpha = 0.94f),
            tokens.edge.copy(alpha = edgeAlpha),
            Color.White.copy(alpha = 0.20f),
            tokens.highlight.copy(alpha = 0.58f),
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
                        val cornerRadiusPx = tokens.radius.toPx()
                            .coerceAtMost(minOf(size.width, size.height) * 0.5f)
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
                            tokens.refractionStrength * 22f,
                        )
                        refractionShader.setFloatUniform(
                            "uEdgeBandPx",
                            (cornerRadiusPx * 0.72f).coerceAtLeast(10f),
                        )
                        backdropRenderLayer.renderEffect = refractionEffect
                    } else {
                        backdropRenderLayer.renderEffect = if (blurRadiusPx > 0f) {
                            BlurEffect(
                                radiusX = blurRadiusPx,
                                radiusY = blurRadiusPx,
                                edgeTreatment = TileMode.Decal,
                            )
                        } else {
                            null
                        }
                    }

                    drawLayer(backdropRenderLayer)
                }
            }
            .background(glassFill)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.16f),
                    0.14f to Color.White.copy(alpha = 0.035f),
                    0.52f to Color.Transparent,
                    1.0f to tokens.shadow.copy(alpha = 0.18f),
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
    } else {
        refraction
    }
    return combined.asComposeRenderEffect()
}
