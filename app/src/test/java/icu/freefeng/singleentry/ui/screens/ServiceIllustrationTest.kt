package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.multiExpenseItemOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceIllustrationTest {
    @Test
    fun newServiceLabelsHaveTheirOwnRegisteredFilledArtwork() {
        assertEquals(13, serviceIllustrationKinds.size)
        assertEquals(13, serviceIllustrationKinds.values.toSet().size)
        serviceIllustrationKinds.forEach { (labelId, kind) ->
            val item = requireNotNull(multiExpenseItemOf(labelId))
            assertEquals(labelId, kind, multiLeafIconKindFor(item))
            assertTrue(kind, kind in illustratedCategoryMarkerKinds)
            assertTrue(kind, serviceIllustrations.getValue(kind).any { it.fill.alpha == 1f })
        }
    }
}
