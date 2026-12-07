package io.github.retusr43oss.widgets.ui

import io.github.retusr43oss.widgets.ui.theme.Palette
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PaletteContrastTest {

    private fun channel(value: Int): Double {
        val s = value / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Int): Double =
        0.2126 * channel((argb shr 16) and 0xFF) +
            0.7152 * channel((argb shr 8) and 0xFF) +
            0.0722 * channel(argb and 0xFF)

    private fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun check(name: String, foreground: Int, background: Int, minimum: Double) {
        val ratio = contrast(foreground, background)
        assertTrue("$name: contrast $ratio is below $minimum", ratio >= minimum)
    }

    @Test
    fun everyPaletteIsReadableInBothModes() {
        for (palette in Palette.entries) {
            for (dark in listOf(false, true)) {
                val c = palette.colors(dark)
                val id = "${palette.key}/${if (dark) "dark" else "light"}"
                check("$id text on background", c.text, c.background, 7.0)
                check("$id text on surface", c.text, c.surface, 7.0)
                check("$id text on card", c.text, c.card, 7.0)
                check("$id secondary on background", c.textSecondary, c.background, 4.5)
                check("$id secondary on surface", c.textSecondary, c.surface, 4.5)
                check("$id secondary on card", c.textSecondary, c.card, 4.5)
                check("$id label on accent", c.onAccent, c.accent, 4.5)
                check("$id accent on background", c.accent, c.background, 3.0)
                check("$id accent on card", c.accent, c.card, 3.0)
                check("$id text on accent container", c.onAccentContainer, c.accentContainer, 7.0)
            }
        }
    }

    @Test
    fun paletteKeysAreUnique() {
        val keys = Palette.entries.map { it.key }
        assertTrue(keys.size == keys.toSet().size)
    }

    @Test
    fun allColorsAreOpaque() {
        for (palette in Palette.entries) {
            for (dark in listOf(false, true)) {
                val c = palette.colors(dark)
                val all = listOf(
                    c.background, c.surface, c.card, c.text, c.textSecondary,
                    c.accent, c.onAccent, c.accentContainer, c.onAccentContainer, c.outline,
                )
                assertTrue("${palette.key} has a transparent colour", all.all { (it ushr 24) == 0xFF })
            }
        }
    }
}
