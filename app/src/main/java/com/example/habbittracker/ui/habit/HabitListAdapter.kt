package com.example.habbittracker.ui.habitlist

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittracker.R

data class HabitListItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val meta: String,
    val iconRes: Int,
    val iconTintHex: String = "#1D4ED8",
    val iconBgHex: String = "#DBEAFE"
)

class HabitListAdapter(
    private val onEditClick: (HabitListItem) -> Unit = {},
    private val onDeleteClick: (HabitListItem) -> Unit = {},
    private val onItemClick: (HabitListItem) -> Unit = {}
) : RecyclerView.Adapter<HabitListAdapter.HabitViewHolder>() {

    private var allItems: List<HabitListItem> = emptyList()
    private var visibleItems: MutableList<HabitListItem> = mutableListOf()

    inner class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconBox: FrameLayout = itemView.findViewById(R.id.iconBox)
        val ivHabitIcon: ImageView = itemView.findViewById(R.id.ivHabitIcon)
        val tvHabitTitle: TextView = itemView.findViewById(R.id.tvHabitTitle)
        val tvHabitSubtitle: TextView = itemView.findViewById(R.id.tvHabitSubtitle)
        val tvHabitMeta: TextView = itemView.findViewById(R.id.tvHabitMeta)
        val btnEditHabit: ImageButton = itemView.findViewById(R.id.btnEditHabit)
        val btnDeleteHabit: ImageButton = itemView.findViewById(R.id.btnDeleteHabit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habit_list, parent, false)
        return HabitViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val item = visibleItems[position]
        holder.tvHabitTitle.text = item.title
        holder.tvHabitSubtitle.text = item.subtitle
        holder.tvHabitMeta.text = item.meta

        holder.ivHabitIcon.setImageResource(item.iconRes)
        holder.ivHabitIcon.imageTintList = ColorStateList.valueOf(Color.parseColor(item.iconTintHex))
        holder.iconBox.backgroundTintList = ColorStateList.valueOf(Color.parseColor(item.iconBgHex))

        holder.itemView.setOnClickListener { onItemClick(item) }
        holder.btnEditHabit.setOnClickListener { onEditClick(item) }
        holder.btnDeleteHabit.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount(): Int = visibleItems.size

    fun submitList(newItems: List<HabitListItem>, query: String = ""): Int {
        allItems = newItems
        return filter(query)
    }

    fun filter(query: String): Int {
        val keyword = query.trim().lowercase()
        visibleItems = if (keyword.isEmpty()) {
            allItems.toMutableList()
        } else {
            allItems.filter {
                it.title.lowercase().contains(keyword) ||
                        it.subtitle.lowercase().contains(keyword) ||
                        it.meta.lowercase().contains(keyword)
            }.toMutableList()
        }
        notifyDataSetChanged()
        return visibleItems.size
    }
}