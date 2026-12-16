package com.habittracker.app.ui.profile

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.AppearanceActivity
import com.habittracker.app.R
import com.habittracker.app.SettingsActivity
import com.habittracker.app.data.model.Habit
import com.habittracker.app.data.repository.HabitRepository
import com.habittracker.app.data.repository.LogRepository
import com.habittracker.app.data.repository.RewardsRepository
import com.habittracker.app.ui.JournalActivity
import com.habittracker.app.ui.auth.AuthViewModel
import com.habittracker.app.ui.auth.LoginActivity
import com.habittracker.app.ui.badges.BadgesActivity
import com.habittracker.app.ui.library.LibraryActivity
import com.habittracker.app.ui.rewards.RewardsActivity
import com.habittracker.app.util.LevelRules
import com.habittracker.app.util.StreakCalculator
import java.io.File
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private val authViewModel: AuthViewModel by viewModels()
    private val habitRepo = HabitRepository()
    private val logRepo = LogRepository()
    private var habitsListener: ValueEventListener? = null
    private var logsListener: ValueEventListener? = null
    private var latestHabits: List<Habit> = emptyList()
    private var latestLogs: Map<String, Set<LocalDate>> = emptyMap()
    private var realBestStreak = 0
    private var realCompletions = 0
    private var realBadgesCount = 0

    // Các mốc cấp độ có thưởng: 3, 5, 8, 12, 20
    private val milestones = listOf(3, 5, 8, 12, 20)

    private var layoutAvatar: View? = null
    private var ivAvatar: ImageView? = null
    private var tvAvatarInitials: TextView? = null
    private var tvUserName: TextView? = null
    private var tvUserEmail: TextView? = null
    private var tvSyncStatus: TextView? = null
    private var tvLevelTitle: TextView? = null
    private var tvXpProgress: TextView? = null
    private var progressXp: ProgressBar? = null
    private var layoutNextReward: View? = null
    private var tvNextReward: TextView? = null
    private var tvBestStreak: TextView? = null
    private var tvTotalCompletions: TextView? = null
    private var tvBadgesCount: TextView? = null

    data class ProfileData(
        val displayName: String,
        val email: String,
        val isSynced: Boolean,
        val bestStreak: Int = 12,
        val completions: Int = 86,
        val badgesCount: Int = 2,
        val frameKey: String? = null,
        val nameColorKey: String? = null
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        layoutAvatar = view.findViewById(R.id.layoutAvatar)
        ivAvatar = view.findViewById(R.id.ivAvatar)
        tvAvatarInitials = view.findViewById(R.id.tvAvatarInitials)
        tvUserName = view.findViewById(R.id.tvUserName)
        tvUserEmail = view.findViewById(R.id.tvUserEmail)
        tvSyncStatus = view.findViewById(R.id.tvSyncStatus)

        tvLevelTitle = view.findViewById(R.id.tvLevelTitle)
        tvXpProgress = view.findViewById(R.id.tvXpProgress)
        progressXp = view.findViewById(R.id.progressXp)
        layoutNextReward = view.findViewById(R.id.layoutNextReward)
        tvNextReward = view.findViewById(R.id.tvNextReward)

        tvBestStreak = view.findViewById(R.id.tvBestStreak)
        tvTotalCompletions = view.findViewById(R.id.tvTotalCompletions)
        tvBadgesCount = view.findViewById(R.id.tvBadgesCount)
        val cardBadges = view.findViewById<View>(R.id.cardBadges)

        val rowAchievements = view.findViewById<LinearLayout>(R.id.rowAchievements)
        val rowJournal = view.findViewById<LinearLayout>(R.id.rowJournal)
        val rowTemplates = view.findViewById<LinearLayout>(R.id.rowTemplates)
        val rowTheme = view.findViewById<LinearLayout>(R.id.rowTheme)
        val rowSecurity = view.findViewById<LinearLayout>(R.id.rowSecurity)
        val rowSettings = view.findViewById<LinearLayout>(R.id.rowSettings)
        val rowLogout = view.findViewById<LinearLayout>(R.id.rowLogout)

        // Bấm avatar hoặc dòng thưởng mốc kế tiếp -> mở RewardsActivity (màn 23 của TV3)
        layoutAvatar?.setOnClickListener { openRewards() }
        layoutNextReward?.setOnClickListener { openRewards() }

        // Bấm ô Huy hiệu -> mở BadgesActivity của TV3
        cardBadges.setOnClickListener {
            startActivity(Intent(requireContext(), BadgesActivity::class.java))
        }

        // Các mục trong danh sách
        rowAchievements.setOnClickListener {
            startActivity(Intent(requireContext(), BadgesActivity::class.java))
        }
        rowJournal.setOnClickListener {
            startActivity(Intent(requireContext(), JournalActivity::class.java))
        }
        rowTemplates.setOnClickListener {
            startActivity(Intent(requireContext(), LibraryActivity::class.java))
        }
        rowTheme.setOnClickListener {
            startActivity(Intent(requireContext(), AppearanceActivity::class.java))
        }
        rowSecurity.setOnClickListener {
            startActivity(Intent(requireContext(), AccountActivity::class.java))
        }
        rowSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        // Đăng xuất
        rowLogout.setOnClickListener {
            authViewModel.logout()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }

        // Lắng nghe dữ liệu thật từ Firebase để tính 3 ô chỉ số
        habitsListener = habitRepo.listenHabits(
            onChange = { habits ->
                latestHabits = habits
                recomputeRealStats()
            },
            onError = {}
        )
        logsListener = logRepo.listenAllLogs(
            onChange = { rawMap ->
                val parsed = mutableMapOf<String, Set<LocalDate>>()
                for ((habitId, dateKeys) in rawMap) {
                    val dates = mutableSetOf<LocalDate>()
                    for (key in dateKeys) {
                        try {
                            dates.add(LocalDate.parse(key))
                        } catch (_: Exception) {}
                    }
                    parsed[habitId] = dates
                }
                latestLogs = parsed
                recomputeRealStats()
            },
            onError = {}
        )
    }

    private fun recomputeRealStats() {
        val today = LocalDate.now()
        var bestStreak = 0
        var totalDone = 0
        var badges = 0
        val goals = listOf(7, 14, 30)

        for (habit in latestHabits) {
            val done = latestLogs[habit.id].orEmpty()
            totalDone += done.size
            val longest = StreakCalculator.longest(done, habit.repeatDays, today)
            if (longest > bestStreak) bestStreak = longest
            for (g in goals) {
                if (longest >= g) badges++
            }
        }
        realBestStreak = bestStreak
        realCompletions = totalDone
        realBadgesCount = badges

        bestStreakTvUpdate()
    }

    private fun bestStreakTvUpdate() {
        tvBestStreak?.text = realBestStreak.toString()
        tvTotalCompletions?.text = realCompletions.toString()
        tvBadgesCount?.text = realBadgesCount.toString()
    }

    override fun onResume() {
        super.onResume()

        val currentUser = FirebaseAuth.getInstance().currentUser
        val realName = currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Người dùng"
        val realEmail = currentUser?.email ?: ""

        renderProfile(
            ProfileData(
                displayName = realName,
                email = realEmail,
                isSynced = currentUser != null,
                bestStreak = realBestStreak,
                completions = realCompletions,
                badgesCount = realBadgesCount
            )
        )

        // Tải khung ảnh đại diện + màu tên đã lưu trên Firebase để đổi ngay ở Tab Tôi
        val uid = currentUser?.uid
        if (uid != null) {
            RewardsRepository.load(
                uid = uid,
                onResult = { u ->
                    val avatarBox = layoutAvatar ?: return@load
                    val nameTv = tvUserName ?: return@load
                    LevelRules.applyLook(avatarBox, nameTv, u.frame, u.nameColor)
                },
                onError = {}
            )
        }
    }

    override fun onDestroyView() {
        habitsListener?.let { habitRepo.stopListen(it) }
        logsListener?.let { logRepo.stopListen(it) }
        habitsListener = null
        logsListener = null
        super.onDestroyView()
        layoutAvatar = null
        ivAvatar = null
        tvAvatarInitials = null
        tvUserName = null
        tvUserEmail = null
        tvSyncStatus = null
        tvLevelTitle = null
        tvXpProgress = null
        progressXp = null
        layoutNextReward = null
        tvNextReward = null
        tvBestStreak = null
        tvTotalCompletions = null
        tvBadgesCount = null
    }

    private fun renderProfile(data: ProfileData) {
        val ctx = context ?: return
        val avatarImg = ivAvatar ?: return
        val initialsTv = tvAvatarInitials ?: return
        val userNameTv = tvUserName ?: return
        val userEmailTv = tvUserEmail ?: return
        val syncStatusTv = tvSyncStatus ?: return
        val levelTitleTv = tvLevelTitle ?: return
        val xpProgressTv = tvXpProgress ?: return
        val xpBar = progressXp ?: return
        val nextRewardLayout = layoutNextReward ?: return
        val nextRewardTv = tvNextReward ?: return
        val bestStreakTv = tvBestStreak ?: return
        val totalCompletionsTv = tvTotalCompletions ?: return
        val badgesCountTv = tvBadgesCount ?: return

        userNameTv.text = data.displayName
        userEmailTv.text = data.email
        syncStatusTv.visibility = if (data.isSynced) View.VISIBLE else View.GONE

        // Avatar: đọc ảnh riêng của từng tài khoản avatar_<uid>.jpg; chưa có thì hiện vòng tròn tối + 2 chữ cái đầu
        val initials = makeInitials(data.displayName)
        initialsTv.text = initials
        val uidForAvatar = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val avatarFile = File(ctx.filesDir, "avatar_$uidForAvatar.jpg")
        val bmp = if (avatarFile.exists() && avatarFile.length() > 0L) {
            BitmapFactory.decodeFile(avatarFile.absolutePath)
        } else null
        if (bmp != null) {
            avatarImg.setImageBitmap(bmp)
            avatarImg.clipToOutline = true
            avatarImg.visibility = View.VISIBLE
            initialsTv.visibility = View.GONE
        } else {
            avatarImg.visibility = View.GONE
            initialsTv.visibility = View.VISIBLE
        }

        // Chế độ demo: luôn mở full Cấp 20 · Huyền thoại khớp với màn Phần thưởng cấp độ
        val level = 20
        val totalXp = (level - 1) * LevelRules.XP_PER_LEVEL
        val nextLevelXp = totalXp

        val nf = NumberFormat.getIntegerInstance(Locale("vi", "VN"))
        levelTitleTv.text = "Cấp $level · ${LevelRules.title(ctx, level)}"
        xpProgressTv.text = "${nf.format(totalXp)} / ${nf.format(nextLevelXp)} XP"
        xpBar.max = 200
        xpBar.progress = 200

        // Giữ dòng bấm "Xem >" để dễ mở màn Phần thưởng cấp độ
        nextRewardLayout.visibility = View.VISIBLE
        nextRewardTv.text = "Đã mở hết phần thưởng · Đổi khung & màu tên"

        // 3 ô chỉ số
        bestStreakTv.text = data.bestStreak.toString()
        totalCompletionsTv.text = data.completions.toString()
        badgesCountTv.text = data.badgesCount.toString()
    }

    private fun checkLevelUp(ctx: Context, currentLevel: Int) {
        val prefs = ctx.getSharedPreferences("habit_tracker_prefs", Context.MODE_PRIVATE)
        val lastLevel = prefs.getInt("lastLevel", currentLevel)

        if (currentLevel > lastLevel && currentLevel in milestones) {
            val message = "Lên cấp $currentLevel! Bạn mở khóa phần thưởng mới."

            AlertDialog.Builder(ctx)
                .setTitle("Lên cấp $currentLevel!")
                .setMessage(message)
                .setPositiveButton("Dùng ngay") { _, _ ->
                    openRewards()
                }
                .setNegativeButton("Để sau", null)
                .show()
        }

        if (currentLevel != lastLevel) {
            prefs.edit().putInt("lastLevel", currentLevel).apply()
        }
    }

    private fun rewardTextForLevel(level: Int): String {
        return when (level) {
            3 -> "Cấp 3: mở khóa khung mới"
            5 -> "Cấp 5: mở khóa màu tên mới"
            8 -> "Cấp 8: mở khóa khung Vàng và tên màu cam"
            12 -> "Cấp 12: mở khóa khung đặc biệt"
            20 -> "Cấp 20: mở khóa huy hiệu & khung tối thượng"
            else -> "Cấp $level: mở khóa phần thưởng"
        }
    }

    private fun openRewards() {
        startActivity(Intent(requireContext(), RewardsActivity::class.java))
    }

    private fun makeInitials(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "U"
        return if (words.size == 1) {
            words.first().take(2).uppercase()
        } else {
            "${words.first().first()}${words.last().first()}".uppercase()
        }
    }
}
