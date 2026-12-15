package com.habittracker.app.ui

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.R
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.data.repository.LogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StatsFragment : Fragment(R.layout.fragment_stats) {

    private val habitRepository = HabitRepository()
    private val logRepository = LogRepository()
    private var habitsListener: ValueEventListener? = null

    private var cachedHabits: List<Habit> = emptyList()
    private var cachedLogs: Map<String, Set<String>> = emptyMap()
    private var logsLoaded = false
    private var selectedHabitId: String? = null

    private val adapter = HabitStatAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val spinner = view.findViewById<Spinner>(R.id.spinnerHabit)
        val progressLoading = view.findViewById<ProgressBar>(R.id.progressLoading)
        val tvEmptyOrError = view.findViewById<TextView>(R.id.tvEmptyOrError)
        val tvToday = view.findViewById<TextView>(R.id.tvToday)
        val tvWeeklyRate = view.findViewById<TextView>(R.id.tvWeeklyRate)
        val tvDoneDays = view.findViewById<TextView>(R.id.tvDoneDays)
        val tvDateRange = view.findViewById<TextView>(R.id.tvDateRange)
        val barsContainer = view.findViewById<LinearLayout>(R.id.layoutBarsContainer)
        val rvHabitStats = view.findViewById<RecyclerView>(R.id.rvHabitStats)

        rvHabitStats.layoutManager = LinearLayoutManager(requireContext())
        rvHabitStats.adapter = adapter

        progressLoading.visibility = View.VISIBLE
        tvEmptyOrError.visibility = View.GONE

        logRepository.getAllLogs { logsMap ->
            if (!isAdded) return@getAllLogs
            progressLoading.visibility = View.GONE
            if (logsMap == null) {
                tvEmptyOrError.text = "Không tải được lịch sử (kiểm tra mạng)"
                tvEmptyOrError.visibility = View.VISIBLE
                return@getAllLogs
            }
            cachedLogs = logsMap
            logsLoaded = true
            recomputeAsync(tvToday, tvWeeklyRate, tvDoneDays, tvDateRange, barsContainer, tvEmptyOrError)
        }

        habitsListener = habitRepository.listenHabits(
            onChange = { habits ->
                if (!isAdded) return@listenHabits
                cachedHabits = habits
                setupSpinner(spinner, habits)
                if (logsLoaded) {
                    recomputeAsync(tvToday, tvWeeklyRate, tvDoneDays, tvDateRange, barsContainer, tvEmptyOrError)
                }
            },
            onError = { msg ->
                if (!isAdded) return@listenHabits
                tvEmptyOrError.text = msg.ifBlank { "Không tải được thói quen" }
                tvEmptyOrError.visibility = View.VISIBLE
            }
        )

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                selectedHabitId = if (pos == 0) null else cachedHabits.getOrNull(pos - 1)?.id
                if (logsLoaded) {
                    recomputeAsync(tvToday, tvWeeklyRate, tvDoneDays, tvDateRange, barsContainer, tvEmptyOrError)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    override fun onDestroyView() {
        habitsListener?.let { habitRepository.stopListen(it) }
        habitsListener = null
        super.onDestroyView()
    }

    private fun setupSpinner(spinner: Spinner, habits: List<Habit>) {
        val labels = mutableListOf("Tất cả thói quen")
        labels.addAll(habits.map { it.name })
        val currentIndex = selectedHabitId?.let { id ->
            val idx = habits.indexOfFirst { it.id == id }
            if (idx >= 0) idx + 1 else 0
        } ?: 0

        spinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels)
        spinner.setSelection(currentIndex, false)
    }

    private fun recomputeAsync(
        tvToday: TextView,
        tvWeeklyRate: TextView,
        tvDoneDays: TextView,
        tvDateRange: TextView,
        barsContainer: LinearLayout,
        tvEmptyOrError: TextView
    ) {
        val habitsSnapshot = cachedHabits
        val logsSnapshot = cachedLogs
        val filterId = selectedHabitId

        if (habitsSnapshot.isEmpty()) {
            tvEmptyOrError.text = "Chưa có dữ liệu tuần này"
            tvEmptyOrError.visibility = View.VISIBLE
            adapter.submitList(emptyList())
            barsContainer.removeAllViews()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val stats = withContext(Dispatchers.Default) {
                calculateStats(habitsSnapshot, logsSnapshot, filterId)
            }
            if (!isAdded) return@launch
            tvEmptyOrError.visibility = if (stats.isEmptyData) View.VISIBLE else View.GONE
            tvEmptyOrError.text = "Chưa có dữ liệu tuần này"
            tvToday.text = stats.todayText
            tvWeeklyRate.text = stats.weeklyRateText
            tvDoneDays.text = stats.doneDaysText
            tvDateRange.text = stats.dateRangeText
            render7DayBars(barsContainer, stats.percents, stats.dayLabels)
            adapter.submitList(stats.habitRows)
        }
    }

    private fun render7DayBars(
        container: LinearLayout,
        percents: IntArray,
        labels: List<String>
    ) {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val maxPx = (140 * density).toInt()
        val primaryRes = resources.getIdentifier("primary", "color", requireContext().packageName)
        val inkRes = resources.getIdentifier("ink", "color", requireContext().packageName)
        val primary = if (primaryRes != 0) ContextCompat.getColor(requireContext(), primaryRes) else Color.parseColor("#16A34A")
        val ink = if (inkRes != 0) ContextCompat.getColor(requireContext(), inkRes) else Color.parseColor("#111814")

        for (i in 0 until 7) {
            val col = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }

            val tvPct = TextView(requireContext()).apply {
                text = "${percents[i]}%"
                textSize = 11f
            }

            val pct = percents[i].coerceIn(0, 100)
            val bar = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams((24 * density).toInt(), (maxPx * pct / 100).coerceAtLeast(4)).apply {
                    topMargin = (4 * density).toInt()
                }
                setBackgroundColor(if (i == 6) primary else ink)
            }

            val tvDay = TextView(requireContext()).apply {
                text = labels[i]
                textSize = 12f
                setPadding(0, (6 * density).toInt(), 0, 0)
            }

            col.addView(tvPct)
            col.addView(bar)
            col.addView(tvDay)
            container.addView(col)
        }
    }

    private fun calculateStats(
        habits: List<Habit>,
        logs: Map<String, Set<String>>,
        filterHabitId: String?
    ): StatsUiModel {
        val sdfKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sdfShort = SimpleDateFormat("dd/MM", Locale.US)

        val days = (6 downTo 0).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
        }
        val dayKeys = days.map { sdfKey.format(it.time) }
        val dayLabels = days.map { cal ->
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "T2"
                Calendar.TUESDAY -> "T3"
                Calendar.WEDNESDAY -> "T4"
                Calendar.THURSDAY -> "T5"
                Calendar.FRIDAY -> "T6"
                Calendar.SATURDAY -> "T7"
                else -> "CN"
            }
        }
        val todayKey = dayKeys.last()

        val filteredHabits = if (filterHabitId == null) habits else habits.filter { it.id == filterHabitId }
        val targetHabits = if (filteredHabits.isEmpty()) habits else filteredHabits

        var todayDone = 0
        val todayTotal = targetHabits.size
        var totalDoneDays = 0
        val totalSlots = targetHabits.size * 7

        val percents = IntArray(7) { i ->
            val key = dayKeys[i]
            val doneOnDay = targetHabits.count { h -> logs[h.id]?.contains(key) == true }
            if (key == todayKey) todayDone = doneOnDay
            if (targetHabits.isEmpty()) 0 else (doneOnDay * 100) / targetHabits.size
        }

        val habitRows = habits.map { h ->
            val habitDates = logs[h.id].orEmpty()
            val doneIn7 = dayKeys.count { habitDates.contains(it) }
            if (filterHabitId == null || filterHabitId == h.id) {
                totalDoneDays += doneIn7
            }
            val rate = (doneIn7 * 100) / 7
            HabitStatAdapter.Item(name = h.name, doneDays = doneIn7, ratePercent = rate)
        }

        val overallRate = if (totalSlots == 0) 0 else (totalDoneDays * 100) / totalSlots
        val rangeText = "${sdfShort.format(days.first().time)} – ${sdfShort.format(days.last().time)}"

        val rowsToShow = if (filterHabitId == null) {
            habitRows
        } else {
            val selectedName = habits.firstOrNull { it.id == filterHabitId }?.name
            habitRows.filter { it.name == selectedName }
        }

        return StatsUiModel(
            todayText = "$todayDone/$todayTotal",
            weeklyRateText = "$overallRate%",
            doneDaysText = "$totalDoneDays/$totalSlots",
            dateRangeText = rangeText,
            percents = percents,
            dayLabels = dayLabels,
            habitRows = rowsToShow,
            isEmptyData = totalDoneDays == 0
        )
    }

    data class StatsUiModel(
        val todayText: String,
        val weeklyRateText: String,
        val doneDaysText: String,
        val dateRangeText: String,
        val percents: IntArray,
        val dayLabels: List<String>,
        val habitRows: List<HabitStatAdapter.Item>,
        val isEmptyData: Boolean
    )
}