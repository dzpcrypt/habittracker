package com.habittracker.app.ui.rewards

import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.R
import com.habittracker.app.util.LevelRules
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class RewardsActivity : AppCompatActivity() {

    private val vm: RewardsViewModel by viewModels()

    private lateinit var avatarFrame: View
    private lateinit var tvInitials: TextView
    private lateinit var ivAvatar: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvLevel: TextView
    private lateinit var tvHint: TextView
    private lateinit var colorRow: LinearLayout
    private lateinit var tierList: LinearLayout
    private lateinit var btnSave: Button
    private lateinit var frameAdapter: FrameAdapter
    private var checked = false                                   // chỉ kiểm tra "đã bị khóa lại" một lần

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_rewards)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        avatarFrame = findViewById(R.id.avatarFrame)
        tvInitials = findViewById(R.id.tvInitials)
        ivAvatar = findViewById(R.id.ivAvatar)
        loadAvatarPhoto()
        tvName = findViewById(R.id.tvName)
        tvLevel = findViewById(R.id.tvLevel)
        tvHint = findViewById(R.id.tvHint)
        colorRow = findViewById(R.id.colorRow)
        tierList = findViewById(R.id.tierList)
        btnSave = findViewById(R.id.btnSave)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        frameAdapter = FrameAdapter { tier -> onFrameClick(tier) }
        val rv = findViewById<RecyclerView>(R.id.rvFrames)
        rv.layoutManager = GridLayoutManager(this, 3)
        rv.adapter = frameAdapter
        rv.itemAnimator = null

        btnSave.setOnClickListener { vm.save() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render() } }
                launch {
                    vm.saving.collect { saving ->
                        btnSave.isEnabled = !saving
                        btnSave.text = if (saving) "Đang lưu…" else "Lưu lựa chọn"
                    }
                }
                launch {
                    vm.message.collect { msg ->
                        if (msg.isNotEmpty()) {
                            Snackbar.make(findViewById(R.id.root), msg, Snackbar.LENGTH_LONG).show()
                            vm.clearMessage()
                        }
                    }
                }
            }
        }
    }

    private fun render() {
        val s = vm.state.value ?: return
        val levels = LevelRules.tierLevels(this)
        val maxTier = LevelRules.tierOf(this, s.level).coerceAtLeast(0)
        val frameNames = resources.getStringArray(R.array.tier_frames)
        val colorNames = resources.getStringArray(R.array.tier_colors)
        val titles = resources.getStringArray(R.array.tier_titles)

        if (!checked) {
            checked = true
            vm.correctIfLocked(maxTier)                           // tụt cấp thì tự chuyển về mốc còn mở
        }

        // ----- Thẻ xem trước (đổi ngay khi chọn, chưa lưu) -----
        LevelRules.applyLook(avatarFrame, tvName, s.frame, s.nameColor)
        tvName.text = if (s.name.isBlank()) "Bạn" else s.name
        tvInitials.text = initials(s.name)
        tvLevel.text = "Cấp " + s.level + " · " + LevelRules.title(this, s.level)
        val next = levels.indexOfFirst { it > s.level }          // mốc kế tiếp chưa đạt
        tvHint.text = if (next < 0) "Bạn đã mở khóa tất cả phần thưởng!"
        else "Còn " + fmt(needXp(levels[next], s.xp)) + " XP lên cấp " + levels[next] +
                " để mở khóa khung " + frameNames[next] + "."

        // ----- Lưới khung -----
        frameAdapter.update(s.frame, maxTier, frameNames, levels)

        // ----- Hàng màu tên -----
        colorRow.removeAllViews()
        for (i in 0 until 6) {
            val v = LayoutInflater.from(this).inflate(R.layout.item_color_dot, colorRow, false)
            val locked = i > maxTier
            val dot = v.findViewById<View>(R.id.dot)
            dot.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, LevelRules.NAME_COLORS[i]))
            dot.alpha = if (locked) 0.4f else 1f
            v.findViewById<ImageView>(R.id.ivLock).visibility = if (locked) View.VISIBLE else View.GONE
            v.findViewById<View>(R.id.ring).isSelected = (i == s.nameColor)
            v.setOnClickListener {
                if (locked) {
                    toast("Đạt cấp " + levels[i] + " để mở khóa màu " + colorNames[i] + ".")
                } else {
                    vm.selectColor(i)
                }
            }
            colorRow.addView(v)
        }

        // ----- Các mốc cấp độ -----
        tierList.removeAllViews()
        for (i in 0 until 6) {
            val v = LayoutInflater.from(this).inflate(R.layout.item_tier_level, tierList, false)
            val ringView = v.findViewById<View>(R.id.ring)
            ringView.background = null
            ringView.foreground = ContextCompat.getDrawable(this, LevelRules.FRAMES[i])
            val tvTier = v.findViewById<TextView>(R.id.tvTierName)
            tvTier.text = "Cấp " + levels[i] + " · " + titles[i]
            tvTier.setTextColor(ContextCompat.getColor(this, LevelRules.NAME_COLORS[i]))
            v.findViewById<TextView>(R.id.tvTierSub).text = "Khung " + frameNames[i] + " + tên màu " + colorNames[i]
            val tvStatus = v.findViewById<TextView>(R.id.tvStatus)
            if (levels[i] <= s.level) {
                tvStatus.text = "Đã đạt"
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.primary))
            } else {
                tvStatus.text = "Còn " + fmt(needXp(levels[i], s.xp)) + " XP"
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.muted))
            }
            if (i == 5) v.findViewById<View>(R.id.divider).visibility = View.GONE
            tierList.addView(v)
        }
    }

    // Nạp ảnh đại diện avatar_<uid>.jpg bo tròn để khớp với Tab Tôi, Hôm nay và Thử thách
    private fun loadAvatarPhoto() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val avatarFile = File(filesDir, "avatar_$uid.jpg")
        val bmp = if (avatarFile.exists() && avatarFile.length() > 0L) {
            BitmapFactory.decodeFile(avatarFile.absolutePath)
        } else null
        if (bmp != null) {
            ivAvatar.setImageBitmap(bmp)
            ivAvatar.clipToOutline = true
            ivAvatar.visibility = View.VISIBLE
            tvInitials.visibility = View.GONE
        } else {
            ivAvatar.visibility = View.GONE
            tvInitials.visibility = View.VISIBLE
        }
    }

    private fun onFrameClick(tier: Int) {
        val s = vm.state.value ?: return
        val levels = LevelRules.tierLevels(this)
        if (!LevelRules.isUnlocked(this, tier, s.level)) {
            val name = resources.getStringArray(R.array.tier_frames)[tier]
            toast("Đạt cấp " + levels[tier] + " để mở khóa khung " + name +
                    " (còn " + fmt(needXp(levels[tier], s.xp)) + " XP).")     // ô khóa: không cho chọn
            return
        }
        vm.selectFrame(tier)
    }

    // XP còn thiếu để tới cấp `level`: cấp L bắt đầu ở (L-1) * 200 XP
    private fun needXp(level: Int, xp: Int): Int =
        ((level - 1) * LevelRules.XP_PER_LEVEL - xp).coerceAtLeast(0)

    private fun fmt(n: Int): String = String.format(Locale("vi", "VN"), "%,d", n)

    private fun toast(msg: String) {
        Snackbar.make(findViewById(R.id.root), msg, Snackbar.LENGTH_SHORT).show()
    }

    // "Minh Anh" -> "MA"; chưa có tên -> "?"
    private fun initials(name: String): String {
        val parts = name.trim().split(" ").filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
        }
    }
}

/** Lưới 3 cột các khung ảnh. Ô chọn = state_selected, ô khóa = state_activated (xem bg_frame_cell). */
private class FrameAdapter(
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<FrameAdapter.VH>() {

    private var selected = 0
    private var maxTier = 0
    private var names: Array<String> = arrayOf()
    private var levels = IntArray(0)

    fun update(sel: Int, max: Int, n: Array<String>, l: IntArray) {
        selected = sel
        maxTier = max
        names = n
        levels = l
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val ring: View = view.findViewById(R.id.ring)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvSub: TextView = view.findViewById(R.id.tvSub)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_frame, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = if (names.isEmpty()) 0 else 6

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ctx = holder.itemView.context
        val locked = position > maxTier

        holder.ring.background = null
        holder.ring.foreground = ContextCompat.getDrawable(holder.itemView.context, LevelRules.FRAMES[position])
        holder.ring.alpha = if (locked) 0.45f else 1f
        holder.tvName.text = names[position]
        if (locked) {
            holder.tvSub.text = "🔒 Cấp " + levels[position]
            holder.tvSub.setTextColor(ContextCompat.getColor(ctx, R.color.orange))
        } else {
            holder.tvSub.text = if (position == 0) "Có sẵn" else "Đã mở"
            holder.tvSub.setTextColor(ContextCompat.getColor(ctx, R.color.muted))
        }
        holder.itemView.isSelected = (position == selected)
        holder.itemView.isActivated = locked
        holder.itemView.setOnClickListener { onClick(position) }
    }
}