package com.habittracker.app.ui.badges

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import com.habittracker.app.R
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class BadgesActivity : AppCompatActivity() {

    private val vm: BadgesViewModel by viewModels()

    private lateinit var tvSubtitle: TextView
    private lateinit var tierRow: LinearLayout
    private lateinit var tvDetailTitle: TextView
    private lateinit var progressList: LinearLayout
    private lateinit var tvEarnedEmpty: TextView
    private lateinit var earnedList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_badges)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvSubtitle = findViewById(R.id.tvSubtitle)
        tierRow = findViewById(R.id.tierRow)
        tvDetailTitle = findViewById(R.id.tvDetailTitle)
        progressList = findViewById(R.id.progressList)
        tvEarnedEmpty = findViewById(R.id.tvEarnedEmpty)
        earnedList = findViewById(R.id.earnedList)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.ui.collect { render() } }
                launch { vm.selected.collect { render() } }
                launch {
                    vm.error.collect { msg ->
                        if (msg.isNotEmpty()) {
                            Snackbar.make(findViewById(R.id.root), msg, Snackbar.LENGTH_LONG).show()
                            vm.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun render() {
        val ui = vm.ui.value ?: return
        val sel = vm.selected.value

        tvSubtitle.text = "Đã nhận " + ui.earned.size + " huy hiệu · mốc 7, 14, 30 ngày liên tiếp"

        // ----- 3 bậc huy hiệu -----
        tierRow.removeAllViews()
        for (i in ui.tiers.indices) {
            val t = ui.tiers[i]
            val v = layoutInflater.inflate(R.layout.item_tier, tierRow, false)
            if (i > 0) (v.layoutParams as LinearLayout.LayoutParams).marginStart = dp(8)

            v.setBackgroundResource(if (i == sel) R.drawable.bg_tier_selected else R.drawable.bg_habit_row)
            v.findViewById<TextView>(R.id.tvName).text = t.name + " " + t.goal + " ngày"

            val circle = v.findViewById<View>(R.id.circle)
            val ivBadge = v.findViewById<ImageView>(R.id.ivBadge)
            val tvStatus = v.findViewById<TextView>(R.id.tvStatus)
            if (t.earned > 0) {                              // đã đạt: sáng màu cam
                circle.backgroundTintList = ColorStateList.valueOf(color(R.color.soft_orange))
                ivBadge.setColorFilter(color(R.color.orange))
                tvStatus.text = "Đã nhận ×" + t.earned
            } else {                                         // chưa đạt: xám
                circle.backgroundTintList = ColorStateList.valueOf(color(R.color.divider))
                ivBadge.setColorFilter(color(R.color.muted_light))
                tvStatus.text = "Chưa đạt"
            }
            v.setOnClickListener { vm.select(i) }
            tierRow.addView(v)
        }

        // ----- Tiến độ tới mốc đang chọn -----
        val goal = ui.tiers[sel].goal
        tvDetailTitle.text = "Tiến độ tới mốc $goal ngày (chuỗi dài nhất)"
        progressList.removeAllViews()
        for (row in ui.rows) {
            val v = layoutInflater.inflate(R.layout.item_tier_progress, progressList, false)
            val reached = row.best >= goal
            val shown = minOf(row.best, goal)

            v.findViewById<TextView>(R.id.tvName).text = row.name
            val tvValue = v.findViewById<TextView>(R.id.tvValue)
            tvValue.text = if (reached) "Đã đạt" else "$shown/$goal ngày"
            tvValue.setTextColor(color(if (reached) R.color.teal else R.color.ink))

            val pb = v.findViewById<ProgressBar>(R.id.pb)
            pb.max = goal
            pb.progress = shown
            pb.progressTintList = ColorStateList.valueOf(parseColor(row.color))
            progressList.addView(v)
        }

        // ----- Huy hiệu đã nhận -----
        earnedList.removeAllViews()
        tvEarnedEmpty.visibility = if (ui.earned.isEmpty()) View.VISIBLE else View.GONE
        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        for (b in ui.earned) {
            val v = layoutInflater.inflate(R.layout.item_badge_earned, earnedList, false)
            v.findViewById<TextView>(R.id.tvName).text = b.title
            v.findViewById<TextView>(R.id.tvHabit).text = b.habitName
            v.findViewById<TextView>(R.id.tvDate).text = b.date.format(fmt)
            earnedList.addView(v)
        }

        checkNewBadges(ui)
    }

    // Huy hiệu mới = chưa có trong danh sách đã lưu ở SharedPreferences (A12)
    private fun checkNewBadges(ui: BadgesUi) {
        val prefs = getSharedPreferences("badges", MODE_PRIVATE)
        val now = HashSet<String>()
        for (b in ui.earned) now.add(b.habitId + ":" + b.goal)

        val first = !prefs.contains("seen")                   // lần đầu mở: chỉ ghi nhớ, không báo
        val seen = HashSet(prefs.getStringSet("seen", emptySet()) ?: emptySet())
        val fresh = now.filter { !seen.contains(it) }
        if (!first && fresh.isNotEmpty()) {
            // TODO TV5: NotificationHelper báo "Bạn nhận huy hiệu ..." cho từng phần tử trong `fresh`
        }
        prefs.edit().putStringSet("seen", now).apply()
    }

    private fun color(res: Int): Int = ContextCompat.getColor(this, res)

    private fun parseColor(hex: String): Int {
        return try {
            Color.parseColor(hex)
        } catch (e: IllegalArgumentException) {
            color(R.color.primary)                            // mã màu lạ thì dùng màu chính, không văng app
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}