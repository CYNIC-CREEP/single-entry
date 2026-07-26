package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SizePreferenceMigrationTest {
    @Test
    fun `legacy three stop values migrate to continuous percentages`() {
        assertEquals(0f, decodeSizePercent(0, schemaVersion = 1))
        assertEquals(50f, decodeSizePercent(1, schemaVersion = 1))
        assertEquals(100f, decodeSizePercent(2, schemaVersion = 1))
    }

    @Test
    fun `missing legacy value keeps standard size`() {
        assertEquals(DEFAULT_SIZE_PERCENT, decodeSizePercent(null, schemaVersion = 1))
    }

    @Test
    fun `continuous values remain precise and are clamped`() {
        assertEquals(37.5f, decodeSizePercent(37.5, CONTINUOUS_SIZE_SCHEMA_VERSION))
        assertEquals(0f, decodeSizePercent(-8f, CONTINUOUS_SIZE_SCHEMA_VERSION))
        assertEquals(100f, decodeSizePercent(112f, CONTINUOUS_SIZE_SCHEMA_VERSION))
        assertEquals(DEFAULT_SIZE_PERCENT, decodeSizePercent(Float.NaN, CONTINUOUS_SIZE_SCHEMA_VERSION))
    }
}
