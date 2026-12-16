package com.habittracker.app.ui.detail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.habittracker.app.R
import com.habittracker.app.data.model.Habit
import com.habittracker.app.ui.addhabit.AddHabitActivity
import com.habittracker.app.ui.focus.FocusTimerActivity
import com.habittracker.app.util.Extras
import com.habittracker.app.util.StreakCalculator
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class HabitDetailActivity : AppCompatActivity() {

    private val vm: HabitDetailViewModel by viewModels()
    private lateinit var calendarAdapter: CalendarDayAdapter

    private lateinit var root: View
    private lateinit var iconBox: View
    private lateinit var ivIcon: ImageView
    private lateinit var tvTitle: TextView
    private lateinit var tvCurrentStreak: TextView
    private lateinit var tvLongestStreak: TextView
    private lateinit var tvTotalDone: TextView
    private lateinit var tvMonthLabel: TextView
    private lateinit var tvMonthSummary: TextView
    private lateinit var btnNextMonth: ImageButton
    private lateinit var tvRate7: TextView
    private lateinit var pbRate7: ProgressBar
    private lateinit var tvStreakExplain: TextView
    private lateinit var progress: ProgressBar

    private var habitId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_habit_detail)

        root = findViewById(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        habitId = intent.getStringExtra(Extras.HABIT_ID).orEmpty()
        if (habitId.isBlank()) {
            Toast.makeText(this, "Thói quen không còn tồn tại", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        iconBox = findViewById(R.id.iconBox)
        ivIcon = findViewById(R.id.ivIcon)
        tvTitle = findViewById(R.id.tvTitle)
        tvCurrentStreak = findViewById(R.id.tvCurrentStreak)
        tvLongestStreak = findViewById(R.id.tvLongestStreak)
        tvTotalDone = findViewById(R.id.tvTotalDone)
        tvMonthLabel = findViewById(R.id.tvMonthLabel)
        tvMonthSummary = findViewById(R.id.tvMonthSummary)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        tvRate7 = findViewById(R.id.tvRate7)
        pbRate7 = findViewById(R.id.pbRate7)
        tvStreakExplain = findViewById(R.id.tvStreakExplain)
        progress = findViewById(R.id.progress)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.btnEdit).setOnClickListener {
            val intent = Intent(this, AddHabitActivity::class.java)
                .putExtra(Extras.HABIT_ID, habitId)
            startActivity(intent)
        }
        findViewById<ImageButton>(R.id.btnPrevMonth).setOnClickListener { vm.prevMonth() }
        btnNextMonth.setOnClickListener { vm.nextMonth() }

        findViewById<Button>(R.id.btnFocusTimer).setOnClickListener {
            val intent = Intent(this, FocusTimerActivity::class.java)
                .putExtra(Extras.HABIT_ID, habitId)
                .putExtra(Extras.HABIT_NAME, vm.habit.value?.name.orEmpty())
            startActivity(intent)
        }
        findViewById<Button>(R.id.btnJournal).setOnClickListener {
            Snackbar.make(root, "Mở mục Nhật ký từ màn hình Hồ sơ để ghi chú cảm xúc", Snackbar.LENGTH_SHORT).show()
        }

        calendarAdapter = CalendarDayAdapter { date, isDone ->
            onCalendarDateClicked(date, isDone)
        }
        val rvCalendar = findViewById<RecyclerView>(R.id.rvCalendar)
        rvCalendar.layoutManager = GridLayoutManager(this, 7)
        rvCalendar.adapter = calendarAdapter
        rvCalendar.itemAnimator = null

        vm.start(habitId)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.habit.collect { render() } }
                launch { vm.doneDates.collect { render() } }
                launch { vm.month.collect { render() } }
                launch {
                    vm.loading.collect { loading ->
                        progress.visibility = if (loading) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    vm.notFound.collect { missing ->
                        if (missing) {
                            Toast.makeText(this@HabitDetailActivity, "Thói quen không còn tồn tại", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }
                launch {
                    vm.message.collect { msg ->
                        if (msg.isNotEmpty()) {
                            Snackbar.make(root, msg, Snackbar.LENGTH_LONG).show()
                            vm.clearMessage()
                        }
                    }
                }
            }
        }
    }

    private fun render() {
        val habit = vm.habit.value ?: return
        val done = vm.doneDates.value
        val ym = vm.month.value
        val today = LocalDate.now()

        // Header
        tvTitle.text = habit.name
        ivIcon.setImageResource(iconRes(habit.icon))
        val color = try {
            Color.parseColor(habit.color)
        } catch (_: IllegalArgumentException) {
            ContextCompat.getColor(this, R.color.primary)
        }
        ivIcon.imageTintList = ColorStateList.valueOf(color)
        iconBox.backgroundTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 38))

        // 3 stat cards
        val current = StreakCalculator.current(done, habit.repeatDays, today)
        val longest = StreakCalculator.longest(done, habit.repeatDays, today)
        tvCurrentStreak.text = "$current ngày"
        tvLongestStreak.text = "$longest ngày"
        tvTotalDone.text = "${done.size} ngày"

        // Calendar
        renderCalendar(habit, done, ym, today)

        // 7-day summary
        val (did7, need7) = StreakCalculator.rate(done, habit.repeatDays, 7, today)
        val pct = if (need7 == 0) 0.0 else (did7 * 100.0 / need7)
        val pctText = String.format(Locale("vi", "VN"), "%.1f%%", pct)
        tvRate7.text = "$did7/$need7 · $pctText"
        pbRate7.progress = pct.toInt().coerceIn(0, 100)

        tvStreakExplain.text = buildExplainText(done, habit.repeatDays, current, today)
    }

    private fun renderCalendar(habit: Habit, done: Set<LocalDate>, ym: YearMonth, today: LocalDate) {
        tvMonthLabel.text = "Tháng ${ym.monthValue}/${ym.year}"
        val isCurrentMonth = !ym.isBefore(YearMonth.now())
        btnNextMonth.isEnabled = !isCurrentMonth
        btnNextMonth.alpha = if (isCurrentMonth) 0.35f else 1f

        val firstDay = ym.atDay(1)
        val leadEmpty = firstDay.dayOfWeek.value - 1
        val cells = mutableListOf<CalendarCell>()
        for (i in 0 until leadEmpty) {
            cells.add(CalendarCell(null, DayStatus.EMPTY, false))
        }

        var monthDoneCount = 0
        var monthDuePastCount = 0
        val daysInMonth = ym.lengthOfMonth()
        for (day in 1..daysInMonth) {
            val d = ym.atDay(day)
            val isToday = d == today
            val isFuture = d.isAfter(today)
            val isDue = habit.repeatDays.contains(d.dayOfWeek.value)
            val isDone = done.contains(d)

            if (!isFuture && isDue) {
                monthDuePastCount++
                if (isDone) monthDoneCount++
            }

            val status = when {
                isFuture -> DayStatus.REST_OR_FUTURE
                isDone -> DayStatus.DONE
                isDue -> DayStatus.MISSED
                else -> DayStatus.REST_OR_FUTURE
            }
            cells.add(CalendarCell(d, status, isToday))
        }

        tvMonthSummary.text = "Hoàn thành $monthDoneCount/$monthDuePastCount ngày"
        calendarAdapter.submit(cells)
    }

    private fun onCalendarDateClicked(date: LocalDate, currentlyDone: Boolean) {
        val today = LocalDate.now()
        if (date.isAfter(today)) {
            Snackbar.make(root, "Không thể đánh dấu ngày tương lai", Snackbar.LENGTH_SHORT).show()
            return
        }
        val label = date.format(DateTimeFormatter.ofPattern("dd/MM"))
        val title = if (currentlyDone) "Bỏ đánh dấu ngày $label?" else "Đánh dấu đã làm ngày $label?"
        val btnText = if (currentlyDone) "Bỏ đánh dấu" else "Đánh dấu"

        AlertDialog.Builder(this)
            .setTitle(title)
            .setNegativeButton("Hủy", null)
            .setPositiveButton(btnText) { _, _ ->
                vm.setDateDone(date, !currentlyDone)
            }
            .show()
    }

    private fun buildExplainText(
        done: Set<LocalDate>,
        repeatDays: List<Int>,
        current: Int,
        today: LocalDate
    ): String {
        if (done.isEmpty()) {
            return "Chưa có lịch sử hoàn thành. Hãy bắt đầu ngày đầu tiên nhé!"
        }
        if (current == 0) {
            return "Chưa có chuỗi hiện tại. Hoàn thành hôm nay để bắt đầu chuỗi mới nhé!"
        }
        // Tìm ngày đầu tiên của chuỗi hiện tại
        var d = today
        if (repeatDays.contains(d.dayOfWeek.value) && !done.contains(d)) {
            d = d.minusDays(1)
        }
        var streakStart = d
        var counted = 0
        for (i in 0 until 366) {
            if (repeatDays.contains(d.dayOfWeek.value)) {
                if (done.contains(d)) {
                    streakStart = d
                    counted++
                    if (counted >= current) break
                } else {
                    break
                }
            }
            d = d.minusDays(1)
        }
        val startStr = streakStart.format(DateTimeFormatter.ofPattern("dd/MM"))
        return "Chuỗi hiện tại $current ngày liên tiếp tính từ $startStr. Ngày không có lịch lặp không làm đứt chuỗi."
    }

    private fun iconRes(name: String): Int = when (name) {
        "book" -> R.drawable.ic_book
        "globe" -> R.drawable.ic_globe
        "dumbbell" -> R.drawable.ic_dumbbell
        "moon" -> R.drawable.ic_moon
        "water" -> R.drawable.ic_water
        "pencil" -> R.drawable.ic_pencil
        "music" -> R.drawable.ic_music
        "heart" -> R.drawable.ic_heart
        "sun" -> R.drawable.ic_sun
        "code" -> R.drawable.ic_code
        else -> R.drawable.ic_book
    }
}
