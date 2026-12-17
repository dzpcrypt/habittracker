package com.habittracker.app.ui.setup

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R

// Một thói quen gợi ý: tên, icon và màu dùng khi tạo thói quen
class Suggest(val name: String, val icon: String, val color: String)

class SuggestAdapter(
    private val selected: MutableSet<String>,
    private val onChange: () -> Unit
) : RecyclerView.Adapter<SuggestAdapter.Holder>() {

    private var items = listOf<Suggest>()

    fun setItems(list: List<Suggest>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val cbSuggest: CheckBox = view.findViewById(R.id.cbSuggest)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_suggest, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.cbSuggest.text = item.name
        // Gỡ listener cũ trước khi đặt isChecked, nếu không dòng được tái sử dụng sẽ gọi nhầm
        holder.cbSuggest.setOnCheckedChangeListener(null)
        holder.cbSuggest.isChecked = selected.contains(item.name)
        holder.cbSuggest.setOnCheckedChangeListener { _, checked ->
            if (checked) selected.add(item.name) else selected.remove(item.name)
            onChange()
        }
    }

    override fun getItemCount(): Int = items.size
}
