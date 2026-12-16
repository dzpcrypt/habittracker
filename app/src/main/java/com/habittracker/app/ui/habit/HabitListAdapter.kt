package com.habittracker.app.ui.habit

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R
import com.habittracker.app.data.model.Habit

class HabitListAdapter(
    private val onEditClick: (Habit) -> Unit = {},
    private val onDeleteClick: (Habit) -> Unit = {},
    private val onItemClick: (Habit) -> Unit = {}
) : RecyclerView.Adapter<HabitListAdapter.HabitViewHolder>() {

    private var items: List<Habit> = emptyList()
    private var isGridMode: Boolean = false

    inner class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconBox: FrameLayout = itemView.findViewById(R.id.iconBox)
        val ivHabitIcon: ImageView = itemView.findViewById(R.id.ivHabitIcon)
        val layoutHabitText: View = itemView.findViewById(R.id.layoutHabitText)
        val gridSpacer: View = itemView.findViewById(R.id.gridSpacer)
        val tvHabitTitle: TextView = itemView.findViewById(R.id.tvHabitTitle)
        val tvHabitSubtitle: TextView = itemView.findViewById(R.id.tvHabitSubtitle)
        val tvHabitMeta: TextView = itemView.findViewById(R.id.tvHabitMeta)
        val btnEditHabit: ImageButton = itemView.findViewById(R.id.btnEditHabit)
        val btnDeleteHabit: ImageButton = itemView.findViewById(R.id.btnDeleteHabit)
    }

    fun setGridMode(grid: Boolean) {
        if (isGridMode != grid) {
            isGridMode = grid
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habit_list, parent, false)
        return HabitViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val habit = items[position]
        if (isGridMode) {
            holder.layoutHabitText.visibility = View.GONE
            holder.gridSpacer.visibility = View.VISIBLE
        } else {
            holder.layoutHabitText.visibility = View.VISIBLE
            holder.gridSpacer.visibility = View.GONE
            holder.tvHabitTitle.text = habit.name

            if (habit.description.isBlank()) {
                holder.tvHabitSubtitle.visibility = View.GONE
            } else {
                holder.tvHabitSubtitle.visibility = View.VISIBLE
                holder.tvHabitSubtitle.text = habit.description
            }
            holder.tvHabitMeta.text = formatMeta(habit)
        }

        holder.ivHabitIcon.setImageResource(iconRes(habit.icon))
        val color = try {
            Color.parseColor(habit.color)
        } catch (e: IllegalArgumentException) {
            ContextCompat.getColor(holder.itemView.context, R.color.primary)
        }
        holder.ivHabitIcon.imageTintList = ColorStateList.valueOf(color)
        holder.iconBox.backgroundTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 38))

        holder.itemView.setOnClickListener { onItemClick(habit) }
        holder.itemView.setOnLongClickListener {
            onDeleteClick(habit)
            true
        }
        holder.btnEditHabit.setOnClickListener { onEditClick(habit) }
        holder.btnDeleteHabit.setOnClickListener { onDeleteClick(habit) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<Habit>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatMeta(habit: Habit): String {
        val days = habit.repeatDays.distinct().sorted()
        val schedule = when {
            days.size >= 7 || days.isEmpty() -> "Mỗi ngày"
            days == listOf(1, 2, 3, 4, 5) -> "Thứ 2 – Thứ 6"
            days == listOf(6, 7) -> "Cuối tuần"
            else -> days.joinToString(", ") { if (it == 7) "CN" else "T${it + 1}" }
        }
        val remind = if (habit.reminderTime.isBlank()) "Không nhắc" else "Nhắc ${habit.reminderTime}"
        return "$schedule · $remind"
    }

    private fun iconRes(name: String): Int = when (name) {
        "book" -> R.drawable.ic_book
        "globe" -> R.drawable.ic_globe
        "dumbbell" -> R.drawable.ic_dumbbell
        "moon" -> R.drawable.ic_moon
        "water" -> R.drawable.ic_water
        "pencil" -> R.drawable.ic_pencil
        "music" -> R.drawable.ic_music
        "heart" -> R.drawable.ic_heart
        "sun" -> R.drawable.ic_sun
        "code" -> R.drawable.ic_code
        else -> R.drawable.ic_book
    }
}
