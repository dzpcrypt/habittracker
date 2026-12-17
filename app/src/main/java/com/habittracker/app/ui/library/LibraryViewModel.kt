package com.habittracker.app.ui.library

import androidx.lifecycle.ViewModel
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.model.LibraryItem
import com.habittracker.app.data.remote.LibraryRepository
import com.habittracker.app.data.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.Normalizer

class LibraryViewModel : ViewModel() {
    private val repo = LibraryRepository()
    private val habitRepo = HabitRepository()
    private var all: List<LibraryItem> = emptyList()      // danh sách gốc

    private val _items = MutableStateFlow<List<LibraryItem>>(emptyList())   // danh sách đã lọc
    val items: StateFlow<List<LibraryItem>> = _items.asStateFlow()

    private val _categories = MutableStateFlow<List<String>>(emptyList())
    val categories: StateFlow<List<String>> = _categories.asStateFlow()

    private val _addedNames = MutableStateFlow<Set<String>>(emptySet())
    val addedNames: StateFlow<Set<String>> = _addedNames.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Giữ từ khóa và nhóm trong ViewModel để xoay màn hình không mất
    val query = MutableStateFlow("")
    val category = MutableStateFlow("")                    // "" nghĩa là Tất cả

    private val habitsListener: ValueEventListener = habitRepo.listenHabits(
        onChange = { list ->
            _addedNames.value = list.map { normalize(it.name.trim()) }.toSet()
        },
        onError = { /* không chặn việc xem thư viện */ }
    )

    fun load() {
        _loading.value = true
        _error.value = null
        repo.load { data, err ->
            _loading.value = false
            if (data != null) {
                all = data
                _categories.value = data.map { it.category }.distinct()
                applyFilter()
            } else {
                _error.value = err
            }
        }
    }

    fun addToHabits(item: LibraryItem, onDone: (String?) -> Unit) {
        val habit = Habit(
            name = item.name,
            description = item.description,
            icon = item.icon,
            color = item.color
        )
        habitRepo.addHabit(habit, onDone)
    }

    fun setQuery(q: String) {
        query.value = q
        applyFilter()
    }

    fun setCategory(c: String) {
        category.value = c
        applyFilter()
    }

    private fun applyFilter() {
        val key = normalize(query.value.trim())
        _items.value = all.filter {
            (category.value.isEmpty() || it.category == category.value) &&
                    (key.isEmpty() || normalize(it.name).contains(key))
        }
    }

    override fun onCleared() {
        habitRepo.stopListen(habitsListener)
    }

    companion object {
        // Bỏ dấu, không phân biệt hoa thường: "doc sach" khớp "Đọc sách"
        fun normalize(s: String): String {
            val n = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            return n.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
                .replace('đ', 'd')
        }
    }
}
