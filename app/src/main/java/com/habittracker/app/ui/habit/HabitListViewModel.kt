package com.habittracker.app.ui.habit

import androidx.lifecycle.ViewModel
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.Normalizer

class HabitListViewModel : ViewModel() {

    private val repo = HabitRepository()
    private val _allHabits = MutableStateFlow<List<Habit>>(emptyList())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _habits = MutableStateFlow<List<Habit>>(emptyList())
    val habits: StateFlow<List<Habit>> = _habits.asStateFlow()

    private val _totalCount = MutableStateFlow(0)
    val totalCount: StateFlow<Int> = _totalCount.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    private val listener: ValueEventListener = repo.listenHabits(
        onChange = { list ->
            _allHabits.value = list
            _totalCount.value = list.size
            _loading.value = false
            applyFilter()
        },
        onError = { msg ->
            _error.value = msg
            _loading.value = false
        }
    )

    fun setQuery(q: String) {
        _query.value = q
        applyFilter()
    }

    fun deleteHabit(id: String, onDone: (String?) -> Unit) {
        repo.deleteHabit(id, onDone)
    }

    fun clearError() {
        _error.value = ""
    }

    private fun applyFilter() {
        val key = normalize(_query.value.trim())
        val all = _allHabits.value
        _habits.value = if (key.isEmpty()) {
            all
        } else {
            all.filter {
                normalize(it.name).contains(key) || normalize(it.description).contains(key)
            }
        }
    }

    // Bỏ dấu tiếng Việt, không phân biệt hoa thường ("doc sach" khớp "Đọc sách")
    private fun normalize(s: String): String {
        val n = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return n.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace('đ', 'd')
    }

    override fun onCleared() {
        repo.stopListen(listener)
    }
}
