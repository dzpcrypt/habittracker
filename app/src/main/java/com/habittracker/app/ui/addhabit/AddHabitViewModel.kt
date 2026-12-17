package com.habittracker.app.ui.addhabit

import android.content.Context
import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.util.ReminderScheduler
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

    // Chế độ sửa: id khác null
    var editId: String? = null
        private set
    private var editHabit: Habit? = null

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()
    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()
    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()
    // Dữ liệu cũ vừa tải về, Activity điền vào form xong thì gọi onFilled()
    private val _loaded = MutableStateFlow<Habit?>(null)
    val loaded: StateFlow<Habit?> = _loaded.asStateFlow()

    // Danh sách thói quen đang có, dùng để kiểm tra trùng tên
    private var habits: List<Habit> = listOf()
    private val habitListener = habitRepo.listenHabits(
        onChange = { list -> habits = list },
        onError = { message -> _error.value = message }
    )

    fun load(id: String) {
        editId = id
        habitRepo.getHabit(id) { habit ->
            if (habit == null) {
                _error.value = "Không tải được thói quen"
            } else {
                editHabit = habit
                _loaded.value = habit
            }
        }
    }

    fun onFilled() {
        _loaded.value = null
    }

    // So sánh không phân biệt hoa thường, bỏ qua chính thói quen đang sửa
    fun isDuplicate(name: String): Boolean {
        for (h in habits) {
            if (h.id != editId && h.name.trim().equals(name, ignoreCase = true)) return true
        }
        return false
    }

    fun save(context: Context, name: String, desc: String, icon: String, color: String, days: List<Int>) {
        val appContext = context.applicationContext
        val habit = Habit(
            name = name,
            description = desc,
            icon = icon,
            color = color,
            repeatDays = days,
            reminderTime = if (remind) time else ""
        )
        val onDone: (String?) -> Unit = { err ->
            _saving.value = false
            if (err == null) {
                if (habit.reminderTime.isNotBlank()) {
                    ReminderScheduler.schedule(appContext, habit)
                } else if (habit.id.isNotBlank()) {
                    ReminderScheduler.cancel(appContext, habit.id)
                }
                _saved.value = true
            } else {
                _error.value = "Không lưu được: $err"
            }
        }

        val old = editHabit
        if (editId == null) {
            _saving.value = true
            habitRepo.addHabit(habit, onDone)
        } else if (old != null) {
            // Giữ nguyên id và ngày tạo của thói quen cũ
            habit.id = old.id
            habit.createdAt = old.createdAt
            _saving.value = true
            habitRepo.updateHabit(habit, onDone)
        } else {
            _error.value = "Đang tải dữ liệu, thử lại sau giây lát"
        }
    }

    fun delete(context: Context) {
        val id = editId ?: return
        val appContext = context.applicationContext
        _saving.value = true
        habitRepo.deleteHabit(id) { err ->
            _saving.value = false
            if (err == null) {
                ReminderScheduler.cancel(appContext, id)
                _saved.value = true
            } else {
                _error.value = "Không xoá được: $err"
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
