package com.habittracker.app.ui.detail

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R
import java.time.LocalDate

enum class DayStatus {
    EMPTY, DONE, MISSED, REST_OR_FUTURE
}

data class CalendarCell(
    val date: LocalDate?,
    val status: DayStatus,
    val isToday: Boolean
)

class CalendarDayAdapter(
    private val onDayClick: (LocalDate, Boolean) -> Unit
) : RecyclerView.Adapter<CalendarDayAdapter.VH>() {

    private var cells: List<CalendarCell> = emptyList()

    fun submit(newCells: List<CalendarCell>) {
        cells = newCells
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvDay: TextView = view.findViewById(R.id.tvDay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = cells.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val cell = cells[position]
        val ctx = holder.itemView.context

        if (cell.date == null || cell.status == DayStatus.EMPTY) {
            holder.tvDay.text = ""
            holder.tvDay.background = null
            holder.tvDay.setOnClickListener(null)
            return
        }

        holder.tvDay.text = cell.date.dayOfMonth.toString()

        val bgColor = when (cell.status) {
            DayStatus.DONE -> ContextCompat.getColor(ctx, R.color.primary)
            DayStatus.MISSED -> ContextCompat.getColor(ctx, R.color.soft_orange)
            else -> Color.TRANSPARENT
        }
        val textColor = when (cell.status) {
            DayStatus.DONE -> ContextCompat.getColor(ctx, R.color.white)
            DayStatus.MISSED -> ContextCompat.getColor(ctx, R.color.orange_dark)
            else -> ContextCompat.getColor(ctx, R.color.muted_light)
        }

        val radiusPx = 10f * ctx.resources.displayMetrics.density
        val strokePx = (2f * ctx.resources.displayMetrics.density).toInt()
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(bgColor)
            if (cell.isToday) {
                setStroke(strokePx, ContextCompat.getColor(ctx, R.color.ink))
            }
        }
        holder.tvDay.background = drawable
        holder.tvDay.setTextColor(textColor)

        holder.tvDay.setOnClickListener {
            onDayClick(cell.date, cell.status == DayStatus.DONE)
        }
    }
}
