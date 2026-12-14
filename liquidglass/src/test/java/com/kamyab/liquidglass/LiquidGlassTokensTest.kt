package com.kamyab.liquidglass

import com.kamyab.liquidglass.theme.LiquidGlassPresets
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassTokensTest {
    @Test
    fun presetsExposeValidIntensityValues() {
        listOf(
            LiquidGlassPresets.Clear,
            LiquidGlassPresets.Frosted,
            LiquidGlassPresets.Aurora,
            LiquidGlassPresets.Smoke,
        ).forEach { preset ->
            assertTrue(preset.blurStrength in 0f..1f)
            assertTrue(preset.refractionStrength in 0f..1f)
            assertTrue(preset.surfaceAlpha in 0f..1f)
            assertTrue(preset.chromaticAberration in 0f..1f)
            assertTrue(preset.iridescence in 0f..1f)
            assertTrue(preset.opticalThickness in 0f..1f)
            assertTrue(preset.perimeterLensStrength in 0f..1f)
        }
    }
}
