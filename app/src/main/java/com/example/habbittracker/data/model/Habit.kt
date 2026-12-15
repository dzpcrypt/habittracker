package com.example.habbittracker.data.model

// Đúng hợp đồng C5: mọi trường có giá trị mặc định và dùng var để Firebase đọc được sau này.
data class Habit(
    var id: String = "",
    var name: String = "",
    var description: String = "",
    var icon: String = "book",          // book, globe, dumbbell, moon, water, run, music, heart
    var color: String = "#15803D",
    var repeatDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),  // 1 = Thứ 2 ... 7 = Chủ nhật (DayOfWeek.value)
    var reminderTime: String = "",
    var createdAt: Long = 0
)
