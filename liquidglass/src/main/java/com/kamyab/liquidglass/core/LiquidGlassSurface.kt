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
 * Draws the shared Liqueed liquid-volume material.
 *
 * On Android 13+ the recorded host backdrop passes through a rounded-capsule dome model:
 * optical-center compression, continuous perimeter magnification, inward contact-edge bending, restrained dispersion and
 * localized reflections. Android 12 uses native blur; older devices use a translucent fallback.
 * Only the provider's explicit background slot is sampled.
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

    val tintAlpha = (tokens.surfaceAlpha * 0.46f + tokens.blurStrength * 0.035f)
        .coerceIn(0f, 0.30f)
    val glassFill = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.10f),
            0.24f to tokens.tint.copy(alpha = tintAlpha),
            0.70f to tokens.tint.copy(alpha = tintAlpha * 0.38f),
            1.0f to Color.White.copy(alpha = 0.025f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
    val innerGloss = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.105f),
            0.13f to Color.White.copy(alpha = 0.035f),
            0.48f to Color.Transparent,
            0.84f to tokens.tint.copy(alpha = 0.035f),
            1.0f to tokens.shadow.copy(alpha = 0.17f),
        ),
    )
    val contactRim = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.88f),
            0.30f to Color(0xFFD8F1FF).copy(alpha = 0.72f),
            0.62f to Color(0xFFB9C9E8).copy(alpha = 0.58f),
            1.0f to Color.White.copy(alpha = 0.78f),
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
                        val edgeBandPx = maxOf(shortSide * 0.44f, cornerRadiusPx * 1.25f, 10f)

                        refractionShader.setFloatUniform(
                            "uSurfaceOrigin",
                            surfaceOrigin.x,
                            surfaceOrigin.y,
                        )
                        refractionShader.setFloatUniform("uSurfaceSize", size.width, size.height)
                        refractionShader.setFloatUniform("uCornerRadius", cornerRadiusPx)
                        refractionShader.setFloatUniform(
                            "uRefractionPx",
                            tokens.refractionStrength * shortSide * 0.115f,
                        )
                        refractionShader.setFloatUniform("uEdgeBandPx", edgeBandPx)
                        refractionShader.setFloatUniform(
                            "uChromaticPx",
                            tokens.chromaticAberration * 0.85f,
                        )
                        refractionShader.setFloatUniform("uIridescence", tokens.iridescence)
                        refractionShader.setFloatUniform("uOpticalThickness", tokens.opticalThickness)
                        refractionShader.setFloatUniform(
                            "uPerimeterLensStrength",
                            tokens.perimeterLensStrength,
                        )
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
