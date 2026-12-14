package com.kamyab.liquidglass

import com.kamyab.liquidglass.theme.LiquidGlassPresets
import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidGlassTokensTest {
    @Test fun presetsExposeValidIntensityValues() {
        listOf(LiquidGlassPresets.Clear, LiquidGlassPresets.Frosted, LiquidGlassPresets.Aurora, LiquidGlassPresets.Smoke)
            .forEach {
                assertEquals(true, it.blurStrength in 0f..1f)
                assertEquals(true, it.refractionStrength in 0f..1f)
                assertEquals(true, it.surfaceAlpha in 0f..1f)
            }
    }
}
