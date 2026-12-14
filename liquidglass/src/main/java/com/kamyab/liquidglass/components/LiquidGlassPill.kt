package com.kamyab.liquidglass.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Aurora,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(modifier.defaultMinSize(minHeight = 52.dp), CircleShape, tokens) {
        Box(
            Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
