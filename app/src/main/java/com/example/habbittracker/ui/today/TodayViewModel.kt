package com.example.habbittracker.ui.today

import androidx.lifecycle.ViewModel
import com.example.habbittracker.data.model.Habit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

// Dùng class thường (không phải data class) để StateFlow luôn phát lại khi đổi ngày
class TodayItem(val habit: Habit, val done: Boolean, val streak: Int)

class TodayViewModel : ViewModel() {

    // Dữ liệu mẫu, sau này thay bằng Firebase
    private val habits = listOf(
        Habit(id = "book", name = "Đọc sách 20 phút", icon = "book", color = "#1D5FB8"),
        Habit(id = "eng", name = "Học tiếng Anh 30 phút", icon = "globe", color = "#0E7C6B"),
        Habit(id = "gym", name = "Tập thể dục", icon = "dumbbell", color = "#C2410C"),
        Habit(id = "sleep", name = "Ngủ trước 23:00", icon = "moon", color = "#6D3FC8")
    )
    private val streaks = mapOf("book" to 5, "eng" to 12, "gym" to 0, "sleep" to 3)

    // Ngày -> id các thói quen đã làm ngày đó
    private val doneMap = mutableMapOf<LocalDate, MutableSet<String>>()

    val today: LocalDate = LocalDate.now()
    var selected: LocalDate = today
        private set

    private val _items = MutableStateFlow<List<TodayItem>>(emptyList())
    val items: StateFlow<List<TodayItem>> = _items.asStateFlow()

    init {
        doneMap[today] = mutableSetOf("book", "eng")
        load()
    }

    fun selectDay(date: LocalDate) {
        selected = date
        load()
    }

    fun toggleDone(habitId: String) {
        val set = doneMap.getOrPut(selected) { mutableSetOf() }
        if (set.contains(habitId)) set.remove(habitId) else set.add(habitId)
        load()
    }

    private fun load() {
        val dayOfWeek = selected.dayOfWeek.value // 1 = Thứ 2 ... 7 = Chủ nhật
        val done = doneMap[selected] ?: mutableSetOf()
        val list = mutableListOf<TodayItem>()
        for (h in habits) {
            if (h.repeatDays.contains(dayOfWeek)) {
                list.add(TodayItem(h, done.contains(h.id), streaks[h.id] ?: 0))
            }
        }
        _items.value = list
    }
}
