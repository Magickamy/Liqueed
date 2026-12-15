package com.kamyab.liquidglasssample

import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kamyab.liquidglass.components.*
import androidx.compose.foundation.layout.size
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

private data class Scene(
    val name: String,
    val colors: List<Color>,
    val accents: List<Color>,
)

private val scenes = listOf(
    Scene("Ref Field", listOf(Color(0xFF8ED1DD), Color(0xFFB7D7AD), Color(0xFF2F713D)), listOf(Color(0xFF1E9B62), Color(0xFFB6E9E8), Color(0xFF235E35))),
    Scene("Aurora", listOf(Color(0xFF071525), Color(0xFF174B66), Color(0xFF493A70)), listOf(Color(0xFF54D6D0), Color(0xFF9A72E8), Color(0xFFFFB66E))),
    Scene("Sunset", listOf(Color(0xFF29132F), Color(0xFF8A354B), Color(0xFFE58A50)), listOf(Color(0xFFFFC078), Color(0xFFE95F80), Color(0xFF7C69D8))),
    Scene("Ocean", listOf(Color(0xFF041B32), Color(0xFF075B78), Color(0xFF39A6A5)), listOf(Color(0xFF69E1E2), Color(0xFF3986D8), Color(0xFFB2F0D8))),
    Scene("Mono", listOf(Color(0xFF090B10), Color(0xFF343A46), Color(0xFF777D88)), listOf(Color(0xFFBFC8D8), Color(0xFF6D788A), Color(0xFFE8EDF5))),
)

@Composable
private fun DeviceTestScreen() {
    val context = LocalContext.current
    var sceneName by remember { mutableStateOf("Ref Field") }
    var customImage by remember { mutableStateOf<Uri?>(null) }
    // Decode off the main thread and downsample to roughly screen size: a full-resolution
    // photo is replayed by every glass surface on every frame and makes scrolling crawl.
    val screenPx = context.resources.displayMetrics.let { maxOf(it.widthPixels, it.heightPixels) }
    val bitmap by produceState<android.graphics.Bitmap?>(null, customImage) {
        val uri = customImage
        value = if (uri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= screenPx) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        if (it != null) customImage = it
    }

    var preset by remember { mutableStateOf("Aurora") }
    var opacity by remember { mutableFloatStateOf(0.0f) }
    var refraction by remember { mutableFloatStateOf(1.0f) }
    var blur by remember { mutableFloatStateOf(0.06f) }
    var chromatic by remember { mutableFloatStateOf(1.0f) }
    var iridescence by remember { mutableFloatStateOf(1.0f) }
    var thickness by remember { mutableFloatStateOf(1.0f) }
    var perimeterLens by remember { mutableFloatStateOf(1.0f) }
    var swirl by remember { mutableFloatStateOf(0.0f) }
    var debugMode by remember { mutableStateOf("Material") }
    var enabled by remember { mutableStateOf(true) }

    val presets = listOf(
        "Clear" to LiquidGlassPresets.Clear,
        "Frosted" to LiquidGlassPresets.Frosted,
        "Aurora" to LiquidGlassPresets.Aurora,
        "Smoke" to LiquidGlassPresets.Smoke,
    )
    val tokens = presets.first { it.first == preset }.second.copy(
        surfaceAlpha = opacity,
        refractionStrength = refraction,
        blurStrength = blur,
        chromaticAberration = chromatic,
        iridescence = iridescence,
        opticalThickness = thickness,
        perimeterLensStrength = perimeterLens,
        swirl = swirl,
        opticalDebugMode = when (debugMode) {
            "Raw" -> 1f
            "Blur" -> 2f
            "Shift" -> 3f
            "Lens" -> 4f
            "Shader" -> 5f
            "Brush" -> 6f
            "Solid" -> 7f
            "FX" -> 8f
            "Core" -> 9f
            "Layer" -> 10f
            "Copy" -> 11f
            "Echo" -> 12f
            else -> 0f
        },
    )

    LiquidGlassBackdrop(
        modifier = Modifier.fillMaxSize(),
        background = {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    loaded.asImageBitmap(),
                    contentDescription = "Selected glass test background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.12f)))
            } else {
                SceneBackground(scenes.first { it.name == sceneName })
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text(
                "LIQUEED / LAB",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
            )
            Text(
                "Liquid-volume optics · 0.5 alpha",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
            )

            VoiceCapsulePreview(tokens)

            SectionLabel("ONE MATERIAL · MULTIPLE SHAPES")
            MaterialShapeGallery(tokens)
            WeatherGlassPreview(tokens)

            SectionLabel("BACKDROP")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                scenes.forEach { scene ->
                    LiquidGlassPill(
                        Modifier.weight(1f).heightIn(min = 46.dp)
                            .testTag("scene-${scene.name}")
                            .clickable {
                                sceneName = scene.name
                                customImage = null
                            },
                        tokens = if (customImage == null && sceneName == scene.name) {
                            LiquidGlassPresets.Aurora
                        } else LiquidGlassPresets.Frosted,
                    ) {
                        Text(
                            scene.name,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            LiquidGlassButton(
                onClick = { picker.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                tokens = tokens,
            ) {
                Text(
                    if (customImage == null) "Choose photo from device" else "Change custom photo",
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
            }
            if (customImage != null) {
                Text(
                    "Clear custom photo",
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { customImage = null },
                )
            }

            SectionLabel("RENDERER DIAGNOSTICS")
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                    listOf("Material", "Raw", "Blur", "Shift"),
                    listOf("Lens", "Solid", "Brush", "Shader", "FX"),
                    listOf("Core", "Layer"),
                    listOf("Copy", "Echo"),
                ).forEach { modes ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        modes.forEach { mode ->
                            LiquidGlassPill(
                                Modifier.weight(1f).heightIn(min = 42.dp)
                                    .testTag("debug-mode-$mode")
                                    .clickable { debugMode = mode },
                                tokens = if (debugMode == mode) LiquidGlassPresets.Clear else LiquidGlassPresets.Frosted,
                            ) {
                                Text(
                                    mode,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
            Text(
                when (debugMode) {
                    "Raw" -> "Raw backdrop with rotated colours — lines must stay aligned; magenta = no pixels"
                    "Blur" -> "Blur kernel only — refraction disabled"
                    "Shift" -> "Known 48px+ horizontal sample shift — pipeline check"
                    "Lens" -> "Lens coordinate mapping only — no lighting or tint"
                    "Solid" -> "Solid magenta via Compose draw — tests state and drawing"
                    "Brush" -> "Standalone AGSL ShaderBrush — bypasses backdrop and RenderEffect"
                    "Shader" -> "Production optical RuntimeShader probe through RenderEffect"
                    "FX" -> "Synthetic cyan layer -> simple AGSL RenderEffect; magenta means applied"
                    "Core" -> "Synthetic cyan layer -> production shader raw sample; cyan means child sampling works"
                    "Layer" -> "Captured source layer drawn directly, tinted green"
                    "Copy" -> "Real source copied into padded GraphicsLayer; no RenderEffect"
                    "Echo" -> "Same padded copy passed through an identity RuntimeShader"
                    else -> "Full liquid material"
                },
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
            )

            SectionLabel("MATERIAL")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { item ->
                    LiquidGlassPill(
                        Modifier.weight(1f).heightIn(min = 46.dp).clickable { preset = item.first },
                        tokens = if (preset == item.first) LiquidGlassPresets.Aurora else LiquidGlassPresets.Frosted,
                    ) {
                        Text(
                            item.first,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            LiquidGlassSwitch(
                checked = enabled,
                onCheckedChange = { enabled = it },
                modifier = Modifier.fillMaxWidth(),
                label = "Enable live controls",
                tokens = tokens,
            )
            OpticalSlider(
                "Volume / refraction",
                refraction,
                { refraction = it },
                enabled,
                tokens,
            )
            OpticalSlider("Surface blur", blur, { blur = it }, enabled, tokens)
            OpticalSlider("Body transparency", opacity, { opacity = it }, enabled, tokens)
            OpticalSlider("Edge dispersion", chromatic, { chromatic = it }, enabled, tokens)
            OpticalSlider("Internal reflections", iridescence, { iridescence = it }, enabled, tokens)
            OpticalSlider("Optical thickness", thickness, { thickness = it }, enabled, tokens)
            OpticalSlider("Perimeter lens", perimeterLens, { perimeterLens = it }, enabled, tokens)
            OpticalSlider("Swirl", swirl, { swirl = it }, enabled, tokens)

            LiquidGlassSurface(
                Modifier.fillMaxWidth(),
                RoundedCornerShape(24.dp),
                tokens.copy(surfaceAlpha = 0.08f, blurStrength = 0.04f),
            ) {
                Column(
                    Modifier.padding(17.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text("DEVICE DIAGNOSTICS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    DiagnosticLine("Android API", android.os.Build.VERSION.SDK_INT.toString())
                    DiagnosticLine(
                        "Renderer",
                        if (android.os.Build.VERSION.SDK_INT >= 33) "AGSL · Liquid-volume shader"
                        else if (android.os.Build.VERSION.SDK_INT >= 31) "Native blur fallback"
                        else "Translucent fallback",
                    )
                    DiagnosticLine("Backdrop", if (customImage != null) "Device photo" else sceneName)
                    DiagnosticLine("Material", preset)
                    DiagnosticLine("Shader mode", debugMode)
                }
            }

            LiquidGlassButton(
                onClick = {
                    sceneName = "Ref Field"
                    customImage = null
                    preset = "Clear"
                    opacity = 0.0f
                    refraction = 1.0f
                    blur = 0.06f
                    chromatic = 1.0f
                    iridescence = 1.0f
                    thickness = 1.0f
                    perimeterLens = 1.0f
                    swirl = 0.0f
                    debugMode = "Material"
                    enabled = true
                },
                modifier = Modifier.fillMaxWidth().testTag("reset-reference-material"),
                tokens = tokens,
            ) {
                Text(
                    "Reset to reference material",
                    color = Color.White,
                    fontSize = 13.sp,
                )
            }
            Text(
                "Liqueed · 0.5.0 · Optical engine test",
                color = Color.White.copy(alpha = 0.52f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(96.dp))
        }

        var selectedTab by remember { mutableIntStateOf(1) }
        LiquidGlassTabBar(
            tabs = sampleTabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 28.dp, vertical = 14.dp),
            tokens = tokens,
        )
    }
}

private val sampleTabs = listOf(
    LiquidGlassTab("Home") { tint -> TabGlyph(0, tint) },
    LiquidGlassTab("Analytics") { tint -> TabGlyph(1, tint) },
    LiquidGlassTab("People") { tint -> TabGlyph(2, tint) },
)

@Composable
private fun TabGlyph(kind: Int, tint: Color) {
    Canvas(Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        when (kind) {
            0 -> {
                val roof = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    lineTo(w * 0.94f, h * 0.48f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.82f, h * 0.9f)
                    lineTo(w * 0.18f, h * 0.9f)
                    lineTo(w * 0.18f, h * 0.48f)
                    lineTo(w * 0.06f, h * 0.48f)
                    close()
                }
                drawPath(roof, tint)
            }
            1 -> {
                drawRoundRect(tint, Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f), androidx.compose.ui.geometry.CornerRadius(w * 0.26f), style = Stroke(w * 0.14f))
                val line = Path().apply {
                    moveTo(w * 0.26f, h * 0.62f)
                    lineTo(w * 0.42f, h * 0.46f)
                    lineTo(w * 0.54f, h * 0.56f)
                    lineTo(w * 0.72f, h * 0.36f)
                }
                drawPath(line, tint, style = Stroke(w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            else -> {
                drawCircle(tint, w * 0.18f, Offset(w * 0.38f, h * 0.3f))
                drawCircle(tint, w * 0.14f, Offset(w * 0.72f, h * 0.36f))
                drawRoundRect(tint, Offset(w * 0.1f, h * 0.55f), Size(w * 0.56f, h * 0.36f), androidx.compose.ui.geometry.CornerRadius(w * 0.18f))
                drawRoundRect(tint, Offset(w * 0.58f, h * 0.6f), Size(w * 0.34f, h * 0.31f), androidx.compose.ui.geometry.CornerRadius(w * 0.14f))
            }
        }
    }
}

@Composable
private fun VoiceCapsulePreview(tokens: LiquidGlassTokens) {
    val capsuleTokens = tokens.copy(
        radius = 48.dp,
        elevation = 24.dp,
        blurStrength = tokens.blurStrength,
        surfaceAlpha = tokens.surfaceAlpha,
        opticalThickness = tokens.opticalThickness,
        perimeterLensStrength = tokens.perimeterLensStrength,
    )
    LiquidGlassSurface(
        Modifier.fillMaxWidth().height(100.dp),
        RoundedCornerShape(50),
        capsuleTokens,
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MicrophoneGlyph()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("Listening", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                Text(
                    "00:05",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp,
                )
            }
            LiquidGlassSurface(
                Modifier.size(58.dp),
                CircleShape,
                capsuleTokens.copy(
                    radius = 29.dp,
                    surfaceAlpha = tokens.surfaceAlpha,
                    blurStrength = tokens.blurStrength,
                    refractionStrength = tokens.refractionStrength,
                ),
            ) {
                Canvas(Modifier.fillMaxSize().padding(20.dp)) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.95f),
                        topLeft = Offset(size.width * 0.18f, size.height * 0.18f),
                        size = Size(size.width * 0.64f, size.height * 0.64f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.12f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialShapeGallery(tokens: LiquidGlassTokens) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlassSurface(Modifier.weight(1f).height(58.dp), CircleShape, tokens) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("PILL", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        LiquidGlassSurface(Modifier.size(58.dp), CircleShape, tokens) {
            Canvas(Modifier.fillMaxSize().padding(17.dp)) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = size.minDimension * 0.37f,
                    style = Stroke(width = 1.7.dp.toPx()),
                )
                drawCircle(color = Color.White.copy(alpha = 0.42f), radius = size.minDimension * 0.17f)
            }
        }
        LiquidGlassSurface(Modifier.weight(1f).height(58.dp), RoundedCornerShape(22.dp), tokens) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("SOFT TILE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WeatherGlassPreview(tokens: LiquidGlassTokens) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth().height(166.dp),
        shape = RoundedCornerShape(28.dp),
        tokens = tokens.copy(radius = 28.dp),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("SUNDAY  ·  APRIL 12", color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, letterSpacing = 1.2.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("28°", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Light)
                        Text("C", color = Color.White.copy(alpha = 0.92f), fontSize = 27.sp, modifier = Modifier.padding(bottom = 7.dp, start = 3.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Canvas(Modifier.size(34.dp)) {
                        drawCircle(Color(0xFFFFF3C4), radius = size.minDimension * 0.23f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        for (i in 0 until 8) {
                            val angle = i * (Math.PI.toFloat() / 4f)
                            val start = Offset(center.x + kotlin.math.cos(angle) * size.minDimension * 0.32f, center.y + kotlin.math.sin(angle) * size.minDimension * 0.32f)
                            val end = Offset(center.x + kotlin.math.cos(angle) * size.minDimension * 0.46f, center.y + kotlin.math.sin(angle) * size.minDimension * 0.46f)
                            drawLine(Color(0xFFFFF3C4), start, end, strokeWidth = 1.5.dp.toPx())
                        }
                    }
                    Text("Feels like 26°", color = Color.White, fontSize = 11.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { index, day ->
                    Text(
                        day,
                        color = if (index == 3) Color(0xFF153F36) else Color.White.copy(alpha = 0.92f),
                        fontSize = 10.sp,
                        fontWeight = if (index == 3) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier
                            .background(if (index == 3) Color.White.copy(alpha = 0.92f) else Color.Transparent, RoundedCornerShape(11.dp))
                            .padding(horizontal = 7.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MicrophoneGlyph() {
    Canvas(Modifier.size(width = 22.dp, height = 30.dp)) {
        val cx = size.width / 2f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - size.width * 0.17f, size.height * 0.08f),
            size = Size(size.width * 0.34f, size.height * 0.52f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.18f),
            style = Stroke(width = 1.7.dp.toPx()),
        )
        drawArc(
            color = Color.White,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.15f, size.height * 0.25f),
            size = Size(size.width * 0.70f, size.height * 0.60f),
            style = Stroke(width = 1.7.dp.toPx()),
        )
        drawLine(
            Color.White,
            Offset(cx, size.height * 0.82f),
            Offset(cx, size.height * 0.96f),
            strokeWidth = 1.7.dp.toPx(),
        )
        drawLine(
            Color.White,
            Offset(cx - size.width * 0.20f, size.height * 0.96f),
            Offset(cx + size.width * 0.20f, size.height * 0.96f),
            strokeWidth = 1.7.dp.toPx(),
        )
    }
}

@Composable
private fun OpticalSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean,
    tokens: LiquidGlassTokens,
) {
    LiquidGlassSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        valueRange = 0f..1f,
        label = "$label · ${(value * 100).toInt()}%",
        enabled = enabled,
        tokens = tokens,
    )
}

@Composable
private fun SectionLabel(value: String) {
    Text(
        value,
        color = Color.White.copy(alpha = 0.75f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
    )
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SceneBackground(scene: Scene) {
    Canvas(Modifier.fillMaxSize()) {
        if (scene.name == "Ref Field") {
            val horizon = size.height * 0.43f
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF8FD4E0),
                    0.38f to Color(0xFFB9D9CF),
                    0.43f to Color(0xFF9DC98E),
                    1.0f to Color(0xFF285D35),
                )
            )
            drawLine(
                color = Color(0xFFE7F7E8).copy(alpha = 0.8f),
                start = Offset(0f, horizon),
                end = Offset(size.width, horizon),
                strokeWidth = 2.dp.toPx(),
            )
            val stepX = 28.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = Color.White.copy(alpha = 0.20f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 0.65.dp.toPx(),
                )
                x += stepX
            }
            val stepY = 28.dp.toPx()
            var y = 0f
            while (y <= size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.65.dp.toPx(),
                )
                y += stepY
            }
            var blade = 0
            while (blade < 180) {
                val bx = size.width * blade / 180f
                val height = size.height * (0.05f + ((blade * 37) % 17) / 180f)
                drawLine(
                    color = Color(0xFFB7E28B).copy(alpha = 0.34f),
                    start = Offset(bx, size.height),
                    end = Offset(bx + ((blade % 5) - 2) * 7f, size.height - height),
                    strokeWidth = 0.8.dp.toPx(),
                )
                blade++
            }
            drawCircle(
                color = Color.White.copy(alpha = 0.62f),
                radius = 52.dp.toPx(),
                center = Offset(size.width * 0.18f, size.height * 0.68f),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFF174E63).copy(alpha = 0.70f),
                radius = 34.dp.toPx(),
                center = Offset(size.width * 0.78f, size.height * 0.75f),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            return@Canvas
        }
        drawRect(Brush.linearGradient(scene.colors, start = Offset.Zero, end = Offset(size.width, size.height)))

        data class Orb(val x: Float, val y: Float, val radius: Float, val tint: Color)
        val orbs = listOf(
            Orb(0.08f, 0.12f, 0.18f, scene.accents[0]),
            Orb(0.34f, 0.08f, 0.20f, scene.accents[1]),
            Orb(0.70f, 0.12f, 0.18f, scene.accents[0]),
            Orb(0.96f, 0.28f, 0.20f, scene.accents[2]),
            Orb(0.16f, 0.48f, 0.22f, scene.accents[2]),
            Orb(0.48f, 0.43f, 0.19f, scene.accents[0]),
            Orb(0.82f, 0.54f, 0.21f, scene.accents[1]),
            Orb(0.04f, 0.84f, 0.22f, scene.accents[1]),
            Orb(0.36f, 0.90f, 0.20f, scene.accents[0]),
            Orb(0.70f, 0.88f, 0.23f, scene.accents[2]),
            Orb(1.00f, 0.94f, 0.20f, scene.accents[0]),
        )
        val gridStep = 34.dp.toPx()
        var gridX = 0f
        while (gridX < size.width) {
            drawLine(
                color = Color.White.copy(alpha = 0.075f),
                start = Offset(gridX, 0f),
                end = Offset(gridX, size.height),
                strokeWidth = 0.8.dp.toPx(),
            )
            gridX += gridStep
        }
        var gridY = 0f
        while (gridY < size.height) {
            drawLine(
                color = Color.White.copy(alpha = 0.075f),
                start = Offset(0f, gridY),
                end = Offset(size.width, gridY),
                strokeWidth = 0.8.dp.toPx(),
            )
            gridY += gridStep
        }
        val radiusUnit = size.minDimension
        orbs.forEach { orb ->
            val radius = radiusUnit * orb.radius
            val center = Offset(size.width * orb.x, size.height * orb.y)
            val lightCenter = Offset(center.x - radius * 0.30f, center.y - radius * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFB6D7F2).copy(alpha = 0.95f),
                        orb.tint.copy(alpha = 0.84f),
                        Color(0xFF102947).copy(alpha = 0.96f),
                    ),
                    center = lightCenter,
                    radius = radius * 1.55f,
                ),
                radius = radius,
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = radius * 0.90f,
                center = center,
                style = Stroke(width = radius * 0.035f),
            )
        }
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.16f))
            )
        )
    }
}
