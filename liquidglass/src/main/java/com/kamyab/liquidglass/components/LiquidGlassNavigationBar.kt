package com.kamyab.liquidglass.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

@Composable
fun LiquidGlassNavigationBar(
    modifier: Modifier = Modifier,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Aurora,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(modifier.fillMaxWidth(), RoundedCornerShape(30.dp), tokens) {
        Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), content = content)
    }
}
