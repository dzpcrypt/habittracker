package com.habittracker.app.ui.setup

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SetupViewModel : ViewModel() {

    private val habitRepo = HabitRepository()

    // Tên các thói quen gợi ý đang tick, để ở ViewModel thì xoay màn hình không mất
    val selected = mutableSetOf<String>()

    // Tên các thói quen đã tạo thành công, bấm lại sau khi lỗi thì không tạo trùng
    private val created = mutableSetOf<String>()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()
    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()
    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    // Gọi addHabit cho từng cái, đếm số callback trả về; đủ N lần mới biết xong hay lỗi
    fun createHabits(list: List<Suggest>) {
        if (_saving.value) return
        val todo = list.filter { !created.contains(it.name) }
        if (todo.isEmpty()) {
            _done.value = true
            return
        }

        _saving.value = true
        var count = 0
        var failed = ""
        for (s in todo) {
            val habit = Habit(name = s.name, icon = s.icon, color = s.color)
            habitRepo.addHabit(habit) { err ->
                count++
                if (err == null) created.add(s.name) else failed = err
                if (count == todo.size) {
                    _saving.value = false
                    if (failed.isEmpty()) {
                        _done.value = true
                    } else {
                        _error.value = "Không tạo được thói quen: $failed"
                    }
                }
            }
        }
    }

    fun clearError() {
        _error.value = ""
    }
}
