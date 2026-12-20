package icu.freefeng.singleentry.update

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseHighlightsTest {
    @Test
    fun release153KeepsFourCompactLinesAtNormalTextSize() {
        val highlights = requireNotNull(unreadReleaseHighlights("1.5.3", "1.5.2"))
        assertEquals(4, highlights.size)
        for (line in highlights) {
            // Budget 13 full-width characters; allow the UI to wrap for larger accessibility fonts.
            val halfWidths = line.sumOf { if (it.code < 128) 1L else 2L }
            assertTrue(line, line.isNotBlank() && line.none { it.isISOControl() } && halfWidths <= 26)
        }
    }

    @Test
    fun firstOpenShowsHighlightsAfterInstallOrUpgrade() {
        assertNotNull(unreadReleaseHighlights("1.5.0", null))
        assertNotNull(unreadReleaseHighlights("1.5.0", "1.3.11"))
        assertNotNull(unreadReleaseHighlights("1.5.0", "1.5.0beta15"))
        assertNotNull(unreadReleaseHighlights("1.5.1", null))
        assertNotNull(unreadReleaseHighlights("1.5.1", "1.5.0"))
        assertNotNull(unreadReleaseHighlights("1.5.1", "1.5.1beta22"))
        assertNotNull(unreadReleaseHighlights("1.5.2", null))
        assertNotNull(unreadReleaseHighlights("1.5.2", "1.5.1"))
        assertNotNull(unreadReleaseHighlights("1.5.2", "1.5.2beta11"))
        assertNotNull(unreadReleaseHighlights("1.5.3", null))
        assertNotNull(unreadReleaseHighlights("1.5.3", "1.5.2"))
        assertNotNull(unreadReleaseHighlights("1.5.3", "1.5.3beta9"))
    }

    @Test
    fun acknowledgedAndUnlistedVersionsHaveNoHighlights() {
        assertNull(unreadReleaseHighlights("1.5.0", "1.5.0"))
        assertNull(unreadReleaseHighlights("1.5.1", "1.5.1"))
        assertNull(unreadReleaseHighlights("1.5.2", "1.5.2"))
        assertNull(unreadReleaseHighlights("1.5.3", "1.5.3"))
        assertNull(unreadReleaseHighlights("1.5.4", null))
    }

    @Test
    fun betaAndReleaseCandidatesHaveNoHighlights() {
        assertNull(unreadReleaseHighlights("1.5.0beta15", null))
        assertNull(unreadReleaseHighlights("1.5.0-rc.1", null))
        assertNull(unreadReleaseHighlights("1.5.1beta22", null))
        assertNull(unreadReleaseHighlights("1.5.2beta11", null))
        assertNull(unreadReleaseHighlights("1.5.3beta9", null))
    }
}
