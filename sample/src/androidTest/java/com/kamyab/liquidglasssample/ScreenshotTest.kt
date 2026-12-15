package com.kamyab.liquidglasssample

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/** Saves screenshots of the sample app for visual review; it asserts nothing about pixels. */
class ScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun shell(command: String) {
        val fd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes() }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        SystemClock.sleep(700)
        shell("screencap -p /data/local/tmp/liqueed-shots/$name.png")
    }

    private fun select(label: String) {
        val tag = when (label) {
            "Ref Field", "Aurora", "Sunset", "Ocean", "Mono" -> "scene-$label"
            "Reset to reference material" -> "reset-reference-material"
            else -> "debug-mode-$label"
        }
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun top() {
        compose.onNodeWithText("LIQUEED / LAB").performScrollTo()
    }

    @Test
    fun captureModesAndScenes() {
        shell("mkdir -p /data/local/tmp/liqueed-shots")
        for (mode in listOf("Material", "Raw", "Blur", "Shift", "Lens")) {
            select(mode)
            top()
            shot("ref-${mode.lowercase()}")
        }
        select("Material")
        select("Aurora")
        top()
        shot("aurora-material")
        select("Ocean")
        top()
        shot("ocean-material")
        select("Reset to reference material")
        shot("ref-lower")
    }
}
