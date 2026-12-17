package com.habittracker.app.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R
import java.util.Locale

class HabitStatAdapter : ListAdapter<HabitStatAdapter.Item, HabitStatAdapter.VH>(Diff) {

    data class Item(
        val name: String,
        val doneDays: Int,
        val targetDays: Int = 7,
        val ratePercent: Double,
        val colorHex: String? = null
    )

    object Diff : DiffUtil.ItemCallback<Item>() {
        override fun areItemsTheSame(oldItem: Item, newItem: Item) = oldItem.name == newItem.name
        override fun areContentsTheSame(oldItem: Item, newItem: Item) = oldItem == newItem
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvHabitName)
        val tvRatio: TextView = view.findViewById(R.id.tvHabitRatio)
        val progress: ProgressBar = view.findViewById(R.id.progressHabit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habit_stat, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val target = item.targetDays.coerceAtLeast(1)
        val done = item.doneDays.coerceIn(0, target)
        val pctText = String.format(Locale("vi", "VN"), "%.1f%%", item.ratePercent)

        holder.tvName.text = item.name
        holder.tvRatio.text = "$done/$target · $pctText"

        val colorInt = parseColorSafe(item.colorHex)
        holder.progress.max = target
        holder.progress.progress = done
        holder.progress.progressTintList = ColorStateList.valueOf(colorInt)
    }

    private fun parseColorSafe(hex: String?): Int {
        if (hex.isNullOrBlank()) return Color.parseColor("#16A34A")
        return try {
            val normalized = if (hex.startsWith("#")) hex else "#$hex"
            Color.parseColor(normalized)
        } catch (_: IllegalArgumentException) {
            Color.parseColor("#16A34A")
        }
    }
}