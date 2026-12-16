package com.example.habbittracker.ui.notifications

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import com.example.habbittracker.util.NotificationHelper
import com.habittracker.app.R

class NotificationsFragment : Fragment() {

    private enum class NotifCategory {
        REMINDER,
        CHALLENGE,
        SYSTEM
    }

    private data class NotificationItem(
        val id: Int,
        val title: String,
        val body: String,
        val timeLabel: String,
        val category: NotifCategory,
        val badgeIcon: String,
        val badgeBg: String,
        val badgeTint: String,
        var isRead: Boolean
    )

    private var activeFilter = 0 // 0: Tất cả, 1: Chưa đọc, 2: Nhắc nhở
    private var statusMessage = ""
    private var nextCustomId = 3001

    private val items = mutableListOf(
        NotificationItem(
            id = 101,
            title = "Nhắc nhở thói quen buổi sáng",
            body = "Đã đến giờ dậy sớm và uống 500ml nước để khởi đầu ngày mới.",
            timeLabel = "10 phút trước",
            category = NotifCategory.REMINDER,
            badgeIcon = "⏰",
            badgeBg = "#FFF1E6",
            badgeTint = "#EA580C",
            isRead = false
        ),
        NotificationItem(
            id = 102,
            title = "Hoàng Nam vừa điểm danh",
            body = "Hoàng Nam đã hoàn thành ngày thứ 12 trong \"30 ngày đọc sách mỗi tối\".",
            timeLabel = "35 phút trước",
            category = NotifCategory.CHALLENGE,
            badgeIcon = "🏆",
            badgeBg = "#DCF5E3",
            badgeTint = "#15803D",
            isRead = false
        ),
        NotificationItem(
            id = 103,
            title = "Nhắc nhở đọc sách buổi tối",
            body = "Dành 20 phút đọc sách trước khi đi ngủ để giữ chuỗi ngày liên tiếp.",
            timeLabel = "Hôm nay, 20:00",
            category = NotifCategory.REMINDER,
            badgeIcon = "📘",
            badgeBg = "#E6F0FF",
            badgeTint = "#2563EB",
            isRead = true
        ),
        NotificationItem(
            id = 104,
            title = "Đồng bộ lịch nhắc thành công",
            body = "Các mốc nhắc nhở định kỳ đã sẵn sàng sau khi khởi động thiết bị.",
            timeLabel = "Hôm qua",
            category = NotifCategory.SYSTEM,
            badgeIcon = "✓",
            badgeBg = "#E6F5F2",
            badgeTint = "#0D9488",
            isRead = true
        )
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundBg(
        fillHex: String,
        radiusDp: Float,
        strokeHex: String? = null,
        strokeWidthDp: Int = 1
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp.toInt()).toFloat()
        setColor(fillHex.toColorInt())
        if (strokeHex != null) {
            setStroke(dp(strokeWidthDp), strokeHex.toColorInt())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_notifications, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvHeader = view.findViewById<TextView>(R.id.tvNotifHeader)
        val tabBar = view.findViewById<View>(R.id.barNotifTabs)
        val btnAll = view.findViewById<Button>(R.id.btnTabNotifAll)
        val btnUnread = view.findViewById<Button>(R.id.btnTabNotifUnread)
        val btnReminder = view.findViewById<Button>(R.id.btnTabNotifReminder)
        val btnMarkAll = view.findViewById<Button>(R.id.btnMarkAllRead)
        val btnTest = view.findViewById<Button>(R.id.btnTestNotif)
        val tvBanner = view.findViewById<TextView>(R.id.tvNotifBanner)
        val container = view.findViewById<LinearLayout>(R.id.containerNotifications)

        tvHeader.setTypeface(null, Typeface.BOLD)
        tabBar.background = roundBg("#E6EBE1", 22f)
        btnAll.setTypeface(btnAll.typeface, Typeface.BOLD)
        btnUnread.setTypeface(btnUnread.typeface, Typeface.BOLD)
        btnReminder.setTypeface(btnReminder.typeface, Typeface.BOLD)
        btnMarkAll.setTypeface(btnMarkAll.typeface, Typeface.BOLD)
        btnTest.setTypeface(btnTest.typeface, Typeface.BOLD)
        btnMarkAll.background = roundBg("#FFFFFF", 14f, "#DCE3DC", 1)
        btnMarkAll.setTextColor("#13211A".toColorInt())
        btnTest.background = roundBg("#15803D", 14f)
        btnTest.setTextColor("#FFFFFF".toColorInt())
        tvBanner.background = roundBg("#13211A", 14f)

        fun styleTab(button: Button, selected: Boolean) {
            button.background = if (selected) roundBg("#FFFFFF", 18f) else roundBg("#00000000", 18f)
            button.setTextColor((if (selected) "#13211A" else "#56635B").toColorInt())
        }

        fun renderList() {
            styleTab(btnAll, activeFilter == 0)
            styleTab(btnUnread, activeFilter == 1)
            styleTab(btnReminder, activeFilter == 2)

            val unreadCount = items.count { !it.isRead }
            btnUnread.text = if (unreadCount > 0) "Chưa đọc ($unreadCount)" else "Chưa đọc"

            if (statusMessage.isNotBlank()) {
                tvBanner.visibility = View.VISIBLE
                tvBanner.text = statusMessage
            } else {
                tvBanner.visibility = View.GONE
            }

            val filtered = when (activeFilter) {
                1 -> items.filter { !it.isRead }
                2 -> items.filter { it.category == NotifCategory.REMINDER }
                else -> items
            }

            container.removeAllViews()
            if (filtered.isEmpty()) {
                val emptyCard = TextView(requireContext()).apply {
                    text = "Không có thông báo nào trong mục này."
                    setTextColor("#56635B".toColorInt())
                    textSize = 14f
                    gravity = Gravity.CENTER
                    background = roundBg("#FFFFFF", 18f, "#DCE3DC", 1)
                    setPadding(dp(16), dp(24), dp(16), dp(24))
                }
                container.addView(emptyCard)
                return
            }

            filtered.forEach { item ->
                val card = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                    background = if (item.isRead) {
                        roundBg("#FFFFFF", 18f, "#DCE3DC", 1)
                    } else {
                        roundBg("#EAF7EE", 18f, "#86EFAC", 1)
                    }
                    setPadding(dp(14), dp(14), dp(14), dp(14))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(10)
                    }
                    setOnClickListener {
                        item.isRead = true
                        statusMessage = "Đã đọc: ${item.title}"
                        renderList()
                    }
                }

                val tvIcon = TextView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                        marginEnd = dp(12)
                    }
                    gravity = Gravity.CENTER
                    text = item.badgeIcon
                    setTextColor(item.badgeTint.toColorInt())
                    setTypeface(null, Typeface.BOLD)
                    textSize = 18f
                    background = roundBg(item.badgeBg, 14f)
                }

                val contentCol = LinearLayout(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    orientation = LinearLayout.VERTICAL
                }

                val tvTitle = TextView(requireContext()).apply {
                    text = if (item.isRead) item.title else "• ${item.title}"
                    setTextColor("#13211A".toColorInt())
                    setTypeface(null, Typeface.BOLD)
                    textSize = 15f
                }

                val tvBody = TextView(requireContext()).apply {
                    text = item.body
                    setTextColor("#47554E".toColorInt())
                    textSize = 13f
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(4)
                    }
                }

                val tvTime = TextView(requireContext()).apply {
                    text = item.timeLabel
                    setTextColor("#6B7870".toColorInt())
                    textSize = 12f
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(6)
                    }
                }

                contentCol.addView(tvTitle)
                contentCol.addView(tvBody)
                contentCol.addView(tvTime)

                card.addView(tvIcon)
                card.addView(contentCol)
                container.addView(card)
            }
        }

        btnAll.setOnClickListener {
            activeFilter = 0
            statusMessage = ""
            renderList()
        }

        btnUnread.setOnClickListener {
            activeFilter = 1
            statusMessage = ""
            renderList()
        }

        btnReminder.setOnClickListener {
            activeFilter = 2
            statusMessage = ""
            renderList()
        }

        btnMarkAll.setOnClickListener {
            items.forEach { it.isRead = true }
            statusMessage = "Đã đánh dấu tất cả thông báo là đã đọc."
            renderList()
        }

        btnTest.setOnClickListener {
            val id = nextCustomId++
            val title = "Nhắc nhở thói quen ngay bây giờ"
            val body = "Thông báo thử từ Màn 17 — Đừng quên hoàn thành mục tiêu hôm nay."
            items.add(
                0,
                NotificationItem(
                    id = id,
                    title = title,
                    body = body,
                    timeLabel = "Vừa xong",
                    category = NotifCategory.REMINDER,
                    badgeIcon = "🔔",
                    badgeBg = "#FFF1E6",
                    badgeTint = "#EA580C",
                    isRead = false
                )
            )
            NotificationHelper.show(
                c = requireContext(),
                id = id,
                title = title,
                text = body
            )
            statusMessage = "Đã gửi thông báo hệ thống thử nghiệm."
            renderList()
        }

        renderList()
    }
}