package icu.freefeng.singleentry

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightThemeResolutionTest {
    @Test
    fun followsDarkSystemOnlyWhenFollowingIsEnabled() {
        assertTrue(resolveDarkTheme(followSystemNightMode = true, systemDarkMode = true))
        assertFalse(resolveDarkTheme(followSystemNightMode = true, systemDarkMode = false))
    }

    @Test
    fun disabledFollowingAlwaysKeepsTheDayPalette() {
        assertFalse(resolveDarkTheme(followSystemNightMode = false, systemDarkMode = true))
        assertFalse(resolveDarkTheme(followSystemNightMode = false, systemDarkMode = false))
    }
}
