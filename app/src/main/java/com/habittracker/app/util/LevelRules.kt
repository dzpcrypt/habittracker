package com.habittracker.app.util

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.habittracker.app.R

object LevelRules {
    const val XP_PER_LEVEL = 200
    val FRAMES = intArrayOf(
        R.drawable.frame_0, R.drawable.frame_1, R.drawable.frame_2,
        R.drawable.frame_3, R.drawable.frame_4, R.drawable.frame_5
    )
    val NAME_COLORS = intArrayOf(
        R.color.name_0, R.color.name_1, R.color.name_2,
        R.color.name_3, R.color.name_4, R.color.name_5
    )

    fun level(xp: Int) = xp / XP_PER_LEVEL + 1
    fun tierLevels(c: Context): IntArray = c.resources.getIntArray(R.array.tier_levels)             // A12
    fun tierOf(c: Context, level: Int): Int = tierLevels(c).indexOfLast { level >= it }             // mốc cao nhất đã đạt
    fun isUnlocked(c: Context, tier: Int, level: Int) = level >= tierLevels(c)[tier]
    fun title(c: Context, level: Int): String =
        c.resources.getStringArray(R.array.tier_titles)[tierOf(c, level).coerceAtLeast(0)]

    /** Tô khung + màu tên. Gọi ở Hồ sơ, màn Phần thưởng, item bảng xếp hạng. */
    fun applyLook(frameView: View, nameView: TextView, frame: Int, nameColor: Int) {
        val f = frame.coerceIn(0, 5)
        val n = nameColor.coerceIn(0, 5)                    // dữ liệu lạ từ Firebase cũng không văng
        frameView.setBackgroundResource(FRAMES[f])           // A06
        nameView.setTextColor(ContextCompat.getColor(nameView.context, NAME_COLORS[n]))
    }
}