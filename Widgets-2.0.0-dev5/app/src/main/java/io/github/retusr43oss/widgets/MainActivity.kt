package io.github.retusr43oss.widgets

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.retusr43oss.widgets.schedule.ScheduleViewModel
import io.github.retusr43oss.widgets.settings.SettingsViewModel
import io.github.retusr43oss.widgets.ui.WidgetsApp
import io.github.retusr43oss.widgets.widget.ReminderManager

class MainActivity : AppCompatActivity() {
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val scheduleViewModel: ScheduleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderManager.refresh(this)
        setContent { WidgetsApp(settingsViewModel, scheduleViewModel) }
    }
}
