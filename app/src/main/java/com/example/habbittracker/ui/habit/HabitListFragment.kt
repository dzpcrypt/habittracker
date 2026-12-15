package com.example.habbittracker.ui.habitlist

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittracker.R

class HabitListFragment : Fragment(R.layout.fragment_habit_list) {

    private lateinit var adapter: HabitListAdapter
    private val habits = mutableListOf<HabitListItem>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnAddHabit = view.findViewById<ImageButton>(R.id.btnAddHabit)
        val etSearchHabit = view.findViewById<EditText>(R.id.etSearchHabit)
        val tvHabitCount = view.findViewById<TextView>(R.id.tvHabitCount)
        val rvHabits = view.findViewById<RecyclerView>(R.id.rvHabits)

        adapter = HabitListAdapter(
            onEditClick = { item ->
                Toast.makeText(requireContext(), "Sửa: ${item.title}", Toast.LENGTH_SHORT).show()
            },
            onDeleteClick = { item ->
                habits.removeAll { it.id == item.id }
                refreshList(etSearchHabit.text.toString(), tvHabitCount)
            },
            onItemClick = { item ->
                Toast.makeText(requireContext(), "Chi tiết: ${item.title}", Toast.LENGTH_SHORT).show()
            }
        )

        rvHabits.layoutManager = LinearLayoutManager(requireContext())
        rvHabits.adapter = adapter

        if (habits.isEmpty()) {
            habits.addAll(sampleHabits())
        }
        refreshList(etSearchHabit.text.toString(), tvHabitCount)

        btnAddHabit.setOnClickListener {
            val nextId = (habits.maxOfOrNull { it.id } ?: 0L) + 1L
            habits.add(
                0,
                HabitListItem(
                    id = nextId,
                    title = "Thói quen mới #$nextId",
                    subtitle = "Mục tiêu thực hiện hằng ngày",
                    meta = "Mỗi ngày · Không nhắc",
                    iconRes = R.drawable.ic_check,
                    iconTintHex = "#15803D",
                    iconBgHex = "#DCFCE7"
                )
            )
            refreshList(etSearchHabit.text.toString(), tvHabitCount)
        }

        etSearchHabit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshList(s?.toString().orEmpty(), tvHabitCount)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun refreshList(query: String, tvHabitCount: TextView) {
        val count = adapter.submitList(habits.toList(), query)
        tvHabitCount.text = "$count thói quen"
    }

    private fun sampleHabits(): List<HabitListItem> = listOf(
        HabitListItem(
            id = 1L,
            title = "Đọc sách 20 phút",
            subtitle = "Đọc ít nhất 20 phút trước khi ngủ",
            meta = "Mỗi ngày · Nhắc 20:00",
            iconRes = R.drawable.ic_book,
            iconTintHex = "#1D4ED8",
            iconBgHex = "#DBEAFE"
        ),
        HabitListItem(
            id = 2L,
            title = "Học tiếng Anh 30 phút",
            subtitle = "Từ vựng + nghe 1 bài podcast",
            meta = "Mỗi ngày · Nhắc 07:00",
            iconRes = R.drawable.ic_globe,
            iconTintHex = "#0F766E",
            iconBgHex = "#CCFBF1"
        ),
        HabitListItem(
            id = 3L,
            title = "Tập thể dục",
            subtitle = "Chạy bộ hoặc tập 30 phút",
            meta = "Mỗi ngày · Không nhắc",
            iconRes = R.drawable.ic_dumbbell,
            iconTintHex = "#C2410C",
            iconBgHex = "#FFEDD5"
        ),
        HabitListItem(
            id = 4L,
            title = "Ngủ trước 23:00",
            subtitle = "Tắt điện thoại lúc 22:30",
            meta = "Mỗi ngày · Nhắc 22:30",
            iconRes = R.drawable.ic_moon,
            iconTintHex = "#6D28D9",
            iconBgHex = "#EDE9FE"
        )
    )
}