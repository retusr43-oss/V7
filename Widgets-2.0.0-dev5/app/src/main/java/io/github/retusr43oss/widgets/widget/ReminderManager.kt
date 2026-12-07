package io.github.retusr43oss.widgets.widget

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.retusr43oss.widgets.MainActivity
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.data.LessonEntity
import io.github.retusr43oss.widgets.data.WidgetsDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ReminderManager {
    private const val CHANNEL = "schedule_reminders"
    private const val PREFS = "reminder_settings"
    private const val ACTION_REFRESH = "io.github.retusr43oss.widgets.REMINDER_REFRESH"

    fun enabled(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", false)
    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply()
        if (enabled) refresh(context) else cancel(context)
    }
    fun minutesBefore(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("minutes", 10)
    fun setMinutesBefore(context: Context, minutes: Int) {
        require(minutes in setOf(5, 10, 15, 30))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("minutes", minutes).apply()
        refresh(context)
    }

    fun refresh(context: Context) {
        if (!enabled(context)) return
        CoroutineScope(Dispatchers.IO).launch {
            val lessons = WidgetsDatabase.get(context).lessons().allOnce()
            schedule(context, lessons)
        }
    }

    fun schedule(context: Context, lessons: List<LessonEntity>) {
        if (!enabled(context)) return
        createChannel(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        clearScheduled(context, alarm)
        val now = LocalDateTime.now()
        val lead = minutesBefore(context).toLong()
        for (offset in 0..7) {
            val date = LocalDate.now().plusDays(offset.toLong())
            lessons.filter { it.dayOfWeek == date.dayOfWeek.value }.forEach { lesson ->
                val start = runCatching { LocalTime.parse(lesson.start) }.getOrNull() ?: return@forEach
                val trigger = date.atTime(start).minusMinutes(lead)
                if (!trigger.isAfter(now)) return@forEach
                val request = (date.toEpochDay() % 1_000_000L).toInt() * 101 + lesson.position
                val intent = Intent(context, LessonReminderReceiver::class.java).apply {
                    putExtra("title", lesson.title)
                    putExtra("room", lesson.room)
                    putExtra("start", lesson.start)
                    putExtra("date", date.toString())
                }
                val pending = PendingIntent.getBroadcast(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
            }
        }
        val refreshAt = LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(2)
        val refreshIntent = Intent(context, LessonReminderReceiver::class.java).setAction(ACTION_REFRESH)
        val refreshPending = PendingIntent.getBroadcast(context, 99123, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, refreshAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), refreshPending)
    }

    fun cancel(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply()
        clearScheduled(context, context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
    }

    private fun clearScheduled(context: Context, alarm: AlarmManager) {
        val refresh = PendingIntent.getBroadcast(context, 99123, Intent(context, LessonReminderReceiver::class.java).setAction(ACTION_REFRESH), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (refresh != null) { alarm.cancel(refresh); refresh.cancel() }
        for (offset in 0..7) {
            val date = LocalDate.now().plusDays(offset.toLong())
            for (position in 1..100) {
                val request = (date.toEpochDay() % 1_000_000L).toInt() * 101 + position
                val pending = PendingIntent.getBroadcast(context, request, Intent(context, LessonReminderReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                if (pending != null) { alarm.cancel(pending); pending.cancel() }
            }
        }
    }

    internal fun notify(context: Context, intent: Intent) {
        if (!enabled(context)) return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        createChannel(context)
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val title = intent.getStringExtra("title") ?: context.getString(R.string.reminder_default_title)
        val room = intent.getStringExtra("room").orEmpty()
        val start = intent.getStringExtra("start").orEmpty()
        val body = listOf(start, room).filter { it.isNotBlank() }.joinToString(" · ")
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body.ifBlank { context.getString(R.string.reminder_default_body) })
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify((title + start + intent.getStringExtra("date").orEmpty()).hashCode(), notification)
        refresh(context)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT)
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }
}

class LessonReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "io.github.retusr43oss.widgets.REMINDER_REFRESH") ReminderManager.refresh(context)
        else ReminderManager.notify(context, intent)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderManager.refresh(context)
            WidgetRefresh.refresh(context)
        }
    }
}
