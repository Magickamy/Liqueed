package com.kamyab.liquidglass

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.test.platform.app.InstrumentationRegistry
import com.kamyab.liquidglass.core.LiquidGlassBackdrop
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassTokens
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Renders a coordinate-encoded backdrop behind one glass surface and reads the composited
 * screen. Red encodes x and green encodes y (in 8px cells), so every sampled pixel says
 * where in the backdrop it came from. Debug modes are switched after first composition,
 * exactly as the sample app does.
 */
class LiquidGlassPipelineTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var mode by mutableStateOf(0f)
    private var blueLevel by mutableStateOf(64)
    private var surfaceY by mutableStateOf(400)
    private var origin = Offset.Zero
    private var surfaceTopLeft = Offset.Zero
    private var surfaceSize = Size.Zero

    @Before
    fun setUp() {
        compose.setContent {
            LiquidGlassBackdrop(
                modifier = Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() },
                background = {
                    Canvas(Modifier.fillMaxSize()) {
                        var y = 0
                        while (y < size.height) {
                            var x = 0
                            while (x < size.width) {
                                drawRect(
                                    Color(red = (x / 8) % 256, green = (y / 8) % 256, blue = blueLevel),
                                    topLeft = Offset(x.toFloat(), y.toFloat()),
                                    size = Size(8f, 8f),
                                )
                                x += 8
                            }
                            y += 8
                        }
                    }
                },
            ) {
                // Opaque foreground cover hides the original backdrop behind the glass.
                // Debug modes must therefore display pixels replayed from the captured layer;
                // an empty/transparent GraphicsLayer can no longer pass by revealing the source.
                Box(Modifier.fillMaxSize().background(Color.Black))
                Box(Modifier.offset { IntOffset(120, surfaceY) }) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .size(width = 240.dpValue, height = 120.dpValue)
                            .onGloballyPositioned {
                                surfaceTopLeft = it.positionInWindow()
                                surfaceSize = Size(it.size.width.toFloat(), it.size.height.toFloat())
                            },
                        shape = RoundedCornerShape(50),
                        tokens = LiquidGlassTokens(
                            surfaceAlpha = 0f,
                            elevation = 0.dpValue,
                            borderWidth = 0.dpValue,
                            blurStrength = 0f,
                            refractionStrength = 0.96f,
                            opticalDebugMode = mode,
                        ),
                    ) {}
                }
            }
        }
    }

    private fun capture(debugMode: Float): Bitmap {
        compose.runOnUiThread { mode = debugMode }
        compose.waitForIdle()
        SystemClock.sleep(400)
        return InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
    }

    private fun screenOffset(): IntOffset {
        val location = IntArray(2)
        compose.activity.window.decorView.getLocationOnScreen(location)
        return IntOffset(location[0], location[1])
    }

    /** Screen pixel at a fraction of the surface, plus its offset inside the backdrop. */
    private fun probe(shot: Bitmap, fx: Float, fy: Float): Pair<Int, Offset> {
        val point = surfaceTopLeft + Offset(surfaceSize.width * fx, surfaceSize.height * fy)
        val screen = screenOffset()
        val pixel = shot.getPixel(point.x.toInt() + screen.x, point.y.toInt() + screen.y)
        return pixel to (point - origin)
    }

    private fun describe(pixel: Int) =
        "rgb(${AndroidColor.red(pixel)}, ${AndroidColor.green(pixel)}, ${AndroidColor.blue(pixel)})"

    private fun near(a: Int, b: Int) = abs(a - b) <= 4

    private fun assertBackdropAligned(shot: Bitmap, fx: Float, fy: Float, blue: Int = 64) {
        val (pixel, at) = probe(shot, fx, fy)
        val expectedRed = (at.x.toInt() / 8) % 256
        val expectedGreen = (at.y.toInt() / 8) % 256
        assertTrue(
            "Backdrop at ($fx, $fy) expected rgb($expectedRed, $expectedGreen, $blue), was ${describe(pixel)}",
            near(AndroidColor.red(pixel), expectedRed) &&
                near(AndroidColor.green(pixel), expectedGreen) &&
                near(AndroidColor.blue(pixel), blue),
        )
    }

    /** Raw mode rotates channels: screen (r, g, b) = backdrop (g, b, r). */
    private fun assertRawAligned(shot: Bitmap, fx: Float, fy: Float, blue: Int = 64) {
        val (pixel, at) = probe(shot, fx, fy)
        val red = (at.x.toInt() / 8) % 256
        val green = (at.y.toInt() / 8) % 256
        assertTrue(
            "Raw at ($fx, $fy) expected rgb($green, $blue, $red), was ${describe(pixel)}",
            near(AndroidColor.red(pixel), green) &&
                near(AndroidColor.green(pixel), blue) &&
                near(AndroidColor.blue(pixel), red),
        )
    }

    @Test
    fun capturedBackdropLayerContainsVisiblePixels() {
        // Mode 10 draws the captured GraphicsLayer directly, then applies a 35% green overlay.
        // The opaque black content cover above makes this independent of the visible backdrop.
        val (pixel, at) = probe(capture(10f), 0.5f, 0.5f)
        val sourceRed = (at.x.toInt() / 8) % 256
        val sourceGreen = (at.y.toInt() / 8) % 256
        val sourceBlue = 64
        val expectedRed = (sourceRed * 0.65f).toInt()
        val expectedGreen = (sourceGreen * 0.65f + 255f * 0.35f).toInt()
        val expectedBlue = (sourceBlue * 0.65f).toInt()
        assertTrue(
            "Captured layer red expected $expectedRed, was ${AndroidColor.red(pixel)} (${describe(pixel)})",
            near(AndroidColor.red(pixel), expectedRed),
        )
        assertTrue(
            "Captured layer green expected $expectedGreen, was ${AndroidColor.green(pixel)} (${describe(pixel)})",
            near(AndroidColor.green(pixel), expectedGreen),
        )
        assertTrue(
            "Captured layer blue expected $expectedBlue, was ${AndroidColor.blue(pixel)} (${describe(pixel)})",
            near(AndroidColor.blue(pixel), expectedBlue),
        )
    }

    @Test
    fun paddedBackdropCopyPreservesPixelsBeforeRenderEffect() {
        val shot = capture(11f)
        assertBackdropAligned(shot, 0.5f, 0.5f)
        assertBackdropAligned(shot, 0.2f, 0.3f)
        assertBackdropAligned(shot, 0.8f, 0.7f)
    }

    @Test
    fun identityRenderEffectPreservesPaddedBackdropPixels() {
        val shot = capture(12f)
        assertBackdropAligned(shot, 0.5f, 0.5f)
        assertBackdropAligned(shot, 0.2f, 0.3f)
        assertBackdropAligned(shot, 0.8f, 0.7f)
    }

    @Test
    fun rawShowsTheBackdropPixelsInPlace() {
        val shot = capture(1f)
        assertRawAligned(shot, 0.5f, 0.5f)
        assertRawAligned(shot, 0.2f, 0.3f)
        assertRawAligned(shot, 0.8f, 0.7f)
    }

    @Test
    fun rawStaysAlignedAfterTheSurfaceMoves() {
        capture(1f)
        compose.runOnUiThread { surfaceY = 900 }
        assertRawAligned(capture(1f), 0.5f, 0.5f)
    }

    @Test
    fun glassUpdatesWhenOnlyTheBackdropChanges() {
        capture(1f)
        compose.runOnUiThread { blueLevel = 192 }
        assertRawAligned(capture(1f), 0.5f, 0.5f, blue = 192)
    }

    @Test
    fun samplesMayComeFromOutsideTheGlass() {
        // Near the right cap, the shifted sample lies beyond the surface bounds.
        val (pixel, at) = probe(capture(3f), 0.95f, 0.5f)
        val shift = maxOf(0.96f * minOf(surfaceSize.width, surfaceSize.height) * 0.24f, 48f)
        assertTrue(at.x + shift > surfaceTopLeft.x - origin.x + surfaceSize.width)
        val expectedRed = ((at.x + shift).toInt() / 8) % 256
        assertTrue(
            "Outside sample expected r=$expectedRed, was ${describe(pixel)}",
            near(AndroidColor.red(pixel), expectedRed) && near(AndroidColor.blue(pixel), 64),
        )
    }

    @Test
    fun materialBendsThePerimeterAndKeepsTheCentreClear() {
        val shot = capture(0f)
        val (centre, centreAt) = probe(shot, 0.5f, 0.5f)
        assertTrue(
            "Centre should stay close to the backdrop, was ${describe(centre)}",
            abs(AndroidColor.red(centre) - centreAt.x.toInt() / 8) <= 14 &&
                abs(AndroidColor.green(centre) - centreAt.y.toInt() / 8) <= 14,
        )
        // Lens-only mode has no gloss or tint, so the green channel is the sampled backdrop row.
        // The rim shows content from outside the silhouette, so the top rim reads rows above it.
        val (edge, edgeAt) = probe(capture(4f), 0.5f, 0.03f)
        assertTrue(
            "Top rim should sample from outside the glass: backdrop g=${edgeAt.y.toInt() / 8}, was ${describe(edge)}",
            edgeAt.y.toInt() / 8 - AndroidColor.green(edge) >= 1,
        )
    }

    @Test
    fun productionShaderReadsSyntheticLayerInput() {
        // Mode 9 runs the production RuntimeShader over a locally recorded opaque cyan layer.
        // It isolates the shader child binding from the real backdrop provider and crop offsets.
        val (pixel, _) = probe(capture(9f), 0.5f, 0.5f)
        assertTrue(
            "Production shader should sample opaque cyan synthetic input, was " + describe(pixel),
            AndroidColor.red(pixel) < 40 &&
                AndroidColor.green(pixel) > 210 &&
                AndroidColor.blue(pixel) > 210,
        )
    }

    @Test
    fun realBackdropPassThroughShaderPreservesSampleCoordinates() {
        // Mode 15 samples the real capture with a minimal RenderEffect child shader.
        // Rotated output should retain the backdrop's x/y coordinate encoding.
        val shot = capture(15f)
        assertRawAligned(shot, 0.5f, 0.5f)
        assertRawAligned(shot, 0.2f, 0.3f)
        assertRawAligned(shot, 0.8f, 0.7f)
    }

    @Test
    fun productionRawBranchReadsSyntheticLayerInput() {
        // Mode 14 exercises the exact Raw diagnostic branch, including its channel rotation.
        // An opaque cyan child must be returned as opaque yellow.
        val (pixel, _) = probe(capture(14f), 0.5f, 0.5f)
        assertTrue(
            "Production Raw branch should read cyan synthetic input as yellow, was " + describe(pixel),
            AndroidColor.red(pixel) > 210 &&
                AndroidColor.green(pixel) > 210 &&
                AndroidColor.blue(pixel) < 40,
        )
    }

    @Test
    fun runtimeEffectProbeReadsCapturedBackdropLayer() {
        // Mode 13 applies the minimal child shader to the real padded capture. It should
        // produce magenta only when the RenderEffect child sees non-transparent backdrop pixels.
        val (pixel, _) = probe(capture(13f), 0.5f, 0.5f)
        assertTrue(
            "Minimal RenderEffect should read the real captured layer as magenta, was " + describe(pixel),
            AndroidColor.red(pixel) > 210 &&
                AndroidColor.green(pixel) < 40 &&
                AndroidColor.blue(pixel) > 210,
        )
    }

    @Test
    fun runtimeEffectProbeReadsSyntheticLayerInput() {
        // Mode 8 is the minimal RenderEffect child-sampling control. Cyan input is returned
        // as opaque magenta; transparent child input would leave the patterned backdrop visible.
        val (pixel, _) = probe(capture(8f), 0.5f, 0.5f)
        assertTrue(
            "Minimal RenderEffect probe should return opaque magenta, was " + describe(pixel),
            AndroidColor.red(pixel) > 210 &&
                AndroidColor.green(pixel) < 40 &&
                AndroidColor.blue(pixel) > 210,
        )
    }

    @Test
    fun shaderProbeReachesScreen() {
        val (pixel, _) = probe(capture(5f), 0.5f, 0.5f)
        assertTrue(
            "Shader probe must be magenta, was ${describe(pixel)}",
            AndroidColor.red(pixel) > 180 && AndroidColor.green(pixel) < 80 && AndroidColor.blue(pixel) > 180,
        )
    }

    @Test
    fun shiftSamplesTheBackdropToTheRight() {
        val (pixel, at) = probe(capture(3f), 0.5f, 0.5f)
        val shift = maxOf(0.96f * minOf(surfaceSize.width, surfaceSize.height) * 0.24f, 48f)
        val expectedRed = ((at.x + shift).toInt() / 8) % 256
        val expectedGreen = (at.y.toInt() / 8) % 256
        assertTrue(
            "Shift expected r=$expectedRed g=$expectedGreen, was ${describe(pixel)} (unshifted r=${at.x.toInt() / 8})",
            near(AndroidColor.red(pixel), expectedRed) && near(AndroidColor.green(pixel), expectedGreen),
        )
    }
}

private val Int.dpValue get() = androidx.compose.ui.unit.Dp(this.toFloat())
