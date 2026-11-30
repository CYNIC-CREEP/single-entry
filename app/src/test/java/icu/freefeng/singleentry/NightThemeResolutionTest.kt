package icu.freefeng.singleentry

import icu.freefeng.singleentry.data.AppPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightThemeResolutionTest {
    @Test
    fun followsDarkSystemOnlyWhenFollowingIsEnabled() {
        assertTrue(resolveDarkTheme(followSystemNightMode = true, systemDarkMode = true, manualNightMode = false))
        assertFalse(resolveDarkTheme(followSystemNightMode = true, systemDarkMode = false, manualNightMode = true))
    }

    @Test
    fun manualThemeOverridesThePhoneAppearanceInEitherDirection() {
        assertFalse(resolveDarkTheme(followSystemNightMode = false, systemDarkMode = true, manualNightMode = false))
        assertTrue(resolveDarkTheme(followSystemNightMode = false, systemDarkMode = false, manualNightMode = true))
    }

    @Test
    fun initialPreferencesStartOnTheDayPaletteEvenOnADarkPhone() {
        val defaults = AppPreferences()
        assertFalse(resolveDarkTheme(defaults.followSystemNightMode, systemDarkMode = true, manualNightMode = defaults.nightMode))
    }
}
