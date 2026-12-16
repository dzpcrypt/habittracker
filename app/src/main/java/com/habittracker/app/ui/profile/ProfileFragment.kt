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
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private val authViewModel: AuthViewModel by viewModels()

    // Các mốc cấp độ có thưởng: 3, 5, 8, 12, 20
    private val milestones = listOf(3, 5, 8, 12, 20)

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

        val layoutAvatar = view.findViewById<View>(R.id.layoutAvatar)
        val ivAvatar = view.findViewById<ImageView>(R.id.ivAvatar)
        val tvAvatarInitials = view.findViewById<TextView>(R.id.tvAvatarInitials)
        val tvUserName = view.findViewById<TextView>(R.id.tvUserName)
        val tvUserEmail = view.findViewById<TextView>(R.id.tvUserEmail)
        val tvSyncStatus = view.findViewById<TextView>(R.id.tvSyncStatus)

        val tvLevelTitle = view.findViewById<TextView>(R.id.tvLevelTitle)
        val tvXpProgress = view.findViewById<TextView>(R.id.tvXpProgress)
        val progressXp = view.findViewById<ProgressBar>(R.id.progressXp)
        val layoutNextReward = view.findViewById<View>(R.id.layoutNextReward)
        val tvNextReward = view.findViewById<TextView>(R.id.tvNextReward)

        val tvBestStreak = view.findViewById<TextView>(R.id.tvBestStreak)
        val tvTotalCompletions = view.findViewById<TextView>(R.id.tvTotalCompletions)
        val tvBadgesCount = view.findViewById<TextView>(R.id.tvBadgesCount)
        val cardBadges = view.findViewById<View>(R.id.cardBadges)

        val rowAchievements = view.findViewById<LinearLayout>(R.id.rowAchievements)
        val rowJournal = view.findViewById<LinearLayout>(R.id.rowJournal)
        val rowTemplates = view.findViewById<LinearLayout>(R.id.rowTemplates)
        val rowTheme = view.findViewById<LinearLayout>(R.id.rowTheme)
        val rowSecurity = view.findViewById<LinearLayout>(R.id.rowSecurity)
        val rowSettings = view.findViewById<LinearLayout>(R.id.rowSettings)
        val rowLogout = view.findViewById<LinearLayout>(R.id.rowLogout)

        // Lấy tên và email thật từ FirebaseAuth.getInstance().currentUser
        val currentUser = FirebaseAuth.getInstance().currentUser
        val realName = currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Người dùng"
        val realEmail = currentUser?.email ?: ""

        val profileData = ProfileData(
            displayName = realName,
            email = realEmail,
            isSynced = currentUser != null
        )

        renderProfile(
            data = profileData,
            ivAvatar = ivAvatar,
            tvAvatarInitials = tvAvatarInitials,
            tvUserName = tvUserName,
            tvUserEmail = tvUserEmail,
            tvSyncStatus = tvSyncStatus,
            tvLevelTitle = tvLevelTitle,
            tvXpProgress = tvXpProgress,
            progressXp = progressXp,
            layoutNextReward = layoutNextReward,
            tvNextReward = tvNextReward,
            tvBestStreak = tvBestStreak,
            tvTotalCompletions = tvTotalCompletions,
            tvBadgesCount = tvBadgesCount
        )

        // Bấm avatar hoặc dòng thưởng mốc kế tiếp -> mở RewardsActivity (màn 23 của TV3)
        layoutAvatar.setOnClickListener { openRewards() }
        layoutNextReward.setOnClickListener { openRewards() }

        // Bấm ô Huy hiệu -> mở BadgesActivity của TV3
        cardBadges.setOnClickListener {
            // TODO (TV3): startActivity(Intent(requireContext(), BadgesActivity::class.java))
            Toast.makeText(requireContext(), "Mở Huy hiệu (BadgesActivity)", Toast.LENGTH_SHORT).show()
        }

        // Các mục trong danh sách
        rowAchievements.setOnClickListener {
            Toast.makeText(requireContext(), "Thành tích", Toast.LENGTH_SHORT).show()
        }
        rowJournal.setOnClickListener {
            Toast.makeText(requireContext(), "Nhật ký", Toast.LENGTH_SHORT).show()
        }
        rowTemplates.setOnClickListener {
            Toast.makeText(requireContext(), "Thư viện thói quen mẫu", Toast.LENGTH_SHORT).show()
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

    private fun renderProfile(
        data: ProfileData,
        ivAvatar: ImageView,
        tvAvatarInitials: TextView,
        tvUserName: TextView,
        tvUserEmail: TextView,
        tvSyncStatus: TextView,
        tvLevelTitle: TextView,
        tvXpProgress: TextView,
        progressXp: ProgressBar,
        layoutNextReward: View,
        tvNextReward: TextView,
        tvBestStreak: TextView,
        tvTotalCompletions: TextView,
        tvBadgesCount: TextView
    ) {
        val ctx = context ?: return
        tvUserName.text = data.displayName
        tvUserEmail.text = data.email
        tvSyncStatus.visibility = if (data.isSynced) View.VISIBLE else View.GONE

        // Avatar: thử đọc avatar.jpg qua ImageUtils.load (C8), không có thì hiện 2 chữ cái đầu nền tối
        val initials = makeInitials(data.displayName)
        tvAvatarInitials.text = initials
        val avatarFile = File(ctx.filesDir, "avatar.jpg")
        if (avatarFile.exists()) {
            // TODO (C8): gọi ImageUtils.load(...)
            ivAvatar.visibility = View.VISIBLE
            tvAvatarInitials.visibility = View.GONE
        } else {
            ivAvatar.visibility = View.GONE
            tvAvatarInitials.visibility = View.VISIBLE
        }

        // TODO (TV3): gọi LevelRules.applyLook(...) với frameKey và nameColorKey từ users/{uid}

        // Công thức XP: 10 * số lần hoàn thành + 50 * số huy hiệu; mỗi 200 XP lên 1 cấp
        val totalXp = data.completions * 10 + data.badgesCount * 50
        // TODO (TV3): thay bằng LevelRules.level(totalXp) nếu có hàm riêng
        val level = (totalXp / 200).coerceAtLeast(1)
        val nextLevelXp = level * 200
        val xpInCurrentStep = totalXp % 200

        val nf = NumberFormat.getIntegerInstance(Locale("vi", "VN"))
        tvLevelTitle.text = "Cấp $level · Chăm chỉ"
        tvXpProgress.text = "${nf.format(totalXp)} / ${nf.format(nextLevelXp)} XP"
        progressXp.max = 200
        progressXp.progress = xpInCurrentStep

        // Dòng phần thưởng mốc kế tiếp (ẩn nếu đã đạt mốc cao nhất)
        val nextMilestone = milestones.firstOrNull { it > level }
        if (nextMilestone != null) {
            layoutNextReward.visibility = View.VISIBLE
            tvNextReward.text = rewardTextForLevel(nextMilestone)
        } else {
            layoutNextReward.visibility = View.GONE
        }

        // 3 ô chỉ số
        tvBestStreak.text = data.bestStreak.toString()
        tvTotalCompletions.text = data.completions.toString()
        tvBadgesCount.text = data.badgesCount.toString()

        // Kiểm tra lên cấp
        checkLevelUp(ctx, level)
    }

    private fun checkLevelUp(ctx: Context, currentLevel: Int) {
        val prefs = ctx.getSharedPreferences("habit_tracker_prefs", Context.MODE_PRIVATE)
        val lastLevel = prefs.getInt("lastLevel", currentLevel)

        if (currentLevel > lastLevel && currentLevel in milestones) {
            val message = "Lên cấp $currentLevel! Bạn mở khóa phần thưởng mới."
            // TODO (TV5): NotificationHelper.show(ctx, "Lên cấp $currentLevel!", message)

            AlertDialog.Builder(ctx)
                .setTitle("Lên cấp $currentLevel!")
                .setMessage(message)
                .setPositiveButton("Dùng ngay") { _, _ ->
                    // TODO (TV3): gọi hàm lưu khung + màu mới của TV3
                }
                .setNegativeButton("Để sau", null)
                .show()
        }

        if (currentLevel != lastLevel) {
            prefs.edit().putInt("lastLevel", currentLevel).apply()
            // TODO: ghi users/{uid}/level = currentLevel lên Firestore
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
        // TODO (TV3): startActivity(Intent(requireContext(), RewardsActivity::class.java))
        Toast.makeText(requireContext(), "Mở RewardsActivity (màn 23 của TV3)", Toast.LENGTH_SHORT).show()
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
