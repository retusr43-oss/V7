package io.github.retusr43oss.widgets.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.AdapterView
import android.graphics.Color
import io.github.retusr43oss.widgets.R

/** Configuration is stored by appWidgetId, so each home-screen instance is independent. */
class WidgetConfigActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { setResult(RESULT_CANCELED); finish(); return }
        val prefs = getSharedPreferences("widget_instances", MODE_PRIVATE)
        val providerClass = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider?.className.orEmpty()
        val isWeekly = providerClass.endsWith("WeekWidgetProvider")
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val density = resources.displayMetrics.density
            setPadding((24 * density).toInt(), (20 * density).toInt(), (24 * density).toInt(), (16 * density).toInt())
        }
        root.addView(TextView(this).apply { text = getString(R.string.widget_config_title); textSize = 22f })
        if (!isWeekly) root.addView(TextView(this).apply { text = getString(R.string.widget_config_day); textSize = 15f; setPadding(0, 28, 0, 8) })
        val days = listOf(getString(R.string.widget_config_today)) + resources.getStringArray(R.array.week_days)
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@WidgetConfigActivity, android.R.layout.simple_spinner_dropdown_item, days)
            setSelection(prefs.getInt("day_$widgetId", 0).coerceIn(0, 7))
        }
        if (!isWeekly) root.addView(spinner, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val room = CheckBox(this).apply {
            text = getString(R.string.widget_config_room)
            isChecked = prefs.getBoolean("room_$widgetId", true)
            setPadding(0, 18, 0, 18)
        }
        if (!isWeekly) root.addView(room)
        root.addView(TextView(this).apply { text = getString(R.string.widget_config_palette); textSize = 15f; setPadding(0, 18, 0, 8) })
        val palettes = Spinner(this).apply {
            adapter = ArrayAdapter(this@WidgetConfigActivity, android.R.layout.simple_spinner_dropdown_item, resources.getStringArray(R.array.widget_palettes).toList())
            setSelection(prefs.getInt("palette_$widgetId", 0).coerceIn(0, 4))
        }
        root.addView(palettes, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(TextView(this).apply { text = getString(R.string.widget_preview); textSize = 15f; setPadding(0, 22, 0, 8) })
        val preview = TextView(this).apply { text = getString(R.string.widget_preview_sample); setTextColor(Color.WHITE); textSize = 14f }
        root.addView(preview, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        var updatePreview: () -> Unit = {}
        fun addSetting(label: String, key: String, min: Int, max: Int, default: Int): SeekBar {
            val valueLabel = TextView(this).apply { textSize = 14f; setPadding(0, 18, 0, 4) }
            root.addView(valueLabel)
            return SeekBar(this).apply {
                this.max = max - min
                progress = (prefs.getInt("${key}_$widgetId", default) - min).coerceIn(0, max - min)
                contentDescription = label
                valueLabel.text = "$label: ${min + progress}"
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) { valueLabel.text = "$label: ${min + value}"; updatePreview() }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                    override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
                })
                root.addView(this, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
        }
        val opacity = addSetting(getString(R.string.widget_config_opacity), "opacity", 128, 255, 230)
        val fontSize = addSetting(getString(R.string.widget_config_font), "font", 12, 20, 14)
        val padding = addSetting(getString(R.string.widget_config_spacing), "spacing", 8, 24, 12)
        val backgroundColors = intArrayOf(Color.rgb(32, 36, 45), Color.rgb(24, 43, 67), Color.rgb(27, 55, 45), Color.rgb(55, 38, 65), Color.rgb(12, 12, 14))
        updatePreview = {
            val base = backgroundColors[palettes.selectedItemPosition.coerceIn(0, 4)]
            preview.setBackgroundColor(Color.argb(128 + opacity.progress, Color.red(base), Color.green(base), Color.blue(base)))
            preview.textSize = (12 + fontSize.progress).toFloat()
            val pad = ((8 + padding.progress) * resources.displayMetrics.density).toInt()
            preview.setPadding(pad, pad, pad, pad)
        }
        updatePreview()
        palettes.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) { updatePreview() }
        }
        root.addView(Button(this).apply {
            text = getString(R.string.widget_config_save)
            setOnClickListener {
                prefs.edit()
                    .putInt("day_$widgetId", if (isWeekly) 0 else spinner.selectedItemPosition)
                    .putBoolean("room_$widgetId", if (isWeekly) false else room.isChecked)
                    .putInt("palette_$widgetId", palettes.selectedItemPosition)
                    .putInt("opacity_$widgetId", 128 + opacity.progress)
                    .putInt("font_$widgetId", 12 + fontSize.progress)
                    .putInt("spacing_$widgetId", 8 + padding.progress)
                    .commit()
                WidgetRefresh.refresh(this@WidgetConfigActivity)
                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                setResult(RESULT_OK, result)
                finish()
            }
        })
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }
}
