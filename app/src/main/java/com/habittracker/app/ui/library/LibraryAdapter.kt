package com.habittracker.app.ui.library

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R
import com.habittracker.app.data.model.LibraryItem

class LibraryAdapter(
    private val onAdd: (LibraryItem) -> Unit
) : RecyclerView.Adapter<LibraryAdapter.VH>() {

    private var list: List<LibraryItem> = emptyList()

    fun submit(newList: List<LibraryItem>) {
        list = newList
        notifyDataSetChanged()
        }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val iconBox: FrameLayout = v.findViewById(R.id.iconBox)
        val imgIcon: ImageView = v.findViewById(R.id.imgIcon)
        val tvName: TextView = v.findViewById(R.id.tvName)
        val tvDesc: TextView = v.findViewById(R.id.tvDesc)
        val btnAdd: Button = v.findViewById(R.id.btnAdd)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_library, parent, false)
        return VH(v)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val item = list[position]
        h.tvName.text = item.name
        h.tvDesc.text = item.description
        h.imgIcon.setImageResource(iconRes(item.icon))

        // Màu lấy từ JSON; sai mã màu thì dùng màu chính, không crash
        val color = try {
            Color.parseColor(item.color)
        } catch (e: IllegalArgumentException) {
            h.itemView.context.getColor(R.color.primary)
        }
        h.imgIcon.setColorFilter(color)
        h.iconBox.backgroundTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 40))

        h.btnAdd.setOnClickListener { onAdd(item) }
    }

    private fun iconRes(name: String): Int = when (name) {
        "book" -> R.drawable.ic_book
        "globe" -> R.drawable.ic_globe
        "dumbbell" -> R.drawable.ic_dumbbell
        "moon" -> R.drawable.ic_moon
        "water" -> R.drawable.ic_water
        "music" -> R.drawable.ic_music
        "heart" -> R.drawable.ic_heart
        else -> R.drawable.ic_book      // "run" và icon lạ: dùng tạm ic_book
    }
}