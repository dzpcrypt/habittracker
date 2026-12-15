package com.habittracker.app.ui // đổi thành package đúng của thư mục bạn tạo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R // đổi nếu package R của bạn khác

class HabitStatAdapter : RecyclerView.Adapter<HabitStatAdapter.VH>() {

    data class Item(val name: String, val doneDays: Int, val ratePercent: Int)

    private val items = mutableListOf<Item>()

    fun submitList(newItems: List<Item>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_habit_stat, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.tvName.text = item.name
        holder.tvSummary.text = "${item.doneDays}/7 · ${item.ratePercent}%"
        holder.progress.progress = item.ratePercent.coerceIn(0, 100)
    }

    override fun getItemCount(): Int = items.size

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvHabitName)
        val tvSummary: TextView = view.findViewById(R.id.tvHabitSummary)
        val progress: ProgressBar = view.findViewById(R.id.progressHabit)
    }
}