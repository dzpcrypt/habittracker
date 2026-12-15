package com.habittracker.app.ui.addhabit

import androidx.lifecycle.ViewModel

class AddHabitViewModel : ViewModel() {
    // Lựa chọn trên màn hình, giữ trong ViewModel để xoay màn hình không bị mất
    var iconIndex = 0
    var colorIndex = 0
    var remind = true
    var time = "20:00"
}
