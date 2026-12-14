package com.kamyab.liquidglass.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

/**
 * Draws a layered glass-like surface using translucent color, edge highlights and shading.
 *
 * Important: this composable does not capture or blur pixels behind itself. For a true
 * backdrop effect, the host app must provide an appropriately blurred/backdrop-rendered layer.
 * `refractionStrength` is currently a visual design token, not physical pixel refraction.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Frosted,
    content: @Composable BoxScope.() -> Unit,
) {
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
            .shadow(
                elevation = tokens.elevation,
                shape = shape,
                ambientColor = tokens.shadow,
                spotColor = tokens.shadow,
            )
            .clip(shape)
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
