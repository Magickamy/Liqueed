package com.kamyab.liquidglasssample

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kamyab.liquidglass.components.*
import com.kamyab.liquidglass.core.LiquidGlassBackdrop
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { DeviceTestScreen() } }
    }
}

private data class Scene(val name: String, val colors: List<Color>, val accents: List<Color>)
private val scenes = listOf(
    Scene("Aurora", listOf(Color(0xFF071525), Color(0xFF174B66), Color(0xFF493A70)), listOf(Color(0xFF54D6D0), Color(0xFF9A72E8), Color(0xFFFFB66E))),
    Scene("Sunset", listOf(Color(0xFF29132F), Color(0xFF8A354B), Color(0xFFE58A50)), listOf(Color(0xFFFFC078), Color(0xFFE95F80), Color(0xFF7C69D8))),
    Scene("Ocean", listOf(Color(0xFF041B32), Color(0xFF075B78), Color(0xFF39A6A5)), listOf(Color(0xFF69E1E2), Color(0xFF3986D8), Color(0xFFB2F0D8))),
    Scene("Mono", listOf(Color(0xFF090B10), Color(0xFF343A46), Color(0xFF777D88)), listOf(Color(0xFFBFC8D8), Color(0xFF6D788A), Color(0xFFE8EDF5))),
)

@Composable
private fun DeviceTestScreen() {
    val context = LocalContext.current
    var sceneName by remember { mutableStateOf("Aurora") }
    var customImage by remember { mutableStateOf<Uri?>(null) }
    val bitmap = remember(customImage) {
        customImage?.let { uri -> runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull() }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) customImage = it }
    var preset by remember { mutableStateOf("Aurora") }
    var opacity by remember { mutableFloatStateOf(0.30f) }
    var refraction by remember { mutableFloatStateOf(0.75f) }
    var blur by remember { mutableFloatStateOf(0.28f) }
    var enabled by remember { mutableStateOf(true) }
    val presets = listOf("Clear" to LiquidGlassPresets.Clear, "Frosted" to LiquidGlassPresets.Frosted, "Aurora" to LiquidGlassPresets.Aurora, "Smoke" to LiquidGlassPresets.Smoke)
    val tokens: LiquidGlassTokens = presets.first { it.first == preset }.second.copy(surfaceAlpha = opacity, refractionStrength = refraction, blurStrength = blur)

    LiquidGlassBackdrop(Modifier.fillMaxSize(), background = {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .18f)))
        } else SceneBackground(scenes.first { it.name == sceneName })
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 26.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("LIQUEED / LAB", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Text("On-device optical test bench", color = Color.White.copy(alpha = .7f), fontSize = 13.sp)
            LiquidGlassCard(Modifier.fillMaxWidth(), tokens) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Live material preview", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Backdrop sampling · blur · edge displacement", color = Color.White.copy(alpha = .76f), fontSize = 12.sp)
                    Text("Touch and scroll to inspect the glass over different content.", color = Color.White.copy(alpha = .7f), fontSize = 11.sp)
                }
            }
            Label("BACKGROUND")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                scenes.forEach { scene ->
                    LiquidGlassPill(Modifier.weight(1f).clickable { sceneName = scene.name; customImage = null }, tokens = if (customImage == null && sceneName == scene.name) LiquidGlassPresets.Aurora else LiquidGlassPresets.Frosted) {
                        Text(scene.name, color = Color.White, fontSize = 10.sp)
                    }
                }
            }
            LiquidGlassButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth(), tokens = tokens) {
                Text(if (customImage == null) "Choose photo from device" else "Change custom photo", color = Color.White)
            }
            if (customImage != null) Text("Clear custom photo", color = Color.White.copy(alpha = .7f), modifier = Modifier.clickable { customImage = null })
            Label("MATERIAL PRESET")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { item ->
                    LiquidGlassPill(Modifier.weight(1f).clickable { preset = item.first }, tokens = if (preset == item.first) LiquidGlassPresets.Aurora else LiquidGlassPresets.Frosted) {
                        Text(item.first, color = Color.White, fontSize = 10.sp)
                    }
                }
            }
            LiquidGlassSwitch(
                checked = enabled,
                onCheckedChange = { enabled = it },
                modifier = Modifier.fillMaxWidth(),
                label = "Enable controls",
                tokens = tokens,
            )
            LiquidGlassSlider(
                value = opacity,
                onValueChange = { opacity = it },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0.05f..0.65f,
                label = "Tint opacity · " + (opacity * 100).toInt() + "%",
                enabled = enabled,
                tokens = tokens,
            )
            LiquidGlassSlider(
                value = blur,
                onValueChange = { blur = it },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..1f,
                label = "Blur · " + (blur * 100).toInt() + "%",
                enabled = enabled,
                tokens = tokens,
            )
            LiquidGlassSlider(
                value = refraction,
                onValueChange = { refraction = it },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..1f,
                label = "Refraction · " + (refraction * 100).toInt() + "%",
                enabled = enabled,
                tokens = tokens,
            )
            LiquidGlassSurface(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), tokens) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("DEVICE DIAGNOSTICS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Android API: " + android.os.Build.VERSION.SDK_INT, color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                    Text("Renderer: " + if (android.os.Build.VERSION.SDK_INT >= 33) "AGSL / RuntimeShader" else if (android.os.Build.VERSION.SDK_INT >= 31) "Native blur fallback" else "Translucent fallback", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                    Text("Backdrop: " + if (customImage != null) "Device photo" else sceneName, color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                }
            }
            LiquidGlassNavigationBar {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("Preview", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Material", color = Color.White.copy(alpha = .72f))
                    Text("Device", color = Color.White.copy(alpha = .72f))
                }
            }
            Text("Liqueed · 0.4.0-alpha01 · Test build", color = Color.White.copy(alpha = .48f), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun Label(value: String) {
    Text(value, color = Color.White.copy(alpha = .66f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
}

@Composable
private fun SceneBackground(scene: Scene) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(scene.colors))) {
        Box(Modifier.align(Alignment.TopEnd).offset(62.dp, 72.dp).size(250.dp).background(scene.accents[0].copy(alpha = .78f), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).offset((-95).dp, (-90).dp).size(310.dp).background(scene.accents[1].copy(alpha = .78f), CircleShape))
        Box(Modifier.align(Alignment.CenterEnd).offset(72.dp, 210.dp).size(150.dp).background(scene.accents[2].copy(alpha = .65f), CircleShape))
    }
}
