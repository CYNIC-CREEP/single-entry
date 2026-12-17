package icu.freefeng.singleentry.update

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseHighlightsTest {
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
    }

    @Test
    fun acknowledgedAndUnlistedVersionsHaveNoHighlights() {
        assertNull(unreadReleaseHighlights("1.5.0", "1.5.0"))
        assertNull(unreadReleaseHighlights("1.5.1", "1.5.1"))
        assertNull(unreadReleaseHighlights("1.5.2", "1.5.2"))
        assertNull(unreadReleaseHighlights("1.5.3", null))
    }

    @Test
    fun betaAndReleaseCandidatesHaveNoHighlights() {
        assertNull(unreadReleaseHighlights("1.5.0beta15", null))
        assertNull(unreadReleaseHighlights("1.5.0-rc.1", null))
        assertNull(unreadReleaseHighlights("1.5.1beta22", null))
        assertNull(unreadReleaseHighlights("1.5.2beta11", null))
    }
}
