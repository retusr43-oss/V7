package io.github.retusr43oss.widgets.settings

import io.github.retusr43oss.widgets.ui.theme.Palette
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsModelTest {

    @Test
    fun themeModeRoundTripsThroughItsKey() {
        for (mode in ThemeMode.entries) {
            assertEquals(mode, ThemeMode.fromKey(mode.key))
        }
    }

    @Test
    fun unknownThemeModeFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("purple"))
    }

    @Test
    fun paletteRoundTripsThroughItsKey() {
        for (palette in Palette.entries) {
            assertEquals(palette, Palette.fromKey(palette.key))
        }
    }

    @Test
    fun unknownPaletteFallsBackToDefault() {
        assertEquals(Palette.default, Palette.fromKey(null))
        assertEquals(Palette.default, Palette.fromKey("neon"))
    }

    @Test
    fun languageTagsAreMatchedByPrimaryLanguage() {
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromTag("ru"))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromTag("ru-RU"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en_US"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(" EN-gb "))
    }

    @Test
    fun otherOrEmptyLanguageMeansSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("de"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("kk-KZ"))
    }

    @Test
    fun defaultSettingsUseSystemThemeAndDefaultPalette() {
        val settings = AppSettings()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(Palette.GRAPHITE_GOLD, settings.palette)
    }
}
