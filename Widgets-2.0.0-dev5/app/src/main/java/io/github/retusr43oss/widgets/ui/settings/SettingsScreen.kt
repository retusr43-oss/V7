package io.github.retusr43oss.widgets.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.retusr43oss.widgets.BuildConfig
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.settings.AppLanguage
import io.github.retusr43oss.widgets.settings.AppSettings
import io.github.retusr43oss.widgets.settings.ThemeMode
import io.github.retusr43oss.widgets.ui.theme.LocalDarkTheme
import io.github.retusr43oss.widgets.ui.theme.Palette

@Composable
fun SettingsScreen(
    settings: AppSettings,
    language: AppLanguage,
    onThemeMode: (ThemeMode) -> Unit,
    onPalette: (Palette) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = inner.calculateTopPadding() + 24.dp,
                bottom = inner.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            item {
                Section(R.string.theme_title) {
                    ThemeModeSelector(selected = settings.themeMode, onSelect = onThemeMode)
                }
            }
            item {
                Section(R.string.palette_title) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Palette.entries.forEach { palette ->
                            PaletteRow(
                                palette = palette,
                                selected = palette == settings.palette,
                                onSelect = { onPalette(palette) },
                            )
                        }
                    }
                }
            }
            item {
                Section(R.string.language_title) {
                    Column {
                        AppLanguage.entries.forEach { option ->
                            LanguageRow(
                                label = stringResource(option.labelRes()),
                                selected = option == language,
                                onSelect = { onLanguage(option) },
                            )
                        }
                    }
                }
            }
            item {
                Section(R.string.about_title) {
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.about_local_data),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable () -> Unit) {
    Column {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ThemeModeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val modes = ThemeMode.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                label = {
                    Text(
                        text = stringResource(mode.labelRes()),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun PaletteRow(palette: Palette, selected: Boolean, onSelect: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tokens = palette.colors(LocalDarkTheme.current)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) scheme.primary else scheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PaletteSwatch(
                background = Color(tokens.background),
                card = Color(tokens.card),
                accent = Color(tokens.accent),
                outline = Color(tokens.outline),
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(palette.labelRes()),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
private fun PaletteSwatch(background: Color, card: Color, accent: Color, outline: Color) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .border(1.dp, outline, RoundedCornerShape(12.dp)),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(card),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@StringRes
private fun Palette.labelRes(): Int = when (this) {
    Palette.GRAPHITE_GOLD -> R.string.palette_graphite_gold
    Palette.MONO -> R.string.palette_mono
    Palette.RED_BLACK -> R.string.palette_red_black
    Palette.RED_WHITE -> R.string.palette_red_white
    Palette.MOSS -> R.string.palette_moss
}

@StringRes
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.RUSSIAN -> R.string.language_ru
    AppLanguage.ENGLISH -> R.string.language_en
}
