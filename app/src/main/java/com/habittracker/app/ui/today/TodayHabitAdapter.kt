package com.habittracker.app.ui.today

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R

class TodayHabitAdapter(
    private val onToggle: (TodayItem) -> Unit,
    private val onOpen: (TodayItem) -> Unit
) : RecyclerView.Adapter<TodayHabitAdapter.HabitViewHolder>() {

    private var items: List<TodayItem> = listOf()

    fun setItems(list: List<TodayItem>) {
        items = list
        notifyDataSetChanged()
    }

    class HabitViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val card: LinearLayout = view.findViewById(R.id.card)
        val rowContent: View = view.findViewById(R.id.rowContent)
        val iconBox: View = view.findViewById(R.id.iconBox)
        val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvStreak: TextView = view.findViewById(R.id.tvStreak)
        val btnCheck: View = view.findViewById(R.id.btnCheck)
        val ivCheck: ImageView = view.findViewById(R.id.ivCheck)
        val tvBadge: TextView = view.findViewById(R.id.tvBadgeDone)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_habit_today, parent, false)
        return HabitViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context
        val dp = context.resources.displayMetrics.density

        holder.tvName.text = item.habit.name
        holder.ivIcon.setImageResource(getIcon(item.habit.icon))
        holder.ivIcon.setColorFilter(Color.parseColor(item.habit.color))
        holder.iconBox.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, getSoftColor(item.habit.color)))

        // TODO TV3: thay bằng số ngày thật khi có StreakCalculator
        holder.tvStreak.text = "Chuỗi –"

        if (item.done) {
            // Thẻ đã xong "lún" xuống 3dp nên padding trên/dưới đổi theo
            holder.card.setBackgroundResource(R.drawable.bg_habit_card_done)
            holder.card.setPadding((12 * dp).toInt(), (13 * dp).toInt(), (10 * dp).toInt(), (11 * dp).toInt())
            holder.btnCheck.setBackgroundResource(R.drawable.bg_check_on)
            holder.ivCheck.visibility = View.VISIBLE
            holder.tvBadge.visibility = View.VISIBLE
        } else {
            holder.card.setBackgroundResource(R.drawable.bg_habit_card)
            holder.card.setPadding((12 * dp).toInt(), (10 * dp).toInt(), (10 * dp).toInt(), (14 * dp).toInt())
            holder.btnCheck.setBackgroundResource(R.drawable.bg_circle_check)
            holder.ivCheck.visibility = View.GONE
            holder.tvBadge.visibility = View.GONE
        }

        holder.btnCheck.setOnClickListener { onToggle(item) }
        holder.rowContent.setOnClickListener { onOpen(item) }
    }

    private fun getIcon(icon: String): Int {
        return when (icon) {
            "globe" -> R.drawable.ic_globe
            "dumbbell" -> R.drawable.ic_dumbbell
            "moon" -> R.drawable.ic_moon
            "water" -> R.drawable.ic_water
            "music" -> R.drawable.ic_music
            "heart" -> R.drawable.ic_heart
            "pencil" -> R.drawable.ic_pencil
            "sun" -> R.drawable.ic_sun
            "code" -> R.drawable.ic_code
            else -> R.drawable.ic_book
        }
    }

    private fun getSoftColor(color: String): Int {
        return when (color) {
            "#1D5FB8" -> R.color.soft_blue
            "#0E7C6B" -> R.color.soft_teal
            "#C2410C" -> R.color.soft_orange
            "#6D3FC8" -> R.color.soft_purple
            "#B4236E" -> R.color.soft_pink
            else -> R.color.soft_green
        }
    }
}
