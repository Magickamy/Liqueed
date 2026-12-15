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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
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
    // effectLayer holds a padded crop of the backdrop and carries the RenderEffect.
    // stageLayer renders it offscreen first. Without that stage, the rounded clip would also
    // limit which input pixels Skia produces, and samples outside the glass would be empty.
    val backdropRenderLayer = rememberGraphicsLayer()
    val stageLayer = rememberGraphicsLayer()
    val surfacePosition = remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val blurRadiusPx = with(density) { tokens.blurStrength * 34.dp.toPx() }

    val refractionShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createRefractionShader() else null
    }
    val effectCache = remember { RefractionEffectCache() }

    // Independent RuntimeShader brush probe: no backdrop child, no RenderEffect.
    val directProbeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(
                """
                half4 main(float2 fragCoord) {
                    return half4(1.0, 0.0, 1.0, 1.0);
                }
                """.trimIndent(),
            )
        } else null
    }
    val directProbeBrush = remember(directProbeShader) {
        directProbeShader?.let(::ShaderBrush)
    }

    // Minimal RenderEffect probe. It reads a synthetic layer input and returns magenta,
    // independently of the production optical shader and real backdrop capture.
    val effectProbeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(
                """
                uniform shader background;
                half4 main(float2 fragCoord) {
                    half4 sourceColor = background.eval(fragCoord);
                    return half4(1.0, 0.0, 1.0, sourceColor.a);
                }
                """.trimIndent(),
            )
        } else null
    }
    val effectProbeEffect = remember(effectProbeShader) {
        if (effectProbeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createEffectProbeEffect(effectProbeShader)
        } else null
    }

    // Identity RenderEffect used to distinguish a padded-layer copy problem from
    // a RuntimeShader input-coordinate problem. It must return the original input unchanged.
    // Coordinate-preserving child probe for the real captured backdrop.
    // Output channels are rotated so the original x/y encoded backdrop can be checked.
    val backdropPassThroughShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(
                """
                uniform shader background;
                half4 main(float2 fragCoord) {
                    half4 sourceColor = background.eval(fragCoord);
                    return half4(sourceColor.g, sourceColor.b, sourceColor.r, sourceColor.a);
                }
                """.trimIndent(),
            )
        } else null
    }
    val backdropPassThroughEffect = remember(backdropPassThroughShader) {
        backdropPassThroughShader?.let { shader ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createEffectProbeEffect(shader)
            else null
        }
    }

    val identityProbeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(
                """
                uniform shader background;
                half4 main(float2 fragCoord) {
                    return background.eval(fragCoord);
                }
                """.trimIndent(),
            )
        } else null
    }
    val identityProbeEffect = remember(identityProbeShader) {
        identityProbeShader?.let { shader ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createEffectProbeEffect(shader)
            else null
        }
    }

    val tintAlpha = (tokens.surfaceAlpha * 0.42f).coerceIn(0f, 0.20f)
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
            .onGloballyPositioned { surfacePosition.value = it.positionInRoot() }
            .shadow(
                elevation = tokens.elevation,
                shape = shape,
                ambientColor = tokens.shadow,
                spotColor = tokens.shadow,
            )
            .drawBehind {
                // Important: capture and process the backdrop before applying the surface clip.
                // If Modifier.clip(shape) is active while a padded GraphicsLayer is recorded,
                // Compose carries that surface-local clip into the padded coordinate space.
                // That clips away the very pixels the refraction shader needs to sample.
                val shapeOutline = shape.createOutline(size, layoutDirection, this)
                val surfaceClipPath = when (shapeOutline) {
                    is Outline.Rectangle -> null
                    is Outline.Rounded -> Path().apply { addRoundRect(shapeOutline.roundRect) }
                    is Outline.Generic -> shapeOutline.path
                }

                fun drawOnSurface(block: DrawScope.() -> Unit) {
                    val path = surfaceClipPath
                    if (path == null) block() else clipPath(path, block = block)
                }

                // Diagnostics that deliberately bypass backdrop capture and RenderEffect.
                // Solid tests Compose draw/state propagation; Brush tests AGSL RuntimeShader.
                if (tokens.opticalDebugMode > 6.5f && tokens.opticalDebugMode < 7.5f) {
                    drawOnSurface { drawRect(Color.Magenta) }
                    return@drawBehind
                }
                if (tokens.opticalDebugMode > 5.5f && tokens.opticalDebugMode < 6.5f) {
                    drawOnSurface {
                        val brush = directProbeBrush
                        if (brush != null) {
                            drawRect(brush = brush)
                        } else {
                            drawRect(Color.Red)
                        }
                    }
                    return@drawBehind
                }
                if (tokens.opticalDebugMode > 7.5f && tokens.opticalDebugMode < 8.5f) {
                    // Render a known cyan input into this GraphicsLayer. A working
                    // RuntimeShader RenderEffect must turn it magenta. This mode does not
                    // require the backdrop provider, optical uniforms or production shader.
                    val probeSize = IntSize(
                        width = size.width.roundToInt().coerceAtLeast(1),
                        height = size.height.roundToInt().coerceAtLeast(1),
                    )
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = probeSize,
                    ) {
                        drawRect(Color.Cyan)
                    }
                    backdropRenderLayer.topLeft = IntOffset.Zero
                    backdropRenderLayer.renderEffect = effectProbeEffect
                    drawOnSurface { drawLayer(backdropRenderLayer) }
                    return@drawBehind
                }

                if (tokens.opticalDebugMode > 13.5f && tokens.opticalDebugMode < 14.5f) {
                    // Same production RuntimeShader as mode 9, but exercise its Raw branch
                    // (debugMode=1) on an opaque synthetic input. Cyan must become yellow
                    // after the documented .gbra channel rotation.
                    val probeSize = IntSize(
                        width = size.width.roundToInt().coerceAtLeast(1),
                        height = size.height.roundToInt().coerceAtLeast(1),
                    )
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = probeSize,
                    ) {
                        drawRect(Color.Cyan)
                    }
                    if (refractionShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val radius = size.minDimension * 0.35f
                        val uniforms = RefractionUniforms(
                            sampleMin = Offset(0.5f, 0.5f),
                            sampleMax = Offset(size.width - 0.5f, size.height - 0.5f),
                            surfaceOrigin = Offset.Zero,
                            surfaceSize = size,
                            cornerRadii = List(4) { radius },
                            refractionPx = 0f,
                            edgeBandPx = maxOf(size.minDimension * 0.36f, 12f),
                            chromaticPx = 0f,
                            iridescence = 0f,
                            opticalThickness = 1f,
                            perimeterLensStrength = 1f,
                            swirl = 0f,
                            blurRadiusPx = 0f,
                            debugMode = 1f,
                        )
                        backdropRenderLayer.topLeft = IntOffset.Zero
                        backdropRenderLayer.renderEffect = effectCache.get(refractionShader, uniforms, 0f)
                        drawOnSurface { drawLayer(backdropRenderLayer) }
                    }
                    return@drawBehind
                }

                if (tokens.opticalDebugMode > 8.5f && tokens.opticalDebugMode < 9.5f) {
                    // Run the production optical RuntimeShader on the same synthetic cyan
                    // layer used by FX. This bypasses host backdrop capture and coordinate
                    // offsets, while retaining the complete production shader source.
                    val probeSize = IntSize(
                        width = size.width.roundToInt().coerceAtLeast(1),
                        height = size.height.roundToInt().coerceAtLeast(1),
                    )
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = probeSize,
                    ) {
                        drawRect(Color.Cyan)
                    }
                    if (refractionShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val radius = size.minDimension * 0.35f
                        // Lens mapping with zero displacement returns the child input unchanged,
                        // so a cyan result proves this shader can read the synthetic layer.
                        val uniforms = RefractionUniforms(
                            sampleMin = Offset(0.5f, 0.5f),
                            sampleMax = Offset(size.width - 0.5f, size.height - 0.5f),
                            surfaceOrigin = Offset.Zero,
                            surfaceSize = size,
                            cornerRadii = List(4) { radius },
                            refractionPx = 0f,
                            edgeBandPx = maxOf(size.minDimension * 0.36f, 12f),
                            chromaticPx = 0f,
                            iridescence = 0f,
                            opticalThickness = 1f,
                            perimeterLensStrength = 1f,
                            swirl = 0f,
                            blurRadiusPx = 0f,
                            debugMode = 4f,
                        )
                        backdropRenderLayer.topLeft = IntOffset.Zero
                        backdropRenderLayer.renderEffect = effectCache.get(refractionShader, uniforms, 0f)
                        drawOnSurface { drawLayer(backdropRenderLayer) }
                    }
                    return@drawBehind
                }

                val sourceLayer = backdrop?.layer
                val offsetInBackdrop = if (backdrop != null) {
                    surfacePosition.value - backdrop.positionInRoot
                } else Offset.Zero

                // Capture check without any RenderEffect. Red = no provider, yellow = empty
                // layer, otherwise the captured pixels themselves, tinted green.
                if (tokens.opticalDebugMode > 9.5f && tokens.opticalDebugMode < 10.5f) {
                    when {
                        sourceLayer == null -> drawRect(Color.Red)
                        sourceLayer.size == IntSize.Zero -> drawRect(Color.Yellow)
                        else -> drawOnSurface {
                            translate(-offsetInBackdrop.x, -offsetInBackdrop.y) {
                                drawLayer(sourceLayer)
                            }
                            drawRect(Color.Green.copy(alpha = 0.35f))
                        }
                    }
                    return@drawBehind
                }

                if (
                    sourceLayer == null ||
                    sourceLayer.size == IntSize.Zero ||
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                ) {
                    return@drawBehind
                }

                // Surfaces scrolled fully outside the backdrop draw nothing, so skip the whole
                // replay + blur + shader chain for them.
                if (
                    offsetInBackdrop.x + size.width < 0f ||
                    offsetInBackdrop.y + size.height < 0f ||
                    offsetInBackdrop.x > sourceLayer.size.width ||
                    offsetInBackdrop.y > sourceLayer.size.height
                ) {
                    return@drawBehind
                }

                val shortSide = minOf(size.width, size.height)
                val refractionPx = tokens.refractionStrength * shortSide * 0.24f
                // Pixels of red/blue separation at the rim; scales with the surface so a card and a capsule read alike.
                val chromaticPx = (tokens.chromaticAberration * shortSide * 0.10f).coerceAtMost(2.5f)
                // The farthest any sample can land from its output pixel (48px is the Shift probe).
                val gaussianSigmaPx = if (tokens.opticalDebugMode == 0f) blurRadiusPx * 0.6f else 0f
                val margin = ceil(maxOf(refractionPx, 48f) + gaussianSigmaPx * 3f + chromaticPx + 2f).toInt()
                val paddedSize = IntSize(
                    width = size.width.roundToInt() + margin * 2,
                    height = size.height.roundToInt() + margin * 2,
                )
                // Position of the backdrop's top-left corner inside the padded layer.
                val backdropInLayer = Offset(
                    x = (margin - offsetInBackdrop.x.roundToInt()).toFloat(),
                    y = (margin - offsetInBackdrop.y.roundToInt()).toFloat(),
                )

                // Isolate the real-backdrop bridge:
                // 11 = copy the real source into the padded layer, no RenderEffect.
                // 12 = same copy, then pass it through an identity RuntimeShader.
                if (tokens.opticalDebugMode > 10.5f && tokens.opticalDebugMode < 12.5f) {
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = paddedSize,
                    ) {
                        translate(backdropInLayer.x, backdropInLayer.y) {
                            drawLayer(sourceLayer)
                        }
                    }
                    backdropRenderLayer.topLeft = IntOffset.Zero
                    backdropRenderLayer.renderEffect =
                        if (tokens.opticalDebugMode < 11.5f) null else identityProbeEffect

                    stageLayer.compositingStrategy = CompositingStrategy.Offscreen
                    stageLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = paddedSize,
                    ) {
                        drawLayer(backdropRenderLayer)
                    }
                    drawOnSurface {
                        translate(-margin.toFloat(), -margin.toFloat()) {
                            drawLayer(stageLayer)
                        }
                    }
                    return@drawBehind
                }

                if (tokens.opticalDebugMode > 14.5f && tokens.opticalDebugMode < 15.5f) {
                    // Same real padded GraphicsLayer copy and stage as mode 13, but preserve
                    // sampled source coordinates in the output (with rotated channels).
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = paddedSize,
                    ) {
                        translate(backdropInLayer.x, backdropInLayer.y) {
                            drawLayer(sourceLayer)
                        }
                    }
                    backdropRenderLayer.topLeft = IntOffset.Zero
                    backdropRenderLayer.renderEffect = backdropPassThroughEffect

                    stageLayer.compositingStrategy = CompositingStrategy.Offscreen
                    stageLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = paddedSize,
                    ) {
                        drawLayer(backdropRenderLayer)
                    }
                    drawOnSurface {
                        translate(-margin.toFloat(), -margin.toFloat()) {
                            drawLayer(stageLayer)
                        }
                    }
                    return@drawBehind
                }

                if (tokens.opticalDebugMode > 12.5f && tokens.opticalDebugMode < 13.5f) {
                    // Apply the minimal child-reading effect to the exact same real padded
                    // backdrop crop used by the production renderer, before any optical uniforms.
                    backdropRenderLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = paddedSize,
                    ) {
                        translate(backdropInLayer.x, backdropInLayer.y) {
                            drawLayer(sourceLayer)
                        }
                    }
                    backdropRenderLayer.topLeft = IntOffset.Zero
                    backdropRenderLayer.renderEffect = effectProbeEffect

                    stageLayer.compositingStrategy = CompositingStrategy.Offscreen
                    stageLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = paddedSize,
                    ) {
                        drawLayer(backdropRenderLayer)
                    }
                    drawOnSurface {
                        translate(-margin.toFloat(), -margin.toFloat()) {
                            drawLayer(stageLayer)
                        }
                    }
                    return@drawBehind
                }

                backdropRenderLayer.record(
                    density = this,
                    layoutDirection = layoutDirection,
                    size = paddedSize,
                ) {
                    translate(backdropInLayer.x, backdropInLayer.y) {
                        drawLayer(sourceLayer)
                    }
                }
                backdropRenderLayer.topLeft = IntOffset.Zero

                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    refractionShader != null
                ) {
                    // Read the real rounded-corner radii from the supplied Compose Shape.
                    // Generic paths use the token radius as a documented approximation.
                    val fallbackRadius = tokens.radius.toPx().coerceAtMost(shortSide * 0.5f)
                    val cornerRadii = when (val outline = shape.createOutline(size, layoutDirection, this)) {
                        is Outline.Rectangle -> List(4) { 0f }
                        is Outline.Rounded -> {
                            val rr = outline.roundRect
                            listOf(
                                (rr.topLeftCornerRadius.x + rr.topLeftCornerRadius.y) * 0.5f,
                                (rr.topRightCornerRadius.x + rr.topRightCornerRadius.y) * 0.5f,
                                (rr.bottomRightCornerRadius.x + rr.bottomRightCornerRadius.y) * 0.5f,
                                (rr.bottomLeftCornerRadius.x + rr.bottomLeftCornerRadius.y) * 0.5f,
                            )
                        }
                        is Outline.Generic -> List(4) { fallbackRadius }
                    }

                    // Clamp to the real backdrop (and the crop we recorded), never to the
                    // glass silhouette.
                    val sampleMin = Offset(
                        x = maxOf(backdropInLayer.x, 0f) + 0.5f,
                        y = maxOf(backdropInLayer.y, 0f) + 0.5f,
                    )
                    val sampleMax = Offset(
                        x = minOf(backdropInLayer.x + sourceLayer.size.width, paddedSize.width.toFloat()) - 0.5f,
                        y = minOf(backdropInLayer.y + sourceLayer.size.height, paddedSize.height.toFloat()) - 0.5f,
                    )
                    val uniforms = RefractionUniforms(
                        sampleMin = sampleMin,
                        sampleMax = sampleMax,
                        surfaceOrigin = Offset(margin.toFloat(), margin.toFloat()),
                        surfaceSize = size,
                        cornerRadii = cornerRadii,
                        refractionPx = refractionPx,
                        edgeBandPx = maxOf(shortSide * 0.36f, 12f),
                        chromaticPx = chromaticPx,
                        iridescence = tokens.iridescence,
                        opticalThickness = tokens.opticalThickness,
                        perimeterLensStrength = tokens.perimeterLensStrength,
                        swirl = tokens.swirl,
                        blurRadiusPx = blurRadiusPx,
                        debugMode = tokens.opticalDebugMode,
                    )
                    backdropRenderLayer.renderEffect = effectCache.get(refractionShader, uniforms, gaussianSigmaPx)
                } else {
                    // API 31–32 fallback: blur only; there is no AGSL refraction path.
                    backdropRenderLayer.renderEffect = if (blurRadiusPx > 0f) {
                        BlurEffect(
                            radiusX = blurRadiusPx,
                            radiusY = blurRadiusPx,
                            edgeTreatment = TileMode.Clamp,
                        )
                    } else null
                }

                stageLayer.compositingStrategy = CompositingStrategy.Offscreen
                stageLayer.record(
                    density = this,
                    layoutDirection = layoutDirection,
                    size = paddedSize,
                ) {
                    drawLayer(backdropRenderLayer)
                }
                drawOnSurface {
                    translate(-margin.toFloat(), -margin.toFloat()) {
                        drawLayer(stageLayer)
                    }
                }
            }
            .clip(shape)
            .then(
                if (tokens.opticalDebugMode == 0f) {
                    Modifier.background(glassFill).background(innerGloss)
                } else Modifier,
            )
            .border(tokens.borderWidth, contactRim, shape)
            .padding(1.dp),
        content = content,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createRefractionShader(): RuntimeShader =
    RuntimeShader(LiquidGlassRefractionShader.Source)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createEffectProbeEffect(
    shader: RuntimeShader,
): androidx.compose.ui.graphics.RenderEffect {
    val effect = PlatformRenderEffect.createRuntimeShaderEffect(shader, "background")
    return effect.asComposeRenderEffect()
}

private data class RefractionUniforms(
    val sampleMin: Offset,
    val sampleMax: Offset,
    val surfaceOrigin: Offset,
    val surfaceSize: Size,
    val cornerRadii: List<Float>,
    val refractionPx: Float,
    val edgeBandPx: Float,
    val chromaticPx: Float,
    val iridescence: Float,
    val opticalThickness: Float,
    val perimeterLensStrength: Float,
    val swirl: Float,
    val blurRadiusPx: Float,
    val debugMode: Float,
)

/**
 * Android copies a RuntimeShader's uniforms into the RenderEffect when the effect is created,
 * so later setFloatUniform calls never reach an existing effect. A new effect is built
 * whenever any uniform changes, and reused otherwise (for example while scrolling).
 */
private class RefractionEffectCache {
    private var uniforms: RefractionUniforms? = null
    private var sigma = 0f
    private var effect: androidx.compose.ui.graphics.RenderEffect? = null

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun get(shader: RuntimeShader, next: RefractionUniforms, sigmaPx: Float): androidx.compose.ui.graphics.RenderEffect {
        effect?.let { if (next == uniforms && sigmaPx == sigma) return it }
        shader.setFloatUniform("uSampleMin", next.sampleMin.x, next.sampleMin.y)
        shader.setFloatUniform("uSampleMax", next.sampleMax.x, next.sampleMax.y)
        shader.setFloatUniform("uSurfaceOrigin", next.surfaceOrigin.x, next.surfaceOrigin.y)
        shader.setFloatUniform("uSurfaceSize", next.surfaceSize.width, next.surfaceSize.height)
        val radii = next.cornerRadii
        shader.setFloatUniform("uCornerRadii", radii[0], radii[1], radii[2], radii[3])
        shader.setFloatUniform("uRefractionPx", next.refractionPx)
        shader.setFloatUniform("uEdgeBandPx", next.edgeBandPx)
        shader.setFloatUniform("uChromaticPx", next.chromaticPx)
        shader.setFloatUniform("uIridescence", next.iridescence)
        shader.setFloatUniform("uOpticalThickness", next.opticalThickness)
        shader.setFloatUniform("uPerimeterLensStrength", next.perimeterLensStrength)
        shader.setFloatUniform("uSwirl", next.swirl)
        shader.setFloatUniform("uBlurRadiusPx", next.blurRadiusPx)
        shader.setFloatUniform("uDebugMode", next.debugMode)
        shader.setFloatUniform("uLightDirection", -0.58f, -0.81f)
        val shaderEffect = PlatformRenderEffect.createRuntimeShaderEffect(shader, "background")
        // Native Gaussian first (GPU-optimised), then the refraction shader samples the blurred backdrop.
        val chained = if (sigmaPx > 0.5f) {
            PlatformRenderEffect.createChainEffect(
                shaderEffect,
                PlatformRenderEffect.createBlurEffect(sigmaPx, sigmaPx, android.graphics.Shader.TileMode.CLAMP),
            )
        } else shaderEffect
        return chained
            .asComposeRenderEffect()
            .also {
                uniforms = next
                sigma = sigmaPx
                effect = it
            }
    }
}
