package com.kamyab.liquidglass.core

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

@Stable
internal class LiquidGlassBackdropState(
    val layer: GraphicsLayer,
) {
    var positionInRoot by mutableStateOf(Offset.Zero)
        internal set
}

internal val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

/**
 * Provides an explicitly owned background that [LiquidGlassSurface] components can sample.
 *
 * The background slot is recorded once into a Compose graphics layer. Glass surfaces declared
 * in the content slot can replay that layer through a rounded clip and apply blur on Android 12+
 * devices. Only content drawn by the background slot is available; this does not capture sibling
 * composables, Android Views outside this slot, or the host window.
 *
 * Keep the background slot visually behind the glass content. Use a size-constrained modifier
 * such as `Modifier.fillMaxSize()` when the backdrop should cover the full screen.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdropLayer = rememberGraphicsLayer()
    val backdropState = remember(backdropLayer) { LiquidGlassBackdropState(backdropLayer) }

    Box(
        modifier = modifier.onGloballyPositioned {
            backdropState.positionInRoot = it.positionInRoot()
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val captureSize = IntSize(
                        width = size.width.roundToInt(),
                        height = size.height.roundToInt(),
                    )
                    if (captureSize.width > 0 && captureSize.height > 0) {
                        val contentScope = this
                        backdropLayer.record(
                            density = this,
                            layoutDirection = layoutDirection,
                            size = captureSize,
                        ) {
                            // drawContent() paints onto the canvas of the scope it is called on,
                            // which here is the outer window canvas, so the layer stayed empty
                            // while the background still appeared on screen. Point the content
                            // scope at this layer's canvas for the duration of the call.
                            val layerCanvas = drawContext.canvas
                            val windowCanvas = contentScope.drawContext.canvas
                            contentScope.drawContext.canvas = layerCanvas
                            try {
                                contentScope.drawContent()
                            } finally {
                                contentScope.drawContext.canvas = windowCanvas
                            }
                        }
                        drawLayer(backdropLayer)
                    } else {
                        drawContent()
                    }
                },
            content = background,
        )

        CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
            Box(
                modifier = Modifier.fillMaxSize(),
                content = content,
            )
        }
    }
}
