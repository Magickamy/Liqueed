package com.kamyab.liquidglass

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Finds which way of recording a backdrop layer and replaying it elsewhere draws nothing.
 * Uses no glass code. A solid backdrop is recorded into a GraphicsLayer, an opaque black
 * cover hides the real backdrop, and a small node replays the layer on top of the cover.
 * The pixel under that node is the backdrop colour only if the replay drew something.
 */
class BackdropReplayMatrixTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private enum class Record { LibraryStyle, DirectRect, RecordOnly }
    private enum class Replay { Plain, Clipped, Translated, ViaCopyLayer }

    private val backdrop = Color(20 / 255f, 180 / 255f, 60 / 255f)
    private val expected = Triple(20, 180, 60)

    private var record by mutableStateOf(Record.LibraryStyle)
    private var replay by mutableStateOf(Replay.Plain)

    private fun screencap(): Bitmap {
        val fd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("screencap -p")
        return ParcelFileDescriptor.AutoCloseInputStream(fd).use { BitmapFactory.decodeStream(it) }
            ?: error("screencap returned no image")
    }

    private fun DrawScope.pixelSize() = IntSize(size.width.roundToInt(), size.height.roundToInt())

    private fun GraphicsLayer.recordWith(scope: DrawScope, block: DrawScope.() -> Unit) {
        record(density = scope, layoutDirection = scope.layoutDirection, size = scope.pixelSize(), block = block)
    }

    @Test
    fun layerReplayMatrix() {
        compose.setContent {
            val layer = rememberGraphicsLayer()
            val copy = rememberGraphicsLayer()

            val recordModifier = when (record) {
                Record.LibraryStyle -> Modifier.drawWithContent {
                    layer.recordWith(this) { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                }
                Record.DirectRect -> Modifier.drawWithContent {
                    layer.recordWith(this) { drawRect(backdrop) }
                    drawLayer(layer)
                }
                Record.RecordOnly -> Modifier.drawWithContent {
                    layer.recordWith(this) { this@drawWithContent.drawContent() }
                    drawContent()
                }
            }
            val replayModifier = when (replay) {
                Replay.Plain -> Modifier.drawBehind { drawLayer(layer) }
                Replay.Clipped -> Modifier.clip(RoundedCornerShape(50)).drawBehind { drawLayer(layer) }
                Replay.Translated -> Modifier.drawBehind { translate(-100f, -100f) { drawLayer(layer) } }
                Replay.ViaCopyLayer -> Modifier.drawBehind {
                    copy.recordWith(this) { drawLayer(layer) }
                    drawLayer(copy)
                }
            }

            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().then(recordModifier)) {
                    Box(Modifier.fillMaxSize().background(backdrop))
                }
                Box(Modifier.fillMaxSize().background(Color.Black))
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(200.dp, 100.dp).then(replayModifier))
                }
            }
        }

        // The first capture after setContent can be a stale frame, so take one and discard it.
        compose.waitForIdle()
        SystemClock.sleep(600)
        screencap()

        val report = StringBuilder()
        var empty = 0
        for (r in Record.values()) {
            for (p in Replay.values()) {
                compose.runOnUiThread { record = r; replay = p }
                compose.waitForIdle()
                SystemClock.sleep(500)
                val shot = screencap()
                val px = shot.getPixel(shot.width / 2, shot.height / 2)
                val got = Triple(
                    android.graphics.Color.red(px),
                    android.graphics.Color.green(px),
                    android.graphics.Color.blue(px),
                )
                val ok = abs(got.first - expected.first) <= 6 &&
                    abs(got.second - expected.second) <= 6 &&
                    abs(got.third - expected.third) <= 6
                if (!ok) empty++
                report.append(" ; $r/$p=${if (ok) "OK" else "EMPTY$got"}")
            }
        }
        // One line: the Gradle console shows only the first two lines of a failure message.
        assertTrue("$empty of 12 replayed nothing (expected $expected)$report", empty == 0)
    }
}
