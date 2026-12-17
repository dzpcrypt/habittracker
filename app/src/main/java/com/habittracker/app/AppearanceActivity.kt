package com.habittracker.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AppearanceActivity : AppCompatActivity() {

    private data class ThemeOption(
        val key: String,
        val accentHex: String,
        val softBgHex: String
    )

    private val themes = mapOf(
        "default" to ThemeOption("default", "#15803D", "#E6F4EA"),
        "mono" to ThemeOption("mono", "#1E2923", "#E5E7EB"),
        "matcha" to ThemeOption("matcha", "#4D7C0F", "#ECFCCB"),
        "sunset" to ThemeOption("sunset", "#C2410C", "#FFEDD5"),
        "sweet" to ThemeOption("sweet", "#BE185D", "#FCE7F3"),
        "night_blue" to ThemeOption("night_blue", "#0F172A", "#E2E8F0")
    )

    private lateinit var tvPreviewHabitTitle: TextView
    private lateinit var tvPreviewStreak: TextView
    private lateinit var ivPreviewIcon: ImageView
    private lateinit var ivPreviewCheck: ImageView
    private lateinit var boxPreviewIcon: View

    private lateinit var themeViews: Map<String, LinearLayout>
    private lateinit var sizeViews: Map<String, TextView>

    private var selectedThemeKey = "default"
    private var selectedTextSizeKey = "large"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appearance)

        val prefs = getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
        selectedThemeKey = prefs.getString("theme_key", "default") ?: "default"
        selectedTextSizeKey = prefs.getString("text_size_key", "large") ?: "large"

        findViewById<ImageButton>(R.id.btnBackAppearance).setOnClickListener {
            finish()
        }

        boxPreviewIcon = findViewById(R.id.boxPreviewIcon)
        ivPreviewIcon = findViewById(R.id.ivPreviewIcon)
        tvPreviewHabitTitle = findViewById(R.id.tvPreviewHabitTitle)
        tvPreviewStreak = findViewById(R.id.tvPreviewStreak)
        ivPreviewCheck = findViewById(R.id.ivPreviewCheck)

        themeViews = mapOf(
            "default" to findViewById(R.id.itemThemeDefault),
            "mono" to findViewById(R.id.itemThemeMono),
            "matcha" to findViewById(R.id.itemThemeMatcha),
            "sunset" to findViewById(R.id.itemThemeSunset),
            "sweet" to findViewById(R.id.itemThemeSweet),
            "night_blue" to findViewById(R.id.itemThemeNightBlue)
        )

        sizeViews = mapOf(
            "medium" to findViewById(R.id.btnSizeMedium),
            "large" to findViewById(R.id.btnSizeLarge),
            "xlarge" to findViewById(R.id.btnSizeXLarge)
        )

        themeViews.forEach { (key, view) ->
            view.setOnClickListener {
                selectedThemeKey = key
                prefs.edit().putString("theme_key", key).apply()
                renderThemeAndSize()
            }
        }

        sizeViews.forEach { (key, view) ->
            view.setOnClickListener {
                selectedTextSizeKey = key
                prefs.edit().putString("text_size_key", key).apply()
                renderThemeAndSize()
            }
        }

        renderThemeAndSize()
    }

    private fun renderThemeAndSize() {
        val theme = themes[selectedThemeKey] ?: themes.getValue("default")
        val accentColor = Color.parseColor(theme.accentHex)
        val softBgColor = Color.parseColor(theme.softBgHex)

        boxPreviewIcon.setBackgroundColor(softBgColor)
        ivPreviewIcon.setColorFilter(accentColor)
        ivPreviewCheck.setBackgroundColor(accentColor)

        themeViews.forEach { (key, view) ->
            val isSelected = key == selectedThemeKey
            val opt = themes[key] ?: theme
            val bg = GradientDrawable()
            bg.cornerRadius = 14f * resources.displayMetrics.density
            bg.setColor(if (isSelected) Color.parseColor(opt.softBgHex) else Color.WHITE)
            bg.setStroke(
                (if (isSelected) 3 else 2) * resources.displayMetrics.density.toInt(),
                if (isSelected) Color.parseColor(opt.accentHex) else Color.parseColor("#13211A")
            )
            view.background = bg
            view.alpha = 1.0f
        }

        val scaleFactor = when (selectedTextSizeKey) {
            "medium" -> 0.92f
            "xlarge" -> 1.12f
            else -> 1.0f
        }
        tvPreviewHabitTitle.textSize = 16f * scaleFactor
        tvPreviewStreak.textSize = 13f * scaleFactor

        sizeViews.forEach { (key, button) ->
            val isSelected = key == selectedTextSizeKey
            if (isSelected) {
                button.setBackgroundColor(Color.parseColor("#FFFFFF"))
                button.setTextColor(Color.parseColor("#13211A"))
            } else {
                button.setBackgroundColor(Color.TRANSPARENT)
                button.setTextColor(Color.parseColor("#4B5850"))
            }
        }
    }
}