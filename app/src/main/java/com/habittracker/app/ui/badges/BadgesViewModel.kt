package com.habittracker.app.ui.badges

import androidx.lifecycle.ViewModel
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.data.repository.LogRepository
import com.habittracker.app.util.StreakCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class TierInfo(val goal: Int, val name: String, val earned: Int)
class ProgressRow(val name: String, val color: String, val best: Int)
class EarnedBadge(val habitId: String, val goal: Int, val title: String, val habitName: String, val date: LocalDate)
class BadgesUi(val tiers: List<TierInfo>, val rows: List<ProgressRow>, val earned: List<EarnedBadge>)

class BadgesViewModel : ViewModel() {

    private val habitRepo = HabitRepository()
    private val logRepo = LogRepository()

    private val goals = listOf(7, 14, 30)
    private val tierNames = listOf("Kiên trì", "Bền bỉ", "Thói quen thép")

    private var latestHabits: List<Habit> = emptyList()
    private var latestLogs: Map<String, Set<LocalDate>> = emptyMap()

    private val _ui = MutableStateFlow<BadgesUi?>(null)
    val ui: StateFlow<BadgesUi?> = _ui.asStateFlow()

    private val _selected = MutableStateFlow(0)             // bậc đang chọn (0, 1, 2)
    val selected: StateFlow<Int> = _selected.asStateFlow()

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    private val habitsListener: ValueEventListener = habitRepo.listenHabits(
        onChange = { habits ->
            latestHabits = habits
            rebuild()
        },
        onError = { msg -> _error.value = msg }
    )

    private val logsListener: ValueEventListener = logRepo.listenAllLogs(
        onChange = { rawMap ->
            val parsed = mutableMapOf<String, Set<LocalDate>>()
            for ((habitId, dateKeys) in rawMap) {
                val dates = mutableSetOf<LocalDate>()
                for (key in dateKeys) {
                    try {
                        dates.add(LocalDate.parse(key))
                    } catch (_: Exception) {
                        // bỏ qua ngày sai định dạng
                    }
                }
                parsed[habitId] = dates
            }
            latestLogs = parsed
            rebuild()
        },
        onError = { msg -> _error.value = msg }
    )

    fun select(index: Int) {
        _selected.value = index
    }

    fun clearError() {
        _error.value = ""
    }

    private fun rebuild() {
        val today = LocalDate.now()
        val rows = mutableListOf<ProgressRow>()
        val earned = mutableListOf<EarnedBadge>()

        for (habit in latestHabits) {
            val done = latestLogs[habit.id].orEmpty()
            val best = StreakCalculator.longest(done, habit.repeatDays, today)
            rows.add(ProgressRow(habit.name, habit.color, best))
            for (i in goals.indices) {
                if (best >= goals[i]) {
                    val date = StreakCalculator.reachedDate(done, habit.repeatDays, goals[i], today) ?: continue
                    earned.add(
                        EarnedBadge(
                            habitId = habit.id,
                            goal = goals[i],
                            title = "${tierNames[i]} ${goals[i]} ngày",
                            habitName = habit.name,
                            date = date
                        )
                    )
                }
            }
        }
        earned.sortByDescending { it.date }                   // mới nhất lên đầu

        val tiers = goals.indices.map { i ->
            TierInfo(goals[i], tierNames[i], earned.count { it.goal == goals[i] })
        }
        _ui.value = BadgesUi(tiers, rows, earned)
    }

    override fun onCleared() {
        habitRepo.stopListen(habitsListener)
        logRepo.stopListen(logsListener)
    }
}
