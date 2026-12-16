package com.habittracker.app.ui.profile

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.R
import com.habittracker.app.ui.auth.AuthViewModel
import com.habittracker.app.ui.auth.LoginActivity
import com.habittracker.app.ui.badges.BadgesActivity
import com.habittracker.app.ui.library.LibraryActivity
import com.habittracker.app.ui.rewards.RewardsActivity
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private val authViewModel: AuthViewModel by viewModels()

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
            Toast.makeText(requireContext(), "Nhật ký", Toast.LENGTH_SHORT).show()
        }
        rowTemplates.setOnClickListener {
            startActivity(Intent(requireContext(), LibraryActivity::class.java))
        }
        rowTheme.setOnClickListener {
            Toast.makeText(requireContext(), "Giao diện & chủ đề", Toast.LENGTH_SHORT).show()
        }
        rowSecurity.setOnClickListener {
            startActivity(Intent(requireContext(), AccountActivity::class.java))
        }
        rowSettings.setOnClickListener {
            Toast.makeText(requireContext(), "Cài đặt & nhắc nhở", Toast.LENGTH_SHORT).show()
        }

        // Đăng xuất
        rowLogout.setOnClickListener {
            authViewModel.logout()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }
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
                isSynced = currentUser != null
            )
        )
    }

    override fun onDestroyView() {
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

        // Avatar: thử đọc avatar.jpg, không có thì hiện 2 chữ cái đầu nền tối
        val initials = makeInitials(data.displayName)
        initialsTv.text = initials
        val avatarFile = File(ctx.filesDir, "avatar.jpg")
        if (avatarFile.exists()) {
            avatarImg.visibility = View.VISIBLE
            initialsTv.visibility = View.GONE
        } else {
            avatarImg.visibility = View.GONE
            initialsTv.visibility = View.VISIBLE
        }

        // Công thức XP: 10 * số lần hoàn thành + 50 * số huy hiệu; mỗi 200 XP lên 1 cấp
        val totalXp = data.completions * 10 + data.badgesCount * 50
        val level = (totalXp / 200).coerceAtLeast(1)
        val nextLevelXp = level * 200
        val xpInCurrentStep = totalXp % 200

        val nf = NumberFormat.getIntegerInstance(Locale("vi", "VN"))
        levelTitleTv.text = "Cấp $level · Chăm chỉ"
        xpProgressTv.text = "${nf.format(totalXp)} / ${nf.format(nextLevelXp)} XP"
        xpBar.max = 200
        xpBar.progress = xpInCurrentStep

        // Dòng phần thưởng mốc kế tiếp (ẩn nếu đã đạt mốc cao nhất)
        val nextMilestone = milestones.firstOrNull { it > level }
        if (nextMilestone != null) {
            nextRewardLayout.visibility = View.VISIBLE
            nextRewardTv.text = rewardTextForLevel(nextMilestone)
        } else {
            nextRewardLayout.visibility = View.GONE
        }

        // 3 ô chỉ số
        bestStreakTv.text = data.bestStreak.toString()
        totalCompletionsTv.text = data.completions.toString()
        badgesCountTv.text = data.badgesCount.toString()

        // Kiểm tra lên cấp
        checkLevelUp(ctx, level)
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
