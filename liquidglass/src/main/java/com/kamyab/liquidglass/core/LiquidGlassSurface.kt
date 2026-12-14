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
 * Layered optical-glass surface. For live backdrop blur, put a host-rendered blurred backdrop
 * immediately behind this composable. This renderer itself does not sample arbitrary pixels.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Frosted,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassBrush = Brush.linearGradient(
        0f to tokens.highlight.copy(alpha = .32f),
        .24f to tokens.tint.copy(alpha = tokens.surfaceAlpha + tokens.blurStrength * .16f),
        .62f to Color(0xFF789BCB).copy(alpha = .10f + tokens.refractionStrength * .08f),
        1f to Color.White.copy(alpha = .08f),
        start = Offset.Zero, end = Offset(900f, 700f),
    )
    Box(
        modifier = modifier
            .shadow(tokens.elevation, shape, ambientColor = tokens.shadow, spotColor = tokens.shadow)
            .clip(shape)
            .background(glassBrush)
            .border(tokens.borderWidth, Brush.linearGradient(
                listOf(tokens.highlight.copy(alpha = .92f), tokens.edge.copy(alpha = .34f), Color.White.copy(alpha = .52f))
            ), shape)
            .background(Brush.verticalGradient(
                0f to Color.White.copy(alpha = .15f),
                .16f to Color.Transparent,
                .78f to Color.Transparent,
                1f to Color(0xFF06142B).copy(alpha = .12f),
            ))
            .padding(1.dp),
        content = content,
    )
}
