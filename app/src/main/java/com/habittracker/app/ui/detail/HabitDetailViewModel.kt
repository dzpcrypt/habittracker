package com.habittracker.app.ui.detail

import androidx.lifecycle.ViewModel
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.data.repository.LogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.YearMonth

class HabitDetailViewModel : ViewModel() {

    private val habitRepo = HabitRepository()
    private val logRepo = LogRepository()

    private val _habit = MutableStateFlow<Habit?>(null)
    val habit: StateFlow<Habit?> = _habit.asStateFlow()

    private val _doneDates = MutableStateFlow<Set<LocalDate>>(emptySet())
    val doneDates: StateFlow<Set<LocalDate>> = _doneDates.asStateFlow()

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _notFound = MutableStateFlow(false)
    val notFound: StateFlow<Boolean> = _notFound.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    private var habitId: String = ""
    private var habitsListener: ValueEventListener? = null
    private var logsListener: ValueEventListener? = null

    fun start(id: String) {
        if (habitId == id && habitsListener != null) return
        stopListeners()
        habitId = id
        _loading.value = true

        habitsListener = habitRepo.listenHabits(
            onChange = { list ->
                val found = list.firstOrNull { it.id == id }
                _loading.value = false
                if (found == null) {
                    _notFound.value = true
                } else {
                    _habit.value = found
                }
            },
            onError = { err ->
                _loading.value = false
                _message.value = err
            }
        )

        logsListener = logRepo.listenAllLogs(
            onChange = { allLogs ->
                val raw = allLogs[id].orEmpty()
                val parsed = mutableSetOf<LocalDate>()
                for (key in raw) {
                    try {
                        parsed.add(LocalDate.parse(key))
                    } catch (_: Exception) {
                        // bỏ qua ngày sai định dạng
                    }
                }
                _doneDates.value = parsed
            },
            onError = { err ->
                _message.value = err
            }
        )
    }

    fun prevMonth() {
        _month.value = _month.value.minusMonths(1)
    }

    fun nextMonth() {
        val next = _month.value.plusMonths(1)
        if (!next.isAfter(YearMonth.now())) {
            _month.value = next
        }
    }

    fun setDateDone(date: LocalDate, done: Boolean) {
        if (habitId.isEmpty()) return
        logRepo.setDone(habitId, date.toString(), done) { err ->
            if (err != null) {
                _message.value = err
            }
        }
    }

    fun clearMessage() {
        _message.value = ""
    }

    private fun stopListeners() {
        habitsListener?.let { habitRepo.stopListen(it) }
        logsListener?.let { logRepo.stopListen(it) }
        habitsListener = null
        logsListener = null
    }

    override fun onCleared() {
        stopListeners()
    }
}
