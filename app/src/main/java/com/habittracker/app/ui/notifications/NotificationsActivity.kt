package com.habittracker.app.ui.notifications

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.R
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.data.repository.LogRepository
import java.time.LocalDate

class NotificationsActivity : AppCompatActivity() {

    private class NotifItem(
        val id: String,
        val text: String,
        val time: String,
        val iconRes: Int,
        val bgHex: String,
        val tintHex: String,
        var unread: Boolean
    )

    private val habitRepo = HabitRepository()
    private val logRepo = LogRepository()
    private var habitsListener: ValueEventListener? = null
    private var logsListener: ValueEventListener? = null

    private var latestHabits: List<Habit> = emptyList()
    private var latestLogs: Map<String, Set<String>> = emptyMap()
    private var hasLoadedHabits = false
    private val readIds = mutableSetOf<String>()
    private var allReadToday = false
    private var currentItems: List<NotifItem> = emptyList()

    private lateinit var tvUnreadCount: TextView
    private lateinit var listToday: LinearLayout

    private fun currentUid(): String = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"

    private fun notifPrefs() = getSharedPreferences("notif_prefs", Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_notifications)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.notifRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvUnreadCount = findViewById(R.id.tvUnreadCount)
        listToday = findViewById(R.id.listToday)

        loadSavedReadState()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnReadAll).setOnClickListener {
            for (item in currentItems) readIds.add(item.id)
            allReadToday = true
            saveReadState(forceAllRead = true)
            renderAll()
        }

        habitsListener = habitRepo.listenHabits(
            onChange = { habits ->
                latestHabits = habits
                hasLoadedHabits = true
                rebuildRealNotifications()
            },
            onError = {}
        )
        logsListener = logRepo.listenAllLogs(
            onChange = { logs ->
                latestLogs = logs
                if (hasLoadedHabits) {
                    rebuildRealNotifications()
                }
            },
            onError = {}
        )
    }

    private fun loadSavedReadState() {
        val uid = currentUid()
        val todayKey = LocalDate.now().toString()
        val prefs = notifPrefs()
        val lastDay = prefs.getString("last_day_$uid", "")
        if (lastDay == todayKey) {
            val saved = prefs.getStringSet("read_ids_$uid", emptySet()) ?: emptySet()
            readIds.addAll(saved)
            allReadToday = !prefs.getBoolean("has_unread_$uid", true)
        } else {
            readIds.clear()
            allReadToday = false
        }
    }

    private fun saveReadState(forceAllRead: Boolean = false) {
        val uid = currentUid()
        val todayKey = LocalDate.now().toString()
        val unreadCount = if (forceAllRead || allReadToday) 0 else currentItems.count { it.id !in readIds }
        notifPrefs().edit()
            .putString("last_day_$uid", todayKey)
            .putStringSet("read_ids_$uid", HashSet(readIds))
            .putBoolean("has_unread_$uid", unreadCount > 0)
            .apply()
    }

    override fun onDestroy() {
        habitsListener?.let { habitRepo.stopListen(it) }
        logsListener?.let { logRepo.stopListen(it) }
        super.onDestroy()
    }

    // Chỉ tạo 1–2 thông báo thật dựa trên thói quen và tiến độ hôm nay trên Firebase
    private fun rebuildRealNotifications() {
        val todayKey = LocalDate.now().toString()
        val todayDow = LocalDate.now().dayOfWeek.value
        val todayHabits = latestHabits.filter { it.repeatDays.isEmpty() || todayDow in it.repeatDays }
        val doneHabits = todayHabits.filter { latestLogs[it.id]?.contains(todayKey) == true }
        val undoneHabits = todayHabits.filter { latestLogs[it.id]?.contains(todayKey) != true }

        val list = mutableListOf<NotifItem>()
        if (todayHabits.isEmpty()) {
            list.add(
                NotifItem(
                    id = "welcome_$todayKey",
                    text = "Chưa có thói quen nào hôm nay. Hãy thêm thói quen đầu tiên nhé!",
                    time = "Hôm nay",
                    iconRes = R.drawable.ic_bell,
                    bgHex = "#E7F6EC",
                    tintHex = "#15803D",
                    unread = !allReadToday && "welcome_$todayKey" !in readIds
                )
            )
        } else {
            val firstUndone = undoneHabits.firstOrNull()
            if (firstUndone != null) {
                val timeLabel = firstUndone.reminderTime.ifBlank { "Hôm nay" }
                val id = "remind_${firstUndone.id}_$todayKey"
                list.add(
                    NotifItem(
                        id = id,
                        text = "Đến giờ làm ${firstUndone.name} rồi!",
                        time = timeLabel,
                        iconRes = R.drawable.ic_bell,
                        bgHex = "#E7F6EC",
                        tintHex = "#15803D",
                        unread = !allReadToday && id !in readIds
                    )
                )
            }
            val progressText = if (doneHabits.size == todayHabits.size) {
                "Tuyệt vời! Hôm nay bạn đã hoàn thành hết ${todayHabits.size}/${todayHabits.size} thói quen."
            } else {
                "Tiến độ hôm nay: bạn đã xong ${doneHabits.size}/${todayHabits.size} thói quen. Cố lên nhé!"
            }
            val progressId = "progress_$todayKey"
            list.add(
                NotifItem(
                    id = progressId,
                    text = progressText,
                    time = "Hôm nay",
                    iconRes = R.drawable.ic_chart,
                    bgHex = "#FFF0E5",
                    tintHex = "#C2410C",
                    unread = !allReadToday && progressId !in readIds
                )
            )
        }

        currentItems = list
        saveReadState()
        renderAll()
    }

    private fun renderAll() {
        for (item in currentItems) {
            item.unread = !allReadToday && item.id !in readIds
        }
        val unreadCount = currentItems.count { it.unread }
        tvUnreadCount.text = if (unreadCount > 0) "$unreadCount thông báo chưa đọc" else "Tất cả đã đọc"

        listToday.removeAllViews()
        for (item in currentItems) {
            listToday.addView(buildCard(item))
        }
    }

    private fun buildCard(item: NotifItem): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setBackgroundResource(R.drawable.bg_card)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            layoutParams = lp
        }

        val iconBox = ImageView(this).apply {
            setBackgroundResource(R.drawable.bg_icon_soft)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor(item.bgHex))
            setImageResource(item.iconRes)
            setColorFilter(Color.parseColor(item.tintHex))
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginStart = dp(12)
            lp.marginEnd = dp(8)
            layoutParams = lp
        }

        val tvTitle = TextView(this).apply {
            text = item.text
            setTextColor(ContextCompat.getColor(this@NotificationsActivity, R.color.ink))
            textSize = 14f
            typeface = ResourcesCompat.getFont(
                this@NotificationsActivity,
                if (item.unread) R.font.lexend_semibold else R.font.lexend_regular
            )
        }

        val tvTime = TextView(this).apply {
            text = item.time
            setTextColor(ContextCompat.getColor(this@NotificationsActivity, R.color.muted))
            textSize = 12f
            typeface = ResourcesCompat.getFont(this@NotificationsActivity, R.font.lexend_regular)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(4)
            layoutParams = lp
        }

        textCol.addView(tvTitle)
        textCol.addView(tvTime)
        card.addView(iconBox)
        card.addView(textCol)

        if (item.unread) {
            val dot = View(this).apply {
                val bg = GradientDrawable()
                bg.shape = GradientDrawable.OVAL
                bg.setColor(ContextCompat.getColor(this@NotificationsActivity, R.color.primary))
                background = bg
                val lp = LinearLayout.LayoutParams(dp(9), dp(9))
                lp.topMargin = dp(5)
                layoutParams = lp
            }
            card.addView(dot)
        }

        card.setOnClickListener {
            if (item.unread) {
                readIds.add(item.id)
                if (currentItems.all { it.id in readIds }) {
                    allReadToday = true
                }
                saveReadState()
                renderAll()
            }
        }
        return card
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
