package io.github.retusr43oss.widgets.settings

import io.github.retusr43oss.widgets.ui.theme.Palette

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        val default = SYSTEM

        /** Unknown or missing values fall back to the default instead of failing. */
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: default
    }
}

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    RUSSIAN("ru"),
    ENGLISH("en");

    companion object {
        /** Accepts tags such as "ru", "ru-RU", "en_US". Anything else means "same as system". */
        fun fromTag(tag: String?): AppLanguage {
            val primary = tag
                ?.trim()
                ?.lowercase()
                ?.substringBefore('-')
                ?.substringBefore('_')
                .orEmpty()
            return entries.firstOrNull { it.tag.isNotEmpty() && it.tag == primary } ?: SYSTEM
        }
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.default,
    val palette: Palette = Palette.default,
)

sealed interface SettingsState {
    data object Loading : SettingsState
    data class Ready(val settings: AppSettings) : SettingsState
}
