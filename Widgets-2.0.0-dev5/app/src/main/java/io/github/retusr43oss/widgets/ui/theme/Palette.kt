package io.github.retusr43oss.widgets.ui.theme

/**
 * Colour tokens of one palette in one mode, as ARGB ints so they can be checked
 * in plain JVM tests. Contrast of every pair that is drawn together is covered by PaletteContrastTest.
 */
data class PaletteColors(
    val background: Int,
    val surface: Int,
    val card: Int,
    val text: Int,
    val textSecondary: Int,
    val accent: Int,
    val onAccent: Int,
    val accentContainer: Int,
    val onAccentContainer: Int,
    val outline: Int,
)

private fun tokens(
    background: Int,
    surface: Int,
    card: Int,
    text: Int,
    textSecondary: Int,
    accent: Int,
    onAccent: Int,
    accentContainer: Int,
    onAccentContainer: Int,
    outline: Int,
) = PaletteColors(
    background = background or OPAQUE,
    surface = surface or OPAQUE,
    card = card or OPAQUE,
    text = text or OPAQUE,
    textSecondary = textSecondary or OPAQUE,
    accent = accent or OPAQUE,
    onAccent = onAccent or OPAQUE,
    accentContainer = accentContainer or OPAQUE,
    onAccentContainer = onAccentContainer or OPAQUE,
    outline = outline or OPAQUE,
)

private const val OPAQUE = 0xFF shl 24

enum class Palette(val key: String, val light: PaletteColors, val dark: PaletteColors) {
    GRAPHITE_GOLD(
        key = "graphite_gold",
        light = tokens(0xFAF8F3, 0xFFFFFF, 0xF0ECE2, 0x1D1B17, 0x5E574A, 0x8A6410, 0xFFFFFF, 0xF3E3B5, 0x3B2C05, 0xD8D2C4),
        dark = tokens(0x131211, 0x1B1A18, 0x24221F, 0xF2EEE6, 0xB3AB9C, 0xD4A94C, 0x1A1406, 0x3A2F14, 0xF1D993, 0x3A3732),
    ),
    MONO(
        key = "mono",
        light = tokens(0xFFFFFF, 0xFFFFFF, 0xF1F1F1, 0x111111, 0x575757, 0x111111, 0xFFFFFF, 0xE4E4E4, 0x111111, 0xD4D4D4),
        dark = tokens(0x0B0B0B, 0x141414, 0x1E1E1E, 0xF5F5F5, 0xAAAAAA, 0xF5F5F5, 0x111111, 0x333333, 0xF5F5F5, 0x3A3A3A),
    ),
    RED_BLACK(
        key = "red_black",
        light = tokens(0xFAF7F7, 0xFFFFFF, 0xF0E9E9, 0x1A1616, 0x5F5454, 0xB71C22, 0xFFFFFF, 0xF7D3D4, 0x450A0D, 0xDCD1D1),
        dark = tokens(0x0A0A0A, 0x141212, 0x1F1B1B, 0xF4F0F0, 0xB5A9A9, 0xE5484D, 0x170305, 0x4A1417, 0xFFC9CB, 0x3A3333),
    ),
    RED_WHITE(
        key = "red_white",
        light = tokens(0xFFFFFF, 0xFFFFFF, 0xF6F0F0, 0x1C1717, 0x635858, 0xC8202A, 0xFFFFFF, 0xFFDADB, 0x4D0B0F, 0xE2D8D8),
        dark = tokens(0x171517, 0x1F1C1F, 0x2A262A, 0xF6F2F3, 0xB9AFB2, 0xFF6B72, 0x260508, 0x5A1D22, 0xFFD6D8, 0x41393D),
    ),
    MOSS(
        key = "moss",
        light = tokens(0xF6F5EF, 0xFFFFFF, 0xEAE9DE, 0x1B1F1B, 0x566055, 0x2F6B45, 0xFFFFFF, 0xCFE6D3, 0x0F2B18, 0xD2D4C6),
        dark = tokens(0x0F1411, 0x161C18, 0x1F2721, 0xECEFE8, 0xA7B2A6, 0x7FB88F, 0x0A1A10, 0x1F3B28, 0xC6EBD0, 0x334036),
    );

    fun colors(dark: Boolean): PaletteColors = if (dark) this.dark else this.light

    companion object {
        val default = GRAPHITE_GOLD

        fun fromKey(key: String?): Palette = entries.firstOrNull { it.key == key } ?: default
    }
}
