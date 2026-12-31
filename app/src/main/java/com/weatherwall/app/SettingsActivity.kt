package com.weatherwall.app

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = Prefs.get(this)
        val pad = (16 * resources.displayMetrics.density).toInt()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        val title = TextView(this).apply {
            text = "WeatherWall URLs (one per line)"
            textSize = 18f
        }

        val urlInput = EditText(this).apply {
            setText(Prefs.getUrls(this@SettingsActivity).joinToString("\n"))
            minLines = 6
            gravity = Gravity.TOP or Gravity.START
            hint = "https://earth.nullschool.net/#current/..."
        }

        val switchUnlock = Switch(this).apply {
            text = "Switch to next URL on every phone unlock"
            isChecked = prefs.getBoolean(Prefs.KEY_SWITCH_ON_UNLOCK, true)
            setPadding(0, pad, 0, pad / 2)
        }

        val switchInteractive = Switch(this).apply {
            text = "Interactive touch (spin globe / pan map)"
            isChecked = prefs.getBoolean(Prefs.KEY_INTERACTIVE, true)
            setPadding(0, pad / 2, 0, pad)
        }

        val saveBtn = Button(this).apply {
            text = "Save Settings"
            setOnClickListener {
                prefs.edit()
                    .putString(Prefs.KEY_URLS, urlInput.text.toString())
                    .putBoolean(Prefs.KEY_SWITCH_ON_UNLOCK, switchUnlock.isChecked)
                    .putBoolean(Prefs.KEY_INTERACTIVE, switchInteractive.isChecked)
                    .putInt(Prefs.KEY_INDEX, 0)
                    .apply()
                Toast.makeText(this@SettingsActivity, "Settings saved!", Toast.LENGTH_SHORT).show()
            }
        }

        val applyBtn = Button(this).apply {
            text = "Set as Live Wallpaper"
            setOnClickListener {
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(this@SettingsActivity, WeatherWallpaperService::class.java)
                    )
                }
                try {
                    startActivity(intent)
                } catch (_: Exception) {
                    startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                }
            }
        }

        layout.addView(title)
        layout.addView(urlInput)
        layout.addView(switchUnlock)
        layout.addView(switchInteractive)
        layout.addView(saveBtn)
        layout.addView(applyBtn)

        setContentView(ScrollView(this).apply { addView(layout) })
    }
}
