package com.habittracker.app.ui.badges

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.model.Habit
import com.habittracker.app.util.StreakCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class TierInfo(val goal: Int, val name: String, val earned: Int)
class ProgressRow(val name: String, val color: String, val best: Int)
class EarnedBadge(val habitId: String, val goal: Int, val title: String, val habitName: String, val date: LocalDate)

class BadgeHabit(
    val id: String,
    val name: String,
    val color: String,
    val repeatDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7)
)
class BadgesUi(val tiers: List<TierInfo>, val rows: List<ProgressRow>, val earned: List<EarnedBadge>)

class BadgesViewModel : ViewModel() {

    private val goals = listOf(7, 14, 30)
    private val tierNames = listOf("Kiên trì", "Bền bỉ", "Thói quen vàng")

    private val _ui = MutableStateFlow<BadgesUi?>(null)
    val ui: StateFlow<BadgesUi?> = _ui.asStateFlow()

    private val _selected = MutableStateFlow(0)             // bậc đang chọn (0, 1, 2)
    val selected: StateFlow<Int> = _selected.asStateFlow()

    init {
        build(fakeData())
    }

    fun select(index: Int) {
        _selected.value = index
    }

    // TODO khi TV1 push HabitRepository + LogRepository: lấy danh sách thói quen và lịch sử thật thay cho fakeData()
    private fun fakeData(): List<Pair<Habit, Set<LocalDate>>> {
        val t = LocalDate.now()
        fun run(from: Int, len: Int) = (from until from + len).map { t.minusDays(it.toLong()) }.toSet()
        return listOf(
            Habit(id = "book", name = "Đọc sách 20 phút", color = "#15803D") to run(30, 12),
            Habit(id = "eng", name = "Học tiếng Anh 30 phút", color = "#0E7C6B") to run(10, 12),
            Habit(id = "gym", name = "Tập thể dục", color = "#C2410C") to run(2, 4),
            Habit(id = "sleep", name = "Ngủ trước 23:00", color = "#6D3FC8") to run(1, 6)
        )
    }

    private fun build(data: List<Pair<Habit, Set<LocalDate>>>) {
        val today = LocalDate.now()
        val rows = mutableListOf<ProgressRow>()
        val earned = mutableListOf<EarnedBadge>()

        for ((habit, done) in data) {
            val best = StreakCalculator.longest(done, habit.repeatDays, today)
            rows.add(ProgressRow(habit.name, habit.color, best))
            for (i in goals.indices) {
                if (best >= goals[i]) {
                    val date = StreakCalculator.reachedDate(done, habit.repeatDays, goals[i], today) ?: continue
                    earned.add(EarnedBadge(habit.id, goals[i], tierNames[i] + " " + goals[i] + " ngày", habit.name, date))
                }
            }
        }
        earned.sortByDescending { it.date }                   // mới nhất lên đầu

        val tiers = goals.indices.map { i ->
            TierInfo(goals[i], tierNames[i], earned.count { it.goal == goals[i] })
        }
        _ui.value = BadgesUi(tiers, rows, earned)
    }
}