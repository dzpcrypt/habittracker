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
    private val isPickerMode: Boolean = false,
    private val onAdd: (LibraryItem) -> Unit
) : RecyclerView.Adapter<LibraryAdapter.VH>() {

    private var list: List<LibraryItem> = emptyList()
    private var addedNames: Set<String> = emptySet()

    fun submit(newList: List<LibraryItem>) {
        list = newList
        notifyDataSetChanged()
    }

    fun setAddedNames(names: Set<String>) {
        addedNames = names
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

        val alreadyAdded = !isPickerMode && addedNames.contains(LibraryViewModel.normalize(item.name.trim()))
        if (alreadyAdded) {
            h.btnAdd.text = "Đã thêm"
            h.btnAdd.isEnabled = false
            h.btnAdd.alpha = 0.5f
        } else {
            h.btnAdd.text = if (isPickerMode) "Chọn" else "Thêm"
            h.btnAdd.isEnabled = true
            h.btnAdd.alpha = 1f
        }

        h.btnAdd.setOnClickListener {
            if (!alreadyAdded) onAdd(item)
        }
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
