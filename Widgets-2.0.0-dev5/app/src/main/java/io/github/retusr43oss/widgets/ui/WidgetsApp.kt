package io.github.retusr43oss.widgets.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.schedule.ScheduleViewModel
import io.github.retusr43oss.widgets.settings.AppLanguage
import io.github.retusr43oss.widgets.settings.SettingsState
import io.github.retusr43oss.widgets.settings.SettingsViewModel
import io.github.retusr43oss.widgets.ui.settings.SettingsScreen
import io.github.retusr43oss.widgets.ui.theme.WidgetsTheme
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun WidgetsApp(settingsViewModel: SettingsViewModel, scheduleViewModel: ScheduleViewModel) {
    val state by settingsViewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        SettingsState.Loading -> LoadingGate()
        is SettingsState.Ready -> {
            var language by remember { mutableStateOf(currentLanguage()) }
            var selectedTab by remember { mutableIntStateOf(0) }
            WidgetsTheme(current.settings) {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            val labels = listOf(stringResource(R.string.nav_home), stringResource(R.string.nav_schedule), stringResource(R.string.nav_widgets), stringResource(R.string.nav_settings))
                            val icons = listOf("⌂", "▦", "▣", "⚙")
                            labels.forEachIndexed { index, label ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = { Text(icons[index]) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        when (selectedTab) {
                            0 -> HomeScreen(scheduleViewModel)
                            1 -> ScheduleScreen(scheduleViewModel)
                            2 -> WidgetsCatalogScreen()
                            else -> SettingsScreen(
                                settings = current.settings,
                                language = language,
                                onThemeMode = settingsViewModel::setThemeMode,
                                onPalette = settingsViewModel::setPalette,
                                onLanguage = { language = it; applyLanguage(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(viewModel: ScheduleViewModel) {
    val lessons by viewModel.lessons.collectAsState()
    val profile by viewModel.profile.collectAsState()
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); now = LocalTime.now() } }
    val today = LocalDate.now().dayOfWeek.value
    val todayLessons = lessons.filter { it.dayOfWeek == today }.sortedBy { it.start }
    val next = todayLessons.firstOrNull { runCatching { LocalTime.parse(it.end).isAfter(now) }.getOrDefault(false) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Widgets", style = MaterialTheme.typography.headlineLarge); Text(profile?.let { "${stringResource(R.string.welcome)}, ${it.name}" } ?: stringResource(R.string.welcome), style = MaterialTheme.typography.titleLarge) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.next_class), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(next?.title ?: stringResource(R.string.no_more_today), style = MaterialTheme.typography.headlineSmall)
                    next?.let {
                        Text("${it.start}–${it.end} · ${it.room.ifBlank { stringResource(R.string.home_room_missing) }}")
                        val startsAt = LocalTime.parse(it.start)
                        val isOngoing = !now.isBefore(startsAt)
                        Text(if (isOngoing) stringResource(R.string.class_in_progress) else stringResource(R.string.class_starts_in, java.time.Duration.between(now, startsAt).toMinutes().coerceAtLeast(0)), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { Text(stringResource(R.string.today), style = MaterialTheme.typography.titleLarge) }
        if (todayLessons.isEmpty()) item { Text(stringResource(R.string.empty_today), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(todayLessons, key = { "home-${it.id}" }) { lesson ->
            Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) { Column(Modifier.weight(1f)) { Text(lesson.title, style = MaterialTheme.typography.titleMedium); Text("${lesson.start}–${lesson.end} · ${lesson.room}", style = MaterialTheme.typography.bodySmall) }; Text("${lesson.breakAfter} мин", color = MaterialTheme.colorScheme.primary) } }
        }
    }
}

@Composable
private fun WidgetsCatalogScreen() {
    val widgetTypes = listOf(
        stringResource(R.string.catalog_compact) to stringResource(R.string.catalog_compact_desc),
        stringResource(R.string.catalog_day) to stringResource(R.string.catalog_day_desc),
        stringResource(R.string.catalog_minimal) to stringResource(R.string.catalog_minimal_desc),
        stringResource(R.string.catalog_week) to stringResource(R.string.catalog_week_desc),
    )
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.nav_widgets), style = MaterialTheme.typography.headlineLarge); Text(stringResource(R.string.widget_add_instructions), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(widgetTypes) { (title, description) -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(description, style = MaterialTheme.typography.bodyMedium) } } }
    }
}

private fun currentLanguage(): AppLanguage = AppLanguage.fromTag(AppCompatDelegate.getApplicationLocales().toLanguageTags())

private fun applyLanguage(language: AppLanguage) {
    val locales = if (language == AppLanguage.SYSTEM) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(language.tag)
    AppCompatDelegate.setApplicationLocales(locales)
}
