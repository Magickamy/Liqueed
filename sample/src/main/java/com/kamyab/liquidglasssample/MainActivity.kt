package com.kamyab.liquidglasssample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.kamyab.liquidglass.core.LiquidGlassBackdrop
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                DemoScreen()
            }
        }
    }
}

@Composable
private fun DemoScreen() {
    var enabled by remember { mutableStateOf(true) }
    var intensity by remember { mutableFloatStateOf(0.42f) }
    var selectedPreset by remember { mutableStateOf("Aurora") }

    val presets = listOf(
        "Clear" to LiquidGlassPresets.Clear,
        "Frosted" to LiquidGlassPresets.Frosted,
        "Aurora" to LiquidGlassPresets.Aurora,
        "Smoke" to LiquidGlassPresets.Smoke,
    )
    val activeTokens: LiquidGlassTokens = presets.first { it.first == selectedPreset }.second.copy(
        surfaceAlpha = intensity,
    )

    LiquidGlassBackdrop(
        modifier = Modifier.fillMaxSize(),
        background = { ShowcaseBackground() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "LIQUEED",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp,
            )
            Text(
                text = "Liquid Glass for Jetpack Compose",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
            )

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tokens = activeTokens,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "A softer kind of interface",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Layered translucency, edge lighting and responsive controls.",
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Preview action", color = Color.White.copy(alpha = 0.78f))
                        LiquidGlassButton(
                            onClick = { enabled = !enabled },
                            enabled = enabled,
                            contentDescription = "Toggle preview state",
                            tokens = activeTokens,
                        ) {
                            Text("↗", color = Color.White, fontSize = 18.sp)
                        }
                    }
                }
            }

            Text(
                "PRESETS",
                modifier = Modifier.fillMaxWidth(),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { (name, tokens) ->
                    LiquidGlassPill(
                        modifier = Modifier.weight(1f).clickable { selectedPreset = name },
                        tokens = tokens,
                    ) {
                        Text(
                            text = name,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (selectedPreset == name) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            LiquidGlassSwitch(
                checked = enabled,
                onCheckedChange = { enabled = it },
                label = "Interactive controls",
                modifier = Modifier.fillMaxWidth(),
                tokens = activeTokens,
            )

            LiquidGlassSlider(
                value = intensity,
                onValueChange = { intensity = it },
                label = "Surface opacity · ${(intensity * 100).toInt()}%",
                valueRange = 0.05f..0.65f,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                tokens = activeTokens,
            )

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                tokens = LiquidGlassPresets.Clear,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Renderer status", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Host-captured backdrop · native blur on Android 12+",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                    )
                }
            }

            LiquidGlassNavigationBar {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Text("Home", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Explore", color = Color.White.copy(alpha = 0.72f))
                    Text("Profile", color = Color.White.copy(alpha = 0.72f))
                }
            }

            Text(
                "Liqueed · 0.3.0-alpha01",
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun ShowcaseBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF081323),
                        Color(0xFF1E4264),
                        Color(0xFF51416D),
                        Color(0xFF111B30),
                    )
                )
            ),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 54.dp, y = 74.dp)
                .size(250.dp)
                .background(Color(0xFF59C7D9).copy(alpha = 0.72f), CircleShape),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-92).dp, y = (-84).dp)
                .size(300.dp)
                .background(Color(0xFF9874E8).copy(alpha = 0.78f), CircleShape),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 68.dp, y = 250.dp)
                .size(150.dp)
                .background(Color(0xFFFFB45C).copy(alpha = 0.64f), CircleShape),
        )
    }
}
