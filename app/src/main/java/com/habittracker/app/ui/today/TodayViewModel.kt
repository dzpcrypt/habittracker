package com.habittracker.app.ui.today

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.data.repository.LogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

// Dùng class thường (không phải data class) để StateFlow luôn phát lại khi dữ liệu đổi
class TodayItem(val habit: Habit, val done: Boolean)

class TodayViewModel : ViewModel() {

    private val habitRepo = HabitRepository()
    private val logRepo = LogRepository()

    private var habits: List<Habit> = listOf()
    private var doneIds: Set<String> = setOf()
    private val saving = mutableSetOf<String>()   // id các thói quen đang ghi tick
    private var sampleAdded = false

    val today: LocalDate = LocalDate.now()
    var selected: LocalDate = today
        private set

    private val _items = MutableStateFlow<List<TodayItem>>(emptyList())
    val items: StateFlow<List<TodayItem>> = _items.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    private val habitListener = habitRepo.listenHabits(
        onChange = { list ->
            // TODO xoa khi co man Them thoi quen
            if (list.isEmpty() && !sampleAdded) {
                sampleAdded = true
                addSampleHabits()
            }
            habits = list
            _loading.value = false
            load()
        },
        onError = { message ->
            _error.value = message
            _loading.value = false
        }
    )

    private var logListener = listenLogs()

    // Nghe các thói quen đã tick trong ngày đang chọn
    private fun listenLogs() = logRepo.listenDone(
        selected.toString(),
        onChange = { ids ->
            doneIds = ids
            load()
        },
        onError = { message -> _error.value = message }
    )

    fun selectDay(date: LocalDate) {
        selected = date
        logRepo.stopListen(logListener)
        logListener = listenLogs()
        load()
    }

    fun toggleDone(habitId: String, done: Boolean) {
        if (saving.contains(habitId)) return   // đang ghi thì bỏ qua lần bấm tiếp
        saving.add(habitId)
        logRepo.setDone(habitId, selected.toString(), !done) { err ->
            saving.remove(habitId)
            if (err != null) _error.value = "Không lưu được, thử lại"
        }
    }

    fun clearError() {
        _error.value = ""
    }

    private fun load() {
        val dayOfWeek = selected.dayOfWeek.value // 1 = Thứ 2 ... 7 = Chủ nhật
        val list = mutableListOf<TodayItem>()
        for (h in habits) {
            if (h.repeatDays.contains(dayOfWeek)) {
                list.add(TodayItem(h, doneIds.contains(h.id)))
            }
        }
        _items.value = list
    }

    // TODO xoa khi co man Them thoi quen
    private fun addSampleHabits() {
        val samples = listOf(
            Habit(name = "Đọc sách 20 phút", icon = "book", color = "#1D5FB8"),
            Habit(name = "Học tiếng Anh 30 phút", icon = "globe", color = "#0E7C6B"),
            Habit(name = "Tập thể dục", icon = "dumbbell", color = "#C2410C"),
            Habit(name = "Ngủ trước 23:00", icon = "moon", color = "#6D3FC8")
        )
        for (h in samples) {
            habitRepo.addHabit(h) { err ->
                if (err != null) _error.value = err
            }
        }
    }

    // ViewModel bị huỷ thì ngừng nghe Firebase
    override fun onCleared() {
        habitRepo.stopListen(habitListener)
        logRepo.stopListen(logListener)
    }
}
