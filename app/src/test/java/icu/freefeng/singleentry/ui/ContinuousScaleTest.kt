package icu.freefeng.singleentry.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ContinuousScaleTest {
    @Test
    fun `standard percentage remains exact original scale`() {
        assertEquals(1f, continuousScale(50f, minimum = 0.88f, maximum = 1.14f), 0.0001f)
    }

    @Test
    fun `scale interpolates continuously on both sides of standard`() {
        assertEquals(0.88f, continuousScale(0f, minimum = 0.88f, maximum = 1.14f), 0.0001f)
        assertEquals(0.94f, continuousScale(25f, minimum = 0.88f, maximum = 1.14f), 0.0001f)
        assertEquals(1.07f, continuousScale(75f, minimum = 0.88f, maximum = 1.14f), 0.0001f)
        assertEquals(1.14f, continuousScale(100f, minimum = 0.88f, maximum = 1.14f), 0.0001f)
    }

    @Test
    fun `invalid percentage falls back to standard`() {
        assertEquals(1f, continuousScale(Float.NaN, minimum = 0.88f, maximum = 1.14f), 0.0001f)
    }
}
