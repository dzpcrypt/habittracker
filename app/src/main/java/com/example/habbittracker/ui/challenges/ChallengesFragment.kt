package com.example.habbittracker.ui.challenges

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import com.example.habbittracker.R
import com.example.habbittracker.util.NotificationHelper

class ChallengesFragment : Fragment() {

    private data class LeaderRow(
        val name: String,
        val initials: String,
        val days: Int,
        val avatarBg: String,
        val avatarBorder: String,
        val nameColor: String,
        val level: Int,
        val checkedToday: Boolean,
        val isMe: Boolean = false
    )

    private data class ChallengeTemplate(
        val title: String,
        val days: Int,
        val goal: String,
        val icon: String,
        val iconBg: String,
        val iconTint: String
    )

    private var selectedTab = 0
    private var checkedInToday = false
    private var totalDays = 30
    private var currentDay = 12
    private var challengeTitle = "30 ngày đọc sách mỗi tối"
    private var teamMeta = "Team Mọt Sách · 5 thành viên"
    private var inviteCode = "HT-7K2Q"
    private var statusMessage = ""

    private val templates = listOf(
        ChallengeTemplate("21 ngày dậy sớm", 21, "Dậy trước 6 giờ", "☀", "#FFF1E6", "#EA580C"),
        ChallengeTemplate("7 ngày uống đủ nước", 7, "2 lít mỗi ngày", "💧", "#E6F6EC", "#16A34A"),
        ChallengeTemplate("Mùa thi không trì hoãn", 14, "Học 2 tiếng mỗi ngày", "💬", "#F1ECFC", "#7C3AED"),
        ChallengeTemplate("Detox mạng xã hội", 10, "Dưới 1 tiếng mỗi ngày", "♡", "#E6F5F2", "#0D9488")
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

    private fun circleBg(
        fillHex: String,
        strokeHex: String,
        strokeWidthDp: Int = 2
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillHex.toColorInt())
        setStroke(dp(strokeWidthDp), strokeHex.toColorInt())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_challenges, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnTabMine = view.findViewById<Button>(R.id.btnTabMine)
        val btnTabTemplates = view.findViewById<Button>(R.id.btnTabTemplates)
        val sectionMine = view.findViewById<View>(R.id.sectionMine)
        val sectionTemplates = view.findViewById<View>(R.id.sectionTemplates)
        val btnCheckIn = view.findViewById<Button>(R.id.btnCheckIn)
        val btnShareCode = view.findViewById<Button>(R.id.btnShareCode)
        val btnOpenJoin = view.findViewById<Button>(R.id.btnOpenJoin)
        val btnOpenCreate = view.findViewById<Button>(R.id.btnOpenCreate)

        val tabBar = btnTabMine.parent as View
        val heroCard = btnCheckIn.parent as View
        val leaderboardCard = view.findViewById<View>(R.id.containerLeaderboard).parent as View
        val inviteCard = btnShareCode.parent as View

        tabBar.background = roundBg("#E6EBE1", 26f)
        heroCard.background = roundBg("#13211A", 24f)
        leaderboardCard.background = roundBg("#FFFFFF", 22f, "#DCE3DC", 1)
        inviteCard.background = roundBg("#DCF5E3", 20f)
        btnShareCode.background = roundBg("#15803D", 14f)
        btnOpenJoin.background = roundBg("#FFFFFF", 14f, "#DCE3DC", 1)
        btnOpenCreate.background = roundBg("#FFFFFF", 14f, "#DCE3DC", 1)
        view.findViewById<TextView>(R.id.tvStatusBanner).background = roundBg("#13211A", 14f)

        btnTabMine.setTypeface(btnTabMine.typeface, Typeface.BOLD)
        btnTabTemplates.setTypeface(btnTabTemplates.typeface, Typeface.BOLD)
        view.findViewById<TextView>(R.id.tvChallengeTitle).setTypeface(null, Typeface.BOLD)
        btnCheckIn.setTypeface(btnCheckIn.typeface, Typeface.BOLD)
        view.findViewById<TextView>(R.id.tvInviteCode).setTypeface(null, Typeface.BOLD)
        btnShareCode.setTypeface(btnShareCode.typeface, Typeface.BOLD)
        btnOpenJoin.setTypeface(btnOpenJoin.typeface, Typeface.BOLD)
        btnOpenCreate.setTypeface(btnOpenCreate.typeface, Typeface.BOLD)

        fun render() {
            val isMine = selectedTab == 0
            sectionMine.visibility = if (isMine) View.VISIBLE else View.GONE
            sectionTemplates.visibility = if (isMine) View.GONE else View.VISIBLE

            btnTabMine.background = if (isMine) roundBg("#FFFFFF", 22f) else roundBg("#00000000", 22f)
            btnTabMine.setTextColor((if (isMine) "#13211A" else "#56635B").toColorInt())

            btnTabTemplates.background = if (!isMine) roundBg("#FFFFFF", 22f) else roundBg("#00000000", 22f)
            btnTabTemplates.setTextColor((if (!isMine) "#13211A" else "#56635B").toColorInt())

            view.findViewById<TextView>(R.id.tvTeamMeta).text = "🏆 $teamMeta"
            view.findViewById<TextView>(R.id.tvChallengeTitle).text = challengeTitle
            view.findViewById<TextView>(R.id.tvDayProgress).text = "Ngày $currentDay/$totalDays"
            view.findViewById<TextView>(R.id.tvDaysLeft).text =
                "Còn ${(totalDays - currentDay).coerceAtLeast(0)} ngày"

            val progressBar = view.findViewById<ProgressBar>(R.id.progressChallenge)
            progressBar.max = totalDays
            progressBar.progress = currentDay

            btnCheckIn.text = if (checkedInToday) "✓ Đã điểm danh hôm nay" else "✓ Điểm danh hôm nay"
            btnCheckIn.background = if (checkedInToday) {
                roundBg("#2E4236", 16f)
            } else {
                roundBg("#FFCF3F", 16f)
            }
            btnCheckIn.setTextColor((if (checkedInToday) "#C3D0C7" else "#13211A").toColorInt())
            btnCheckIn.setTypeface(btnCheckIn.typeface, Typeface.BOLD)

            view.findViewById<TextView>(R.id.tvInviteCode).text = inviteCode
            btnShareCode.text = "Gửi mã"

            renderLeaderboard(view.findViewById(R.id.containerLeaderboard))
            renderTemplates(view.findViewById(R.id.containerTemplates)) { tpl ->
                openCreateDialog(tpl.title, tpl.days.toString()) {
                    render()
                }
            }

            val tvBanner = view.findViewById<TextView>(R.id.tvStatusBanner)
            if (statusMessage.isNotBlank()) {
                tvBanner.visibility = View.VISIBLE
                tvBanner.text = statusMessage
            } else {
                tvBanner.visibility = View.GONE
            }
        }

        btnTabMine.setOnClickListener {
            selectedTab = 0
            statusMessage = ""
            render()
        }

        btnTabTemplates.setOnClickListener {
            selectedTab = 1
            statusMessage = ""
            render()
        }

        btnCheckIn.setOnClickListener {
            if (checkedInToday) {
                statusMessage = "Hôm nay bạn đã điểm danh rồi."
            } else {
                checkedInToday = true
                currentDay = (currentDay + 1).coerceAtMost(totalDays)
                statusMessage = "Đã điểm danh. Bạn đang bằng điểm Hoàng Nam!"
                NotificationHelper.show(
                    c = requireContext(),
                    id = 2001,
                    title = "Đã điểm danh thử thách",
                    text = "$challengeTitle — Ngày $currentDay/$totalDays."
                )
            }
            render()
        }

        btnShareCode.setOnClickListener {
            statusMessage = "Mở bảng chia sẻ mã $inviteCode: Zalo, Messenger…"
            render()
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Tham gia thử thách \"$challengeTitle\" với mã mời: $inviteCode"
                )
            }
            startActivity(Intent.createChooser(shareIntent, "Gửi mã mời"))
        }

        btnOpenJoin.setOnClickListener {
            openJoinDialog {
                render()
            }
        }

        btnOpenCreate.setOnClickListener {
            openCreateDialog("", "") {
                render()
            }
        }

        render()
    }

    private fun renderLeaderboard(container: LinearLayout) {
        container.removeAllViews()
        val myDays = if (checkedInToday) 12 else 11
        val rows = listOf(
            LeaderRow("Hoàng Nam", "HN", 12, "#15803D", "#F97316", "#EA580C", 9, true),
            LeaderRow("Bạn", "MA", myDays, "#13211A", "#86EFAC", "#15803D", 7, checkedInToday, isMe = true),
            LeaderRow("Phương Thảo", "PT", 10, "#B4236E", "#3B82F6", "#2563EB", 13, true),
            LeaderRow("Minh Quân", "MQ", 8, "#0E7C6B", "#B45309", "#9A3412", 4, false),
            LeaderRow("Khánh Linh", "KL", 6, "#6D3FC8", "#C4B5FD", "#6D28D9", 2, false)
        ).sortedByDescending { it.days }

        rows.forEachIndexed { index, item ->
            val rowLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(10), dp(8), dp(10))
                background = if (item.isMe) roundBg("#EAF7EE", 12f) else null
            }

            val tvRank = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(24), ViewGroup.LayoutParams.WRAP_CONTENT)
                text = "${index + 1}"
                setTextColor("#56635B".toColorInt())
                setTypeface(null, Typeface.BOLD)
                textSize = 14f
            }

            val tvAvatar = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                    marginEnd = dp(10)
                }
                gravity = Gravity.CENTER
                text = item.initials
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                textSize = 13f
                background = circleBg(item.avatarBg, item.avatarBorder, 2)
            }

            val infoCol = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
            }

            val tvName = TextView(requireContext()).apply {
                text = item.name
                setTextColor(item.nameColor.toColorInt())
                setTypeface(null, Typeface.BOLD)
                textSize = 15f
            }

            val tvSub = TextView(requireContext()).apply {
                text = "Cấp ${item.level} · ${if (item.checkedToday) "đã điểm danh" else "chưa điểm danh"}"
                setTextColor("#56635B".toColorInt())
                textSize = 12f
            }

            infoCol.addView(tvName)
            infoCol.addView(tvSub)

            val tvDays = TextView(requireContext()).apply {
                text = "${item.days} ngày"
                setTextColor("#13211A".toColorInt())
                setTypeface(null, Typeface.BOLD)
                textSize = 15f
            }

            rowLayout.addView(tvRank)
            rowLayout.addView(tvAvatar)
            rowLayout.addView(infoCol)
            rowLayout.addView(tvDays)
            container.addView(rowLayout)

            if (index < rows.lastIndex) {
                val divider = View(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                    ).apply {
                        topMargin = dp(2)
                        bottomMargin = dp(2)
                    }
                    setBackgroundColor("#EEF2EE".toColorInt())
                }
                container.addView(divider)
            }
        }
    }

    private fun renderTemplates(container: LinearLayout, onPick: (ChallengeTemplate) -> Unit) {
        container.removeAllViews()
        templates.forEach { tpl ->
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundBg("#FFFFFF", 20f, "#1E2923", 1)
                setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            }

            val tvIcon = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                    marginEnd = dp(12)
                }
                gravity = Gravity.CENTER
                text = tpl.icon
                setTextColor(tpl.iconTint.toColorInt())
                setTypeface(null, Typeface.BOLD)
                textSize = 19f
                background = roundBg(tpl.iconBg, 14f)
            }

            val textCol = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(10)
                }
                orientation = LinearLayout.VERTICAL
            }

            val tvName = TextView(requireContext()).apply {
                text = tpl.title
                setTextColor("#13211A".toColorInt())
                setTypeface(null, Typeface.BOLD)
                textSize = 15f
            }

            val tvMeta = TextView(requireContext()).apply {
                text = "${tpl.goal} · ${tpl.days} ngày"
                setTextColor("#1F2A24".toColorInt())
                setTypeface(null, Typeface.BOLD)
                textSize = 13f
            }

            textCol.addView(tvName)
            textCol.addView(tvMeta)

            val btnUse = Button(requireContext()).apply {
                text = "Tạo"
                isAllCaps = false
                background = roundBg("#FFFFFF", 18f, "#22A05B", 2)
                setTextColor("#15803D".toColorInt())
                setTypeface(typeface, Typeface.BOLD)
                textSize = 14f
                minWidth = dp(64)
                minimumWidth = dp(64)
                setPadding(dp(14), dp(6), dp(14), dp(6))
                setOnClickListener { onPick(tpl) }
            }

            card.addView(tvIcon)
            card.addView(textCol)
            card.addView(btnUse)
            container.addView(card)
        }
    }

    private fun openJoinDialog(onDone: () -> Unit) {
        val dialog = Dialog(requireContext()).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 24f)
            setPadding(dp(20), dp(20), dp(20), dp(18))
        }

        val tvTitle = TextView(requireContext()).apply {
            text = "Tham gia bằng mã mời"
            setTextColor("#13211A".toColorInt())
            setTypeface(null, Typeface.BOLD)
            textSize = 18f
        }

        val input = EditText(requireContext()).apply {
            hint = "VD: HT-7K2Q"
            setTextColor("#13211A".toColorInt())
            setHintTextColor("#8A968F".toColorInt())
            textSize = 16f
            letterSpacing = 0.08f
            maxLines = 1
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            background = roundBg("#FFFFFF", 16f, "#CBD5E1", 2)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        }

        val tvError = TextView(requireContext()).apply {
            setTextColor("#DC2626".toColorInt())
            textSize = 13f
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        val actionRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(18)
            }
        }

        val btnCancel = TextView(requireContext()).apply {
            text = "Hủy"
            setTextColor("#56635B".toColorInt())
            setTypeface(null, Typeface.BOLD)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setOnClickListener { dialog.dismiss() }
        }

        val btnJoin = Button(requireContext()).apply {
            text = "Tham gia"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            textSize = 15f
            background = roundBg("#15803D", 16f)
            setPadding(dp(22), dp(10), dp(22), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(46)
            ).apply {
                marginStart = dp(10)
            }
        }

        fun setInputError(message: String) {
            input.background = roundBg("#FFFFFF", 16f, "#DC2626", 2)
            tvError.text = message
            tvError.visibility = View.VISIBLE
        }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (tvError.visibility == View.VISIBLE) {
                    input.background = roundBg("#FFFFFF", 16f, "#CBD5E1", 2)
                    tvError.visibility = View.GONE
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        btnJoin.setOnClickListener {
            val code = input.text.toString().trim().uppercase()
            val regex = Regex("^HT-[A-Z0-9]{4}$")
            when {
                !regex.matches(code) ->
                    setInputError("Mã mời không đúng. Kiểm tra lại với người gửi.")
                code == inviteCode ->
                    setInputError("Bạn đã ở trong nhóm này rồi.")
                else -> {
                    statusMessage = "Đã gửi yêu cầu tham gia nhóm với mã $code."
                    dialog.dismiss()
                    onDone()
                }
            }
        }

        actionRow.addView(btnCancel)
        actionRow.addView(btnJoin)
        card.addView(tvTitle)
        card.addView(input)
        card.addView(tvError)
        card.addView(actionRow)

        dialog.setContentView(card)
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun openCreateDialog(defaultName: String, defaultDays: String, onDone: () -> Unit) {
        val dialog = Dialog(requireContext()).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 24f)
            setPadding(dp(20), dp(20), dp(20), dp(18))
        }

        val tvTitle = TextView(requireContext()).apply {
            text = "Tạo thử thách"
            setTextColor("#13211A".toColorInt())
            setTypeface(null, Typeface.BOLD)
            textSize = 18f
        }

        val etName = EditText(requireContext()).apply {
            hint = "Tên thử thách"
            setText(defaultName)
            setTextColor("#13211A".toColorInt())
            setHintTextColor("#8A968F".toColorInt())
            textSize = 15f
            maxLines = 1
            background = roundBg("#FFFFFF", 16f, "#1E2923", 2)
            setPadding(dp(16), dp(13), dp(16), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        }

        val etDays = EditText(requireContext()).apply {
            hint = "Số ngày (7–60)"
            setText(defaultDays)
            setTextColor("#13211A".toColorInt())
            setHintTextColor("#8A968F".toColorInt())
            textSize = 15f
            maxLines = 1
            inputType = InputType.TYPE_CLASS_NUMBER
            background = roundBg("#FFFFFF", 16f, "#1E2923", 2)
            setPadding(dp(16), dp(13), dp(16), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }

        val actionRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(18)
            }
        }

        val btnCancel = TextView(requireContext()).apply {
            text = "Hủy"
            setTextColor("#56635B".toColorInt())
            setTypeface(null, Typeface.BOLD)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setOnClickListener { dialog.dismiss() }
        }

        val btnConfirm = Button(requireContext()).apply {
            text = "Tạo và lấy mã"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            textSize = 15f
            background = roundBg("#15803D", 16f, "#13211A", 2)
            setPadding(dp(20), dp(10), dp(20), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(46)
            ).apply {
                marginStart = dp(8)
            }
            setOnClickListener {
                val name = etName.text.toString().trim()
                val days = etDays.text.toString().toIntOrNull() ?: 0
                if (name.isEmpty()) {
                    statusMessage = "Nhập tên thử thách."
                } else if (days !in 7..60) {
                    statusMessage = "Số ngày từ 7 đến 60."
                } else {
                    challengeTitle = name
                    totalDays = days
                    currentDay = 1
                    checkedInToday = false
                    inviteCode = "HT-9P4M"
                    teamMeta = "Nhóm của bạn · 1 thành viên"
                    selectedTab = 0
                    statusMessage = "Đã tạo \"$name\". Mã mời: $inviteCode. Bấm Gửi mã để mời bạn bè."
                }
                dialog.dismiss()
                onDone()
            }
        }

        actionRow.addView(btnCancel)
        actionRow.addView(btnConfirm)
        card.addView(tvTitle)
        card.addView(etName)
        card.addView(etDays)
        card.addView(actionRow)

        dialog.setContentView(card)
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}