package com.habittracker.app.ui.addhabit

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AddHabitViewModel : ViewModel() {

    private val habitRepo = HabitRepository()

    // Lựa chọn trên màn hình, giữ trong ViewModel để xoay màn hình không bị mất
    var iconIndex = 0
    var colorIndex = 0
    var remind = true
    var time = "20:00"

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()
    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()
    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    // Danh sách thói quen đang có, dùng để kiểm tra trùng tên
    private var habits: List<Habit> = listOf()
    private val habitListener = habitRepo.listenHabits(
        onChange = { list -> habits = list },
        onError = { message -> _error.value = message }
    )

    // So sánh không phân biệt hoa thường
    fun isDuplicate(name: String): Boolean {
        for (h in habits) {
            if (h.name.trim().equals(name, ignoreCase = true)) return true
        }
        return false
    }

    fun save(name: String, desc: String, icon: String, color: String, days: List<Int>) {
        val habit = Habit(
            name = name,
            description = desc,
            icon = icon,
            color = color,
            repeatDays = days,
            reminderTime = if (remind) time else ""
        )
        _saving.value = true
        habitRepo.addHabit(habit) { err ->
            _saving.value = false
            if (err == null) {
                // TODO TV5: ReminderScheduler.schedule(context, habit) nếu reminderTime khác ""
                _saved.value = true
            } else {
                _error.value = "Không lưu được: $err"
            }
        }
    }

    fun clearError() {
        _error.value = ""
    }

    override fun onCleared() {
        habitRepo.stopListen(habitListener)
    }
}
