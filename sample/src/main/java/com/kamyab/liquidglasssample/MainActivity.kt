package com.kamyab.liquidglasssample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kamyab.liquidglass.components.LiquidGlassButton
import com.kamyab.liquidglass.components.LiquidGlassCard
import com.kamyab.liquidglass.components.LiquidGlassNavigationBar
import com.kamyab.liquidglass.components.LiquidGlassPill
import com.kamyab.liquidglass.components.LiquidGlassSlider
import com.kamyab.liquidglass.components.LiquidGlassSwitch
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { DemoScreen() } }
    }
}

@androidx.compose.runtime.Composable
private fun DemoScreen() {
    var enabled by remember { mutableStateOf(true) }
    var intensity by remember { mutableFloatStateOf(.42f) }
    Column(
        modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF101D35), Color(0xFF496A91), Color(0xFF39294F)))
        ).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("LIQUEED", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        Text("Liquid Glass for Compose", color = Color.White.copy(alpha = .72f), fontSize = 14.sp)
        LiquidGlassCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Voice capture", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("00:12", color = Color.White, fontSize = 38.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("●  Recording", color = Color.White.copy(alpha = .78f))
                    LiquidGlassButton(onClick = {}, contentDescription = "Stop recording") { Text("■", color = Color.White) }
                }
            }
        }
        LiquidGlassPill { Text("Floating glass pill", color = Color.White) }
        LiquidGlassSwitch(checked = enabled, onCheckedChange = { enabled = it }, label = "Glass controls")
        LiquidGlassSlider(value = intensity, onValueChange = { intensity = it }, label = "Intensity · ${(intensity * 100).toInt()}%", valueRange = 0f..1f)
        LiquidGlassSurface(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp), LiquidGlassPresets.Aurora) {
            Text("Custom surface", Modifier.padding(20.dp), color = Color.White)
        }
        LiquidGlassNavigationBar {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("Home", color = Color.White)
                Text("Explore", color = Color.White.copy(alpha = .72f))
                Text("Profile", color = Color.White.copy(alpha = .72f))
            }
        }
    }
}
