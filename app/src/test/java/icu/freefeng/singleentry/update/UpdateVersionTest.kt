package icu.freefeng.singleentry.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test fun publicManifestAcceptsOnlyStableVersionNames() {
        listOf("1.3.11", "1.5.0", "12.3.14").forEach { assertTrue(isStableUpdateVersion(it)) }
        listOf("1.5.0beta1", "1.5.0-beta.2", "1.5.0rc1", "1.5").forEach { assertFalse(isStableUpdateVersion(it)) }
    }
}
