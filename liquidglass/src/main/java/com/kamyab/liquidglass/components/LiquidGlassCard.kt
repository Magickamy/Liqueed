package com.kamyab.liquidglass.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Frosted,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(modifier, RoundedCornerShape(tokens.radius), tokens) {
        Box(Modifier.padding(18.dp), content = content)
    }
}
