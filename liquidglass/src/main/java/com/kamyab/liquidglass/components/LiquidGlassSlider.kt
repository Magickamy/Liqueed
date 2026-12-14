package com.kamyab.liquidglass.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    label: String? = null,
    enabled: Boolean = true,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Frosted,
) {
    LiquidGlassSurface(modifier, RoundedCornerShape(24.dp), tokens) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (label != null) Text(label)
            Slider(value, onValueChange, valueRange = valueRange, enabled = enabled)
        }
    }
}
