package com.kamyab.liquidglass

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntSize
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Separates the screenshot path from the graphics pipeline, using no glass code at all.
 *
 * Opaque primary colours are drawn three ways and each is read back with two independent
 * screenshot methods. Which row first reads wrong shows where the colour is lost:
 *  - plain Compose wrong in both capture methods: the display or window, not our pipeline;
 *  - plain right but the recorded layer wrong: GraphicsLayer replay;
 *  - layer right but the RuntimeShader RenderEffect wrong: the RenderEffect path.
 * Each test prints every reading, so one run is enough to classify the fault.
 */
class ScreenshotPipelineTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private enum class Variant { Plain, Layer, ShaderEffect }

    private class Swatch(val name: String, val color: Color, val rgb: Triple<Int, Int, Int>)

    private val swatches = listOf(
        Swatch("red", Color(1f, 0f, 0f), Triple(255, 0, 0)),
        Swatch("green", Color(0f, 1f, 0f), Triple(0, 255, 0)),
        Swatch("blue", Color(0f, 0f, 1f), Triple(0, 0, 255)),
        Swatch("magenta", Color(1f, 0f, 1f), Triple(255, 0, 255)),
        Swatch("white", Color(1f, 1f, 1f), Triple(255, 255, 255)),
        Swatch("gray128", Color(128 / 255f, 128 / 255f, 128 / 255f), Triple(128, 128, 128)),
    )

    private var color by mutableStateOf(Color.Red)

    private fun screencap(): Bitmap {
        val fd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("screencap -p")
        return ParcelFileDescriptor.AutoCloseInputStream(fd).use { BitmapFactory.decodeStream(it) }
            ?: error("screencap returned no image")
    }

    private fun uiAutomationShot(): Bitmap =
        InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()

    private fun centre(bitmap: Bitmap) = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)

    private fun rgb(pixel: Int) =
        Triple(android.graphics.Color.red(pixel), android.graphics.Color.green(pixel), android.graphics.Color.blue(pixel))

    private fun close(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>) =
        abs(a.first - b.first) <= 6 && abs(a.second - b.second) <= 6 && abs(a.third - b.third) <= 6

    private fun DrawScope.recordInto(layer: androidx.compose.ui.graphics.layer.GraphicsLayer) {
        layer.record(
            density = this,
            layoutDirection = layoutDirection,
            size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        ) {
            drawRect(color)
        }
    }

    private fun run(variant: Variant) {
        compose.setContent {
            val layer = rememberGraphicsLayer()
            val modifier = when (variant) {
                Variant.Plain -> Modifier.background(color)
                Variant.Layer -> Modifier.drawWithContent {
                    recordInto(layer)
                    layer.renderEffect = null
                    drawLayer(layer)
                }
                Variant.ShaderEffect -> Modifier.drawWithContent {
                    recordInto(layer)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        // Ignores its input and returns the swatch colour at full alpha.
                        val shader = RuntimeShader(
                            """
                            uniform shader background;
                            uniform half4 uColor;
                            half4 main(float2 p) { return uColor; }
                            """.trimIndent(),
                        )
                        shader.setFloatUniform("uColor", color.red, color.green, color.blue, 1f)
                        layer.renderEffect =
                            PlatformRenderEffect.createRuntimeShaderEffect(shader, "background")
                                .asComposeRenderEffect()
                    }
                    drawLayer(layer)
                }
            }
            Box(Modifier.fillMaxSize().then(modifier))
        }

        val report = StringBuilder()
        var failures = 0
        for (swatch in swatches) {
            compose.runOnUiThread { color = swatch.color }
            compose.waitForIdle()
            SystemClock.sleep(400)
            val viaUiAutomation = rgb(centre(uiAutomationShot()))
            val viaScreencap = rgb(centre(screencap()))
            val ok = close(viaUiAutomation, swatch.rgb) && close(viaScreencap, swatch.rgb)
            if (!ok) failures++
            report.append(
                "\n  ${swatch.name}: expected ${swatch.rgb} takeScreenshot=$viaUiAutomation " +
                    "screencap=$viaScreencap ${if (ok) "ok" else "WRONG"}",
            )
        }
        val attributes = compose.activity.window.attributes
        report.append(
            "\n  window: dimAmount=${attributes.dimAmount} screenBrightness=${attributes.screenBrightness} " +
                "alpha=${attributes.alpha} decorViewAlpha=${compose.activity.window.decorView.alpha} " +
                "sdk=${Build.VERSION.SDK_INT}",
        )
        assertTrue("$variant: $failures of ${swatches.size} swatches wrong.$report", failures == 0)
    }

    @Test
    fun plainComposeColoursReachBothScreenshotPaths() = run(Variant.Plain)

    @Test
    fun recordedGraphicsLayerColoursReachBothScreenshotPaths() = run(Variant.Layer)

    @Test
    fun runtimeShaderRenderEffectColoursReachBothScreenshotPaths() = run(Variant.ShaderEffect)
}
