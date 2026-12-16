package com.habittracker.app.data

data class JournalEntry(
    var id: String = "",
    var mood: Int = 0,
    var moodLabel: String = "",
    var dateText: String = "",
    var habitName: String = "",
    var text: String = "",
    var imageFile: String? = null,
    var createdAt: Long = 0L
)