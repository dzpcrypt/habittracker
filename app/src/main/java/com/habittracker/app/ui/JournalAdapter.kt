package com.habittracker.app.ui

import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R
import com.habittracker.app.data.JournalEntry
import java.io.File

class JournalAdapter(
    private val items: MutableList<JournalEntry>,
    private val onLongClickItem: (JournalEntry) -> Unit
) : RecyclerView.Adapter<JournalAdapter.JournalViewHolder>() {

    class JournalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivMood: ImageView = itemView.findViewById(R.id.ivEntryMood)
        val tvMeta: TextView = itemView.findViewById(R.id.tvEntryMeta)
        val tvText: TextView = itemView.findViewById(R.id.tvEntryText)
        val ivThumb: ImageView = itemView.findViewById(R.id.ivEntryThumb)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JournalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_journal_entry, parent, false)
        return JournalViewHolder(view)
    }

    override fun onBindViewHolder(holder: JournalViewHolder, position: Int) {
        val item: JournalEntry = items[position]
        val context = holder.itemView.context

        holder.tvMeta.text = "${item.dateText} · ${item.moodLabel}"
        holder.tvText.text = item.text
        holder.ivMood.setImageResource(moodDrawable(item.mood))

        val fileName = item.imageFile
        if (!fileName.isNullOrBlank()) {
            holder.ivThumb.visibility = View.VISIBLE
            val imgFile = File(context.filesDir, fileName)
            val bitmap = if (imgFile.exists()) BitmapFactory.decodeFile(imgFile.absolutePath) else null
            if (bitmap != null) {
                holder.ivThumb.setImageBitmap(bitmap)
            } else {
                holder.ivThumb.setImageDrawable(null)
                holder.ivThumb.setBackgroundColor(Color.LTGRAY)
            }
        } else {
            holder.ivThumb.visibility = View.GONE
            holder.ivThumb.setImageDrawable(null)
        }

        holder.itemView.setOnLongClickListener {
            onLongClickItem(item)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<JournalEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    private fun moodDrawable(mood: Int): Int = when (mood) {
        1 -> R.drawable.ic_mood_1
        2 -> R.drawable.ic_mood_2
        3 -> R.drawable.ic_mood_3
        4 -> R.drawable.ic_mood_4
        5 -> R.drawable.ic_mood_5
        else -> R.drawable.ic_mood_3
    }
}