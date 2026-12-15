package com.habittracker.app.ui.library

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.LibraryItem
import com.habittracker.app.data.remote.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.Normalizer

class LibraryViewModel : ViewModel() {
    private val repo = LibraryRepository()
    private var all: List<LibraryItem> = emptyList()      // danh sách gốc

    private val _items = MutableStateFlow<List<LibraryItem>>(emptyList())   // danh sách đã lọc
    val items: StateFlow<List<LibraryItem>> = _items

    private val _categories = MutableStateFlow<List<String>>(emptyList())
    val categories: StateFlow<List<String>> = _categories

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Giữ từ khóa và nhóm trong ViewModel để xoay màn hình không mất
    val query = MutableStateFlow("")
    val category = MutableStateFlow("")                    // "" nghĩa là Tất cả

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

    fun setQuery(q: String) { query.value = q; applyFilter() }
    fun setCategory(c: String) { category.value = c; applyFilter() }

    private fun applyFilter() {
        val key = normalize(query.value.trim())
        _items.value = all.filter {
            (category.value.isEmpty() || it.category == category.value) &&
                    (key.isEmpty() || normalize(it.name).contains(key))
        }
    }

    // Bỏ dấu, không phân biệt hoa thường: "doc sach" khớp "Đọc sách"
    private fun normalize(s: String): String {
        val n = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return n.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace('đ', 'd')
    }
}