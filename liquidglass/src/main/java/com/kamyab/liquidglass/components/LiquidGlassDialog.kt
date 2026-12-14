package com.kamyab.liquidglass.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    tokens: LiquidGlassTokens = LiquidGlassPresets.Aurora,
    content: @Composable BoxScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        LiquidGlassSurface(modifier, RoundedCornerShape(32.dp), tokens) {
            Box(Modifier.padding(22.dp), content = content)
        }
    }
}
