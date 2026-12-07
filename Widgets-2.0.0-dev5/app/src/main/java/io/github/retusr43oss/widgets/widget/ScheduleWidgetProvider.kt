package io.github.retusr43oss.widgets.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.graphics.Color
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import io.github.retusr43oss.widgets.MainActivity
import android.widget.RemoteViews
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.data.LessonEntity
import io.github.retusr43oss.widgets.data.WidgetsDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.LocalTime

enum class WidgetStyle(val layout: Int) {
    COMPACT(R.layout.widget_compact), DAY(R.layout.widget_day), MINIMAL(R.layout.widget_minimal), WEEK(R.layout.widget_week)
}

internal object ScheduleWidgetRenderer {
    fun update(context: Context, manager: AppWidgetManager, ids: IntArray, style: WidgetStyle) {
        ids.forEach { id -> CoroutineScope(Dispatchers.IO).launch {
            val prefs = context.getSharedPreferences("widget_instances", Context.MODE_PRIVATE)
            val selectedDay = prefs.getInt("day_$id", 0).takeIf { it in 1..7 } ?: LocalDate.now().dayOfWeek.value
            val showRoom = prefs.getBoolean("room_$id", true)
            val palette = prefs.getInt("palette_$id", 0).coerceIn(0, 4)
            val opacity = prefs.getInt("opacity_$id", 230).coerceIn(128, 255)
            val fontSize = prefs.getInt("font_$id", 14).coerceIn(12, 20)
            val spacingDp = prefs.getInt("spacing_$id", 12).coerceIn(8, 24)
            val backgrounds = intArrayOf(Color.rgb(32, 36, 45), Color.rgb(24, 43, 67), Color.rgb(27, 55, 45), Color.rgb(55, 38, 65), Color.rgb(12, 12, 14))
            val primaryTexts = intArrayOf(Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE)
            val secondaryTexts = intArrayOf(Color.rgb(184, 196, 217), Color.rgb(184, 211, 242), Color.rgb(185, 218, 198), Color.rgb(216, 195, 230), Color.rgb(190, 190, 190))
            val accents = intArrayOf(Color.rgb(214, 181, 109), Color.rgb(135, 190, 255), Color.rgb(130, 215, 165), Color.rgb(202, 160, 240), Color.rgb(240, 240, 240))
            val dao = WidgetsDatabase.get(context).lessons()
            val today = LocalDate.now().dayOfWeek.value
            val day = if (prefs.getInt("day_$id", 0) == 0) today else selectedDay
            val rows = dao.byDay(day).sortedBy { runCatching { LocalTime.parse(it.start) }.getOrDefault(LocalTime.MAX) }
            val now = LocalTime.now()
            val next = if (prefs.getInt("day_$id", 0) == 0) {
                rows.firstOrNull { runCatching { LocalTime.parse(it.end).isAfter(now) }.getOrDefault(false) }
            } else rows.firstOrNull()
            val views = RemoteViews(context.packageName, style.layout)
            val openApp = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            val base = backgrounds[palette]
            views.setInt(R.id.widget_root, "setBackgroundColor", Color.argb(opacity, Color.red(base), Color.green(base), Color.blue(base)))
            val spacingPx = (spacingDp * context.resources.displayMetrics.density).toInt()
            views.setViewPadding(R.id.widget_root, spacingPx, spacingPx, spacingPx, spacingPx)
            when (style) {
                WidgetStyle.COMPACT -> {
                    views.setTextColor(R.id.widget_title, primaryTexts[palette])
                    views.setTextColor(R.id.widget_detail, secondaryTexts[palette])
                    views.setTextColor(R.id.widget_day, accents[palette])
                    views.setTextViewTextSize(R.id.widget_title, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize + 2f)
                    views.setTextViewTextSize(R.id.widget_detail, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize.toFloat())
                    views.setTextViewTextSize(R.id.widget_day, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize - 1f)
                    views.setTextViewText(R.id.widget_title, next?.title ?: context.getString(R.string.widget_empty))
                    val timeAndRoom = next?.let { "${it.start}–${it.end}" + if (showRoom && it.room.isNotBlank()) " · ${it.room}" else "" } ?: context.getString(R.string.widget_day_ended)
                    val breakLine = if (prefs.getInt("day_$id", 0) == 0 && next != null) {
                        val index = rows.indexOf(next)
                        val nowMinute = now.hour * 60 + now.minute
                        val breakIndex = if (nowMinute < LocalTime.parse(next.start).toSecondOfDay() / 60) index - 1 else index
                        if (breakIndex in 0 until rows.lastIndex) "\n${context.getString(R.string.widget_break)} ${rows[breakIndex].breakAfter} ${context.getString(R.string.widget_minutes)}" else ""
                    } else ""
                    views.setTextViewText(R.id.widget_detail, timeAndRoom + breakLine)
                    views.setTextViewText(R.id.widget_day, dayLabel(context, day))
                }
                WidgetStyle.MINIMAL -> {
                    views.setTextColor(R.id.widget_title, primaryTexts[palette])
                    views.setTextViewTextSize(R.id.widget_title, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize.toFloat())
                    views.setTextViewText(R.id.widget_title, next?.let { "${it.start}  ${it.title}" } ?: context.getString(R.string.widget_empty))
                }
                WidgetStyle.DAY -> {
                    views.setTextColor(R.id.widget_day, accents[palette])
                    views.setTextColor(R.id.widget_content, primaryTexts[palette])
                    views.setTextViewTextSize(R.id.widget_day, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize + 1f)
                    views.setTextViewTextSize(R.id.widget_content, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize.toFloat())
                    views.setTextViewText(R.id.widget_day, dayLabel(context, day))
                    val content = rows.mapIndexed { index, item ->
                        val room = if (showRoom && item.room.isNotBlank()) " · ${item.room}" else ""
                        val status = if (day == today) {
                            val startMinute = LocalTime.parse(item.start).toSecondOfDay() / 60
                            val endMinute = LocalTime.parse(item.end).toSecondOfDay() / 60
                            when { now.hour * 60 + now.minute in startMinute until endMinute -> "▶ "; now.hour * 60 + now.minute < startMinute -> "○ "; else -> "✓ " }
                        } else ""
                        val breakText = if (index < rows.lastIndex) "\n   ☕ ${context.getString(R.string.widget_break)} ${item.breakAfter} ${context.getString(R.string.minutes_short)}" else ""
                        "$status${item.start}–${item.end}  ${item.title}$room$breakText"
                    }.ifEmpty { listOf(context.getString(R.string.widget_empty)) }.joinToString("\n")
                    views.setTextViewText(R.id.widget_content, content)
                }
                WidgetStyle.WEEK -> {
                    views.setTextColor(R.id.widget_day, accents[palette])
                    views.setTextColor(R.id.widget_content, primaryTexts[palette])
                    views.setTextViewTextSize(R.id.widget_day, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize + 1f)
                    views.setTextViewTextSize(R.id.widget_content, android.util.TypedValue.COMPLEX_UNIT_SP, fontSize.toFloat())
                    views.setTextViewText(R.id.widget_day, context.getString(R.string.widget_week_title))
                    val days = context.resources.getStringArray(R.array.week_days)
                    val text = (1..7).joinToString("\n") { d ->
                        val list = dao.byDay(d)
                        val summary = list.joinToString(", ") { "${it.start} ${it.title}" }.ifBlank { "—" }
                        "${days[d - 1]}  $summary"
                    }
                    views.setTextViewText(R.id.widget_content, text)
                }
            }
            manager.updateAppWidget(id, views)
        } }
    }
    private fun dayLabel(context: Context, day: Int): String = context.resources.getStringArray(R.array.week_days)[day - 1]
}

open class ConfiguredScheduleWidget(private val style: WidgetStyle) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ScheduleWidgetRenderer.update(context, manager, ids, style)
        WidgetRefresh.scheduleNextTick(context)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val editor = context.getSharedPreferences("widget_instances", Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { id -> editor.remove("day_$id").remove("room_$id").remove("palette_$id").remove("opacity_$id").remove("font_$id").remove("spacing_$id") }
        editor.apply()
        WidgetRefresh.scheduleNextTick(context)
    }
}
class ScheduleWidgetProvider : ConfiguredScheduleWidget(WidgetStyle.COMPACT)
class DayWidgetProvider : ConfiguredScheduleWidget(WidgetStyle.DAY)
class MinimalWidgetProvider : ConfiguredScheduleWidget(WidgetStyle.MINIMAL)
class WeekWidgetProvider : ConfiguredScheduleWidget(WidgetStyle.WEEK)

object WidgetRefresh {
    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        listOf(
            ScheduleWidgetProvider::class.java,
            DayWidgetProvider::class.java,
            MinimalWidgetProvider::class.java,
            WeekWidgetProvider::class.java,
        ).forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            if (ids.isNotEmpty()) context.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(ComponentName(context, provider)).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
        }
        scheduleNextTick(context)
    }

    fun scheduleNextTick(context: Context) {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val manager = AppWidgetManager.getInstance(context)
            val providers = listOf(ScheduleWidgetProvider::class.java, DayWidgetProvider::class.java, MinimalWidgetProvider::class.java, WeekWidgetProvider::class.java)
            val hasWidgets = providers.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = PendingIntent.getBroadcast(context, 7123, Intent(context, WidgetTickReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarm.cancel(pending)
            if (!hasWidgets) return@launch
            val rows = WidgetsDatabase.get(context).lessons().allOnce()
            val now = LocalDateTime.now()
            val candidates = (0..7).flatMap { offset ->
                val date = LocalDate.now().plusDays(offset.toLong())
                rows.filter { it.dayOfWeek == date.dayOfWeek.value }.flatMap { item ->
                    listOfNotNull(
                        runCatching { date.atTime(LocalTime.parse(item.start)) }.getOrNull(),
                        runCatching { date.atTime(LocalTime.parse(item.end)) }.getOrNull(),
                    )
                }
            }
            val next = candidates.filter { it.isAfter(now) }.minOrNull() ?: return@launch
            alarm.setAndAllowWhileIdle(AlarmManager.RTC, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
        }
    }
}

class WidgetTickReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { WidgetRefresh.refresh(context) }
}
