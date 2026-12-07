package io.github.retusr43oss.widgets.ui.theme

import android.graphics.drawable.ColorDrawable
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.retusr43oss.widgets.settings.AppSettings
import io.github.retusr43oss.widgets.settings.ThemeMode

/** True when the dark variant of the palette is currently drawn. */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun WidgetsTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val tokens = settings.palette.colors(darkTheme)
    val scheme = tokens.toColorScheme(darkTheme)

    val activity = LocalActivity.current
    val view = LocalView.current
    SideEffect {
        // The theme can differ from the system theme, so bars and window background follow it.
        activity?.window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(tokens.background))
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = scheme,
            typography = WidgetsTypography,
            shapes = WidgetsShapes,
            content = content,
        )
    }
}

private fun PaletteColors.toColorScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = Color(accent),
        onPrimary = Color(onAccent),
        primaryContainer = Color(accentContainer),
        onPrimaryContainer = Color(onAccentContainer),
        secondary = Color(accent),
        onSecondary = Color(onAccent),
        secondaryContainer = Color(accentContainer),
        onSecondaryContainer = Color(onAccentContainer),
        background = Color(background),
        onBackground = Color(text),
        surface = Color(surface),
        onSurface = Color(text),
        surfaceVariant = Color(card),
        onSurfaceVariant = Color(textSecondary),
        outline = Color(outline),
        outlineVariant = Color(outline),
        surfaceContainerLowest = Color(background),
        surfaceContainerLow = Color(surface),
        surfaceContainer = Color(card),
        surfaceContainerHigh = Color(card),
        surfaceContainerHighest = Color(card),
    )
} else {
    lightColorScheme(
        primary = Color(accent),
        onPrimary = Color(onAccent),
        primaryContainer = Color(accentContainer),
        onPrimaryContainer = Color(onAccentContainer),
        secondary = Color(accent),
        onSecondary = Color(onAccent),
        secondaryContainer = Color(accentContainer),
        onSecondaryContainer = Color(onAccentContainer),
        background = Color(background),
        onBackground = Color(text),
        surface = Color(surface),
        onSurface = Color(text),
        surfaceVariant = Color(card),
        onSurfaceVariant = Color(textSecondary),
        outline = Color(outline),
        outlineVariant = Color(outline),
        surfaceContainerLowest = Color(background),
        surfaceContainerLow = Color(surface),
        surfaceContainer = Color(card),
        surfaceContainerHigh = Color(card),
        surfaceContainerHighest = Color(card),
    )
}
