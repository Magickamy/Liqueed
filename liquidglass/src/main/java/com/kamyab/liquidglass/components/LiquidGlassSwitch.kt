package com.kamyab.liquidglass.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Frosted,
) {
    LiquidGlassSurface(modifier, RoundedCornerShape(28.dp), tokens) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (label != null) {
                Text(label, color = Color.White)
                Spacer(Modifier.width(10.dp))
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = tokens.tint,
                    checkedBorderColor = Color.White.copy(alpha = 0.82f),
                    uncheckedThumbColor = Color.White.copy(alpha = 0.88f),
                    uncheckedTrackColor = Color.Black.copy(alpha = 0.32f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.52f),
                    disabledCheckedThumbColor = Color.White.copy(alpha = 0.55f),
                    disabledCheckedTrackColor = tokens.tint.copy(alpha = 0.35f),
                    disabledUncheckedThumbColor = Color.White.copy(alpha = 0.38f),
                    disabledUncheckedTrackColor = Color.Black.copy(alpha = 0.20f),
                ),
            )
        }
    }
}
