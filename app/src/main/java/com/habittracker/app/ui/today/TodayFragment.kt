package com.habittracker.app.ui.today

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.MainActivity
import com.habittracker.app.R
import com.habittracker.app.ui.addhabit.AddHabitActivity
import com.habittracker.app.ui.notifications.NotificationsActivity
import com.habittracker.app.util.Extras
import kotlinx.coroutines.launch
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TodayFragment : Fragment(R.layout.fragment_today) {

    private val vm: TodayViewModel by viewModels()

    private lateinit var tvDayLabel: TextView
    private lateinit var tvAvatar: TextView
    private lateinit var ivAvatar: ImageView
    private lateinit var bellDot: View
    private lateinit var daysRow: LinearLayout
    private lateinit var tvDone: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvCheer: TextView
    private lateinit var tvPercent: TextView
    private lateinit var segments: LinearLayout
    private lateinit var rvHabits: RecyclerView
    private lateinit var emptyState: View
    private lateinit var progress: View
    private lateinit var adapter: TodayHabitAdapter
    private var shownDate: LocalDate? = null

    private val shortDays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    private val fullDays = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvDayLabel = view.findViewById(R.id.tvDayLabel)
        daysRow = view.findViewById(R.id.daysRow)
        tvDone = view.findViewById(R.id.tvDone)
        tvTotal = view.findViewById(R.id.tvTotal)
        tvCheer = view.findViewById(R.id.tvCheer)
        tvPercent = view.findViewById(R.id.tvPercent)
        segments = view.findViewById(R.id.segments)
        rvHabits = view.findViewById(R.id.rvHabits)
        emptyState = view.findViewById(R.id.emptyState)
        progress = view.findViewById(R.id.progress)

        adapter = TodayHabitAdapter(
            onToggle = { item -> vm.toggleDone(item.habit.id, item.done) },
            onOpen = { item -> openEditHabit(item.habit.id) }
        )
        rvHabits.layoutManager = LinearLayoutManager(requireContext())
        rvHabits.adapter = adapter
        rvHabits.itemAnimator = null

        view.findViewById<View>(R.id.tvManage).setOnClickListener {
            (requireActivity() as MainActivity).openTab(1)
        }
        tvAvatar = view.findViewById(R.id.tvAvatar)
        ivAvatar = view.findViewById(R.id.ivAvatar)
        bellDot = view.findViewById(R.id.bellDot)
        updateAvatarInitials()
        updateBellDot()
        view.findViewById<View>(R.id.avatarBox).setOnClickListener {
            (requireActivity() as MainActivity).openTab(4)
        }
        view.findViewById<View>(R.id.btnBell).setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        view.findViewById<View>(R.id.fabAdd).setOnClickListener { openAddHabit() }
        view.findViewById<View>(R.id.btnEmptyAdd).setOnClickListener { openAddHabit() }

        // Giống slide A05.a: nghe StateFlow trong ViewModel
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.items.collect { items -> showData(items) } }
                launch {
                    vm.loading.collect { isLoading ->
                        progress.visibility = if (isLoading) View.VISIBLE else View.GONE
                        showData(vm.items.value)
                    }
                }
                launch {
                    vm.error.collect { message ->
                        if (message.isNotEmpty()) {
                            showToast(message)
                            vm.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun showData(items: List<TodayItem>) {
        val date = vm.selected
        val prefix = if (date == vm.today) "Hôm nay" else "Đang xem"
        val dateText = date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        tvDayLabel.text = "$prefix · ${fullDays[date.dayOfWeek.value - 1]}, $dateText"

        // Chỉ vẽ lại 7 ô ngày khi đổi ngày đang chọn để đỡ giật khi tick
        if (shownDate != date) {
            shownDate = date
            showWeek()
        }

        var doneCount = 0
        for (item in items) {
            if (item.done) doneCount++
        }
        val total = items.size
        val percent = if (total == 0) 0 else doneCount * 100 / total

        tvDone.text = doneCount.toString()
        tvTotal.text = "/$total"
        tvPercent.text = "$percent%"
        tvCheer.text = when {
            total == 0 -> "Hôm nay chưa có thói quen nào"
            doneCount == total -> "Xong hết rồi, giữ lửa nhé!"
            doneCount == 0 -> "Bắt đầu việc đầu tiên nào"
            else -> "Còn ${total - doneCount} việc nữa thôi"
        }
        showSegments(items)

        adapter.setItems(items)
        if (vm.loading.value) {
            rvHabits.visibility = View.GONE
            emptyState.visibility = View.GONE
        } else if (items.isEmpty()) {
            rvHabits.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            rvHabits.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    // Vẽ 7 ô ngày từ Thứ 2 đến Chủ nhật của tuần đang xem
    private fun showWeek() {
        daysRow.removeAllViews()
        val monday = vm.selected.with(DayOfWeek.MONDAY)
        for (i in 0 until 7) {
            val date = monday.plusDays(i.toLong())
            val cell = layoutInflater.inflate(R.layout.item_day, daysRow, false)
            val params = cell.layoutParams as LinearLayout.LayoutParams
            if (i > 0) params.marginStart = dpToPx(6)

            val tvWeekday = cell.findViewById<TextView>(R.id.tvWeekday)
            val tvDayNum = cell.findViewById<TextView>(R.id.tvDayNum)
            tvWeekday.text = shortDays[i]
            tvDayNum.text = date.dayOfMonth.toString()

            val color = if (date == vm.selected) {
                cell.setBackgroundResource(R.drawable.bg_day_selected)
                R.color.white
            } else if (date.isAfter(vm.today)) {
                R.color.muted_light
            } else {
                R.color.ink
            }
            tvWeekday.setTextColor(ContextCompat.getColor(requireContext(), color))
            tvDayNum.setTextColor(ContextCompat.getColor(requireContext(), color))

            cell.setOnClickListener {
                vm.selectDay(date)
                // Vẽ lại ngay, vì nếu danh sách 2 ngày giống nhau StateFlow sẽ không phát lại
                showData(vm.items.value)
            }
            daysRow.addView(cell)
        }
    }

    // Mỗi thói quen là một đoạn trên thanh tiến độ
    private fun showSegments(items: List<TodayItem>) {
        segments.removeAllViews()
        for (i in items.indices) {
            val seg = View(requireContext())
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            if (i > 0) params.marginStart = dpToPx(6)
            seg.layoutParams = params
            if (items[i].done) {
                seg.setBackgroundResource(R.drawable.bg_progress_seg_done)
            } else {
                seg.setBackgroundResource(R.drawable.bg_progress_seg)
            }
            segments.addView(seg)
        }
    }

    private fun openAddHabit() {
        startActivity(Intent(requireContext(), AddHabitActivity::class.java))
    }

    private fun openEditHabit(id: String) {
        val intent = Intent(requireContext(), AddHabitActivity::class.java)
        intent.putExtra(Extras.HABIT_ID, id)
        startActivity(intent)
    }

    private fun showToast(text: String) {
        Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        updateAvatarInitials()
        updateBellDot()
    }

    // Ẩn chấm đỏ trên nút chuông khi người dùng đã bấm Đọc hết trong hôm nay
    private fun updateBellDot() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val prefs = requireContext().getSharedPreferences("notif_prefs", android.content.Context.MODE_PRIVATE)
        val todayKey = LocalDate.now().toString()
        val lastDay = prefs.getString("last_day_$uid", "")
        val hasUnread = if (lastDay == todayKey) {
            prefs.getBoolean("has_unread_$uid", true)
        } else {
            true
        }
        bellDot.visibility = if (hasUnread) View.VISIBLE else View.GONE
    }

    // Đồng bộ ảnh đại diện avatar_<uid>.jpg (hoặc 2 chữ cái đầu) khớp với Tab Tôi
    private fun updateAvatarInitials() {
        val user = FirebaseAuth.getInstance().currentUser
        val name = user?.displayName?.trim().takeIf { !it.isNullOrEmpty() }
            ?: user?.email?.substringBefore("@")?.trim()
            ?: ""
        val words = name.split(" ").filter { it.isNotEmpty() }
        tvAvatar.text = when {
            words.isEmpty() -> "U"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words.first().first()}${words.last().first()}".uppercase()
        }

        val uid = user?.uid ?: "guest"
        val avatarFile = File(requireContext().filesDir, "avatar_$uid.jpg")
        val bmp = if (avatarFile.exists() && avatarFile.length() > 0L) {
            BitmapFactory.decodeFile(avatarFile.absolutePath)
        } else null
        if (bmp != null) {
            ivAvatar.setImageBitmap(bmp)
            ivAvatar.clipToOutline = true
            ivAvatar.visibility = View.VISIBLE
            tvAvatar.visibility = View.GONE
        } else {
            ivAvatar.visibility = View.GONE
            tvAvatar.visibility = View.VISIBLE
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
