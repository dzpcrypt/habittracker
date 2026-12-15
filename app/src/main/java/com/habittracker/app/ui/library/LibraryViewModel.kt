package com.habittracker.app.ui.library

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.LibraryItem
import com.habittracker.app.data.remote.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class LibraryViewModel : ViewModel() {
    private val repo = LibraryRepository()

    private val _items = MutableStateFlow<List<LibraryItem>>(emptyList())
    val items: StateFlow<List<LibraryItem>> = _items

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun load() {
        _loading.value = true
        _error.value = null
        repo.load { data, err ->
            _loading.value = false
            if (data != null) _items.value = data else _error.value = err
        }
    }
}