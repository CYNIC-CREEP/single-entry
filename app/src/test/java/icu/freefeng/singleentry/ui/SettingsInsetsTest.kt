package icu.freefeng.singleentry.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsInsetsTest {
    @Test fun measuredToolbarSpaceIsAddedToScrollContentWithoutLosingExistingSpacing() {
        val padding = PaddingValues(start = 18.dp, top = 8.dp, end = 26.dp, bottom = 120.dp) + PaddingValues(top = 64.dp)
        assertEquals(72.dp, padding.calculateTopPadding())
        assertEquals(120.dp, padding.calculateBottomPadding())
        assertEquals(18.dp, padding.calculateLeftPadding(LayoutDirection.Ltr))
        assertEquals(26.dp, padding.calculateRightPadding(LayoutDirection.Ltr))
        assertEquals(26.dp, padding.calculateLeftPadding(LayoutDirection.Rtl))
        assertEquals(18.dp, padding.calculateRightPadding(LayoutDirection.Rtl))
    }

    @Test fun insetCompositionHandlesAdditionalSafeAreaAndLargeMeasuredHeaders() {
        val padding = PaddingValues(top = 12.dp, bottom = 80.dp) + PaddingValues(top = 112.dp, bottom = 24.dp)
        assertEquals(124.dp, padding.calculateTopPadding())
        assertEquals(104.dp, padding.calculateBottomPadding())
    }
}
