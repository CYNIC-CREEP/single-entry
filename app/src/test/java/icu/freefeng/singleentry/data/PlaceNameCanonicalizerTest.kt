package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceNameCanonicalizerTest {
    @Test
    fun normalizationFoldsCaseSpacingAndFullWidthPunctuation() {
        assertEquals(
            normalizePlaceNameForComparison("KFC(颍州店)"),
            normalizePlaceNameForComparison(" kｆｃ（颍州店） ")
        )
    }

    @Test
    fun duplicateCheckFindsExactNormalizedName() {
        val existing = Place(id = 7, name = "KFC（颍州店）", kind = PlaceKind.RESTAURANT)

        val conflict = findPlaceNameConflict(
            name = " kfc (颍州店) ",
            kind = PlaceKind.RESTAURANT,
            existing = listOf(existing)
        )

        assertEquals(existing, conflict?.place)
        assertEquals(PlaceNameConflictType.EXACT, conflict?.type)
    }

    @Test
    fun duplicateCheckFindsConservativelySimilarStoreSuffixes() {
        val existing = Place(id = 8, name = "老乡鸡万达店", kind = PlaceKind.RESTAURANT)

        val conflict = findPlaceNameConflict(
            name = "老乡鸡万达旗舰店",
            kind = PlaceKind.RESTAURANT,
            existing = listOf(existing)
        )

        assertEquals(existing, conflict?.place)
        assertEquals(PlaceNameConflictType.SIMILAR, conflict?.type)
    }

    @Test
    fun duplicateCheckDoesNotMergeDifferentBranches() {
        val existing = Place(id = 9, name = "老乡鸡万达店", kind = PlaceKind.RESTAURANT)

        assertNull(
            findPlaceNameConflict(
                name = "老乡鸡吾悦店",
                kind = PlaceKind.RESTAURANT,
                existing = listOf(existing)
            )
        )
    }
}
