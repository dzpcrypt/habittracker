package com.habittracker.app.ui.challenges



import android.app.AlertDialog

import android.content.ClipData

import android.content.ClipboardManager

import android.content.Context

import android.content.Intent

import android.content.res.ColorStateList

import android.graphics.BitmapFactory

import android.graphics.Color

import android.graphics.Typeface

import android.graphics.drawable.ColorDrawable

import android.graphics.drawable.GradientDrawable

import android.os.Bundle

import android.text.Editable

import android.text.InputFilter

import android.text.InputType

import android.text.TextWatcher

import android.view.Gravity

import android.view.LayoutInflater

import android.view.View

import android.view.ViewGroup

import android.widget.Button

import android.widget.EditText

import android.widget.FrameLayout

import android.widget.ImageView

import android.widget.LinearLayout

import android.widget.ProgressBar

import android.widget.TextView

import android.widget.Toast

import androidx.core.content.ContextCompat

import androidx.core.content.edit

import androidx.core.content.res.ResourcesCompat

import androidx.fragment.app.Fragment

import com.google.firebase.auth.FirebaseAuth

import com.google.firebase.database.DataSnapshot

import com.google.firebase.database.DatabaseError

import com.google.firebase.database.DatabaseException

import com.google.firebase.database.FirebaseDatabase

import com.google.firebase.database.ValueEventListener

import com.habittracker.app.BuildConfig

import com.habittracker.app.R

import com.habittracker.app.util.LevelRules

import java.io.File

import java.text.SimpleDateFormat

import java.util.Date

import java.util.Locale

import kotlin.random.Random



class ChallengesFragment : Fragment() {



    private val database by lazy { FirebaseDatabase.getInstance(BuildConfig.DB_URL) }

    private val auth by lazy { FirebaseAuth.getInstance() }

    private val prefs by lazy {

        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    }



    private lateinit var btnTabMine: Button

    private lateinit var btnTabTemplates: Button

    private lateinit var sectionMine: View

    private lateinit var sectionTemplates: View

    private lateinit var tvTeamMeta: TextView

    private lateinit var tvChallengeTitle: TextView

    private lateinit var tvDayProgress: TextView

    private lateinit var tvDaysLeft: TextView

    private lateinit var progressChallenge: ProgressBar

    private lateinit var btnCheckIn: Button

    private lateinit var containerLeaderboard: LinearLayout

    private lateinit var tvInviteCode: TextView

    private lateinit var btnShareCode: Button

    private lateinit var btnOpenJoin: Button

    private lateinit var btnOpenCreate: Button

    private lateinit var containerTemplates: LinearLayout

    private lateinit var tvStatusBanner: TextView



    private lateinit var activeChallengeCard: View

    private lateinit var leaderboardCard: View

    private lateinit var inviteCard: View

    private lateinit var emptyChallengeBox: LinearLayout



    private var membersRef = database.reference

    private var membersListener: ValueEventListener? = null

    private var currentTotalDays: Int = 30

    private var currentCode: String? = null



    private data class ChallengeTemplate(

        val title: String,

        val totalDays: Int,

        val description: String,

        val iconRes: Int,

        val bgHex: String,

        val tintHex: String

    )



    private data class MemberRankItem(

        val uid: String,

        val name: String,

        val level: Int,

        val frame: Int,

        val nameColor: Int,

        val dayCount: Int

    )



    private val templates = listOf(

        ChallengeTemplate("21 ngày dậy sớm", 21, "Dậy trước 6 giờ · 21 ngày", R.drawable.ic_sun, "#FFF0E5", "#C2410C"),

        ChallengeTemplate("7 ngày uống đủ nước", 7, "2 lít mỗi ngày · 7 ngày", R.drawable.ic_water, "#E7F6EC", "#15803D"),

        ChallengeTemplate("Mùa thi không trì hoãn", 14, "Học 2 tiếng mỗi ngày · 14 ngày", R.drawable.ic_note, "#F2ECFC", "#6D3FC8"),

        ChallengeTemplate("Detox mạng xã hội", 10, "Dưới 1 tiếng mỗi ngày · 10 ngày", R.drawable.ic_heart, "#E6F5F3", "#0F766E")

    )



    override fun onCreateView(

        inflater: LayoutInflater,

        container: ViewGroup?,

        savedInstanceState: Bundle?

    ): View {

        return inflater.inflate(R.layout.fragment_challenges, container, false)

    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        super.onViewCreated(view, savedInstanceState)

        bindViews(view)

        setupEmptyStateBox()

        populateTemplates()

        bindActions()

        selectMineTab()

        renderCurrentChallengeState()

    }



    override fun onResume() {

        super.onResume()

        syncMyProfileToCurrentChallenge()

    }



    // Đồng bộ tên mới nhất (khi đổi ở Tài khoản) và khung/màu mới nhất lên bảng xếp hạng thử thách

    private fun syncMyProfileToCurrentChallenge() {

        val code = currentCode ?: getSavedCode() ?: return

        val user = auth.currentUser ?: return

        val uid = user.uid

        val authName = user.displayName?.trim().takeIf { !it.isNullOrEmpty() }

        database.reference.child("users").child(uid).get()

            .addOnSuccessListener { userSnap ->

                if (!isAdded) return@addOnSuccessListener

                val dbName = userSnap.child("name").getValue(String::class.java)?.trim()

                val latestName = authName ?: dbName?.takeIf { it.isNotEmpty() }

                    ?: user.email?.substringBefore("@") ?: "Bạn"

                val frame = userSnap.child("frame").getValue(Int::class.java) ?: 0

                val nameColor = userSnap.child("nameColor").getValue(Int::class.java) ?: 0

                val updates = mapOf<String, Any>(

                    "name" to latestName,

                    "frame" to frame,

                    "nameColor" to nameColor

                )

                database.reference.child("challenges").child(code).child("members").child(uid)

                    .updateChildren(updates)

            }

    }



    override fun onDestroyView() {

        detachMembersListener()

        super.onDestroyView()

    }



    private fun bindViews(root: View) {

        btnTabMine = root.findViewById(R.id.btnTabMine)

        btnTabTemplates = root.findViewById(R.id.btnTabTemplates)

        sectionMine = root.findViewById(R.id.sectionMine)

        sectionTemplates = root.findViewById(R.id.sectionTemplates)

        tvTeamMeta = root.findViewById(R.id.tvTeamMeta)

        tvChallengeTitle = root.findViewById(R.id.tvChallengeTitle)

        tvDayProgress = root.findViewById(R.id.tvDayProgress)

        tvDaysLeft = root.findViewById(R.id.tvDaysLeft)

        progressChallenge = root.findViewById(R.id.progressChallenge)

        btnCheckIn = root.findViewById(R.id.btnCheckIn)

        containerLeaderboard = root.findViewById(R.id.containerLeaderboard)

        tvInviteCode = root.findViewById(R.id.tvInviteCode)

        btnShareCode = root.findViewById(R.id.btnShareCode)

        btnOpenJoin = root.findViewById(R.id.btnOpenJoin)

        btnOpenCreate = root.findViewById(R.id.btnOpenCreate)

        containerTemplates = root.findViewById(R.id.containerTemplates)

        tvStatusBanner = root.findViewById(R.id.tvStatusBanner)



        val mineGroup = sectionMine as? ViewGroup

        activeChallengeCard = mineGroup?.getChildAt(0) ?: sectionMine

        leaderboardCard = mineGroup?.getChildAt(1) ?: containerLeaderboard

        inviteCard = mineGroup?.getChildAt(2) ?: tvInviteCode

    }



    private fun setupEmptyStateBox() {

        val ctx = requireContext()

        emptyChallengeBox = LinearLayout(ctx).apply {

            orientation = LinearLayout.VERTICAL

            setBackgroundResource(R.drawable.bg_card)

            setPadding(dp(18), dp(20), dp(18), dp(20))

            val lp = LinearLayout.LayoutParams(

                LinearLayout.LayoutParams.MATCH_PARENT,

                LinearLayout.LayoutParams.WRAP_CONTENT

            )

            lp.bottomMargin = dp(14)

            layoutParams = lp

            visibility = View.GONE

        }



        val tvEmptyMessage = TextView(ctx).apply {

            text = "Bạn chưa tham gia thử thách nào. Hãy tạo thử thách mới, chọn mẫu hoặc nhập mã mời bên dưới để bắt đầu."

            setTextColor(Color.parseColor("#13211A"))

            textSize = 15f

            typeface = ResourcesCompat.getFont(ctx, R.font.lexend_regular)

        }



        emptyChallengeBox.addView(tvEmptyMessage)

        (sectionMine as? ViewGroup)?.addView(emptyChallengeBox, 0)

    }



    private fun bindActions() {

        btnTabMine.setOnClickListener {

            selectMineTab()

            renderCurrentChallengeState()

        }

        btnTabTemplates.setOnClickListener {

            selectTemplatesTab()

        }

        btnCheckIn.setOnClickListener {

            checkInToday()

        }

        btnShareCode.setOnClickListener {

            val code = currentCode ?: getSavedCode()

            if (code.isNullOrBlank()) {

                showSafeToast("Chưa có mã thử thách để chia sẻ")

                return@setOnClickListener

            }

            copyAndShareCode(code)

        }

        btnOpenCreate.setOnClickListener {

            showCreateChallengeDialog()

        }

        btnOpenJoin.setOnClickListener {

            showJoinChallengeDialog()

        }

    }



    private fun selectMineTab() {

        sectionMine.visibility = View.VISIBLE

        sectionTemplates.visibility = View.GONE

        btnTabTemplates.text = "Mẫu thử thách"

        btnTabMine.backgroundTintList = null

        btnTabMine.setBackgroundResource(R.drawable.bg_segment_selected)

        btnTabMine.setTextColor(Color.parseColor("#13211A"))

        btnTabTemplates.backgroundTintList = null

        btnTabTemplates.background = null

        btnTabTemplates.setTextColor(Color.parseColor("#56635B"))

    }



    private fun selectTemplatesTab() {

        sectionMine.visibility = View.GONE

        sectionTemplates.visibility = View.VISIBLE

        btnTabTemplates.text = "Mẫu thử thách"

        btnTabTemplates.backgroundTintList = null

        btnTabTemplates.setBackgroundResource(R.drawable.bg_segment_selected)

        btnTabTemplates.setTextColor(Color.parseColor("#13211A"))

        btnTabMine.backgroundTintList = null

        btnTabMine.background = null

        btnTabMine.setTextColor(Color.parseColor("#56635B"))

    }



    private fun populateTemplates() {

        val ctx = requireContext()

        containerTemplates.removeAllViews()

        val semiBold = ResourcesCompat.getFont(ctx, R.font.lexend_semibold)

        val regular = ResourcesCompat.getFont(ctx, R.font.lexend_regular)



        for (item in templates) {

            val card = LinearLayout(ctx).apply {

                orientation = LinearLayout.HORIZONTAL

                gravity = Gravity.CENTER_VERTICAL

                setBackgroundResource(R.drawable.bg_card)

                setPadding(dp(14), dp(14), dp(14), dp(14))

                val lp = LinearLayout.LayoutParams(

                    LinearLayout.LayoutParams.MATCH_PARENT,

                    LinearLayout.LayoutParams.WRAP_CONTENT

                )

                lp.bottomMargin = dp(12)

                layoutParams = lp

            }



            val iconBox = ImageView(ctx).apply {

                setBackgroundResource(R.drawable.bg_icon_soft)

                backgroundTintList = ColorStateList.valueOf(Color.parseColor(item.bgHex))

                setImageResource(item.iconRes)

                setColorFilter(Color.parseColor(item.tintHex))

                setPadding(dp(10), dp(10), dp(10), dp(10))

                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))

            }



            val textCol = LinearLayout(ctx).apply {

                orientation = LinearLayout.VERTICAL

                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                lp.marginStart = dp(12)

                lp.marginEnd = dp(10)

                layoutParams = lp

            }



            val tvTitle = TextView(ctx).apply {

                text = item.title

                setTextColor(Color.parseColor("#13211A"))

                textSize = 15f

                typeface = semiBold ?: Typeface.DEFAULT_BOLD

            }



            val tvDesc = TextView(ctx).apply {

                text = item.description

                setTextColor(Color.parseColor("#56635B"))

                textSize = 13f

                typeface = regular

                val lp = LinearLayout.LayoutParams(

                    LinearLayout.LayoutParams.MATCH_PARENT,

                    LinearLayout.LayoutParams.WRAP_CONTENT

                )

                lp.topMargin = dp(3)

                layoutParams = lp

            }



            val btnUse = Button(ctx).apply {

                text = "Tạo"

                isAllCaps = false

                backgroundTintList = null

                setBackgroundResource(R.drawable.bg_button_outline)

                setTextColor(ContextCompat.getColor(ctx, R.color.primary))

                textSize = 14f

                typeface = semiBold ?: Typeface.DEFAULT_BOLD

                minWidth = 0

                minimumWidth = 0

                minHeight = 0

                minimumHeight = 0

                setPadding(dp(18), dp(8), dp(18), dp(8))

                layoutParams = LinearLayout.LayoutParams(

                    LinearLayout.LayoutParams.WRAP_CONTENT,

                    dp(38)

                )

                setOnClickListener {

                    selectMineTab()

                    createChallenge(item.title, item.totalDays)

                }

            }



            textCol.addView(tvTitle)

            textCol.addView(tvDesc)

            card.addView(iconBox)

            card.addView(textCol)

            card.addView(btnUse)

            containerTemplates.addView(card)

        }

    }



    private fun makeDialogCardBg(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(22).toFloat()
        }
    }

    private fun makeDialogInputBg(isError: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            val strokeColor = if (isError) Color.parseColor("#DC2626") else Color.parseColor("#13211A")
            setStroke(dp(1) + 1, strokeColor)
        }
    }

    private fun makeDialogPrimaryBtnBg(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor("#15803D"))
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1) + 1, Color.parseColor("#13211A"))
        }
    }

    private fun showCreateChallengeDialog() {
        val ctx = requireContext()
        val fontBold = ResourcesCompat.getFont(ctx, R.font.lexend_bold)
        val fontMedium = ResourcesCompat.getFont(ctx, R.font.lexend_semibold)
        val fontRegular = ResourcesCompat.getFont(ctx, R.font.lexend_regular)

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = makeDialogCardBg()
            setPadding(dp(20), dp(20), dp(20), dp(18))
        }

        val tvTitle = TextView(ctx).apply {
            text = "Tạo thử thách"
            textSize = 19f
            setTextColor(Color.parseColor("#13211A"))
            typeface = fontBold
        }

        val etTitle = EditText(ctx).apply {
            hint = "21 ngày dậy sớm"
            textSize = 15f
            setTextColor(Color.parseColor("#13211A"))
            setHintTextColor(Color.parseColor("#7A8780"))
            typeface = fontRegular
            background = makeDialogInputBg(false)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(14)
            layoutParams = lp
        }

        val etDays = EditText(ctx).apply {
            hint = "21"
            setText("21")
            textSize = 15f
            setTextColor(Color.parseColor("#13211A"))
            setHintTextColor(Color.parseColor("#7A8780"))
            typeface = fontRegular
            background = makeDialogInputBg(false)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            inputType = InputType.TYPE_CLASS_NUMBER
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(12)
            layoutParams = lp
        }

        val actions = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(18)
            layoutParams = lp
        }

        val btnCancel = TextView(ctx).apply {
            text = "Hủy"
            textSize = 15f
            setTextColor(Color.parseColor("#5E6B64"))
            typeface = fontMedium
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }

        val btnConfirm = TextView(ctx).apply {
            text = "Tạo và lấy mã"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = fontMedium
            background = makeDialogPrimaryBtnBg()
            setPadding(dp(18), dp(12), dp(18), dp(12))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = dp(10)
            layoutParams = lp
        }

        actions.addView(btnCancel)
        actions.addView(btnConfirm)
        card.addView(tvTitle)
        card.addView(etTitle)
        card.addView(etDays)
        card.addView(actions)

        val dialog = AlertDialog.Builder(ctx).setView(card).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnConfirm.setOnClickListener {
            val title = etTitle.text.toString().trim().ifEmpty { "21 ngày dậy sớm" }
            val days = etDays.text.toString().trim().toIntOrNull()?.coerceIn(1, 365) ?: 21
            dialog.dismiss()
            createChallenge(title, days)
        }
        dialog.show()
    }

    private fun showJoinChallengeDialog() {
        val ctx = requireContext()
        val fontBold = ResourcesCompat.getFont(ctx, R.font.lexend_bold)
        val fontMedium = ResourcesCompat.getFont(ctx, R.font.lexend_semibold)
        val fontRegular = ResourcesCompat.getFont(ctx, R.font.lexend_regular)

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = makeDialogCardBg()
            setPadding(dp(20), dp(20), dp(20), dp(18))
        }

        val tvTitle = TextView(ctx).apply {
            text = "Tham gia bằng mã mời"
            textSize = 19f
            setTextColor(Color.parseColor("#13211A"))
            typeface = fontBold
        }

        val etCode = EditText(ctx).apply {
            hint = "HT-ABCD"
            textSize = 15f
            setTextColor(Color.parseColor("#13211A"))
            setHintTextColor(Color.parseColor("#7A8780"))
            typeface = fontMedium
            background = makeDialogInputBg(false)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            filters = arrayOf(InputFilter.AllCaps(), InputFilter.LengthFilter(7))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(14)
            layoutParams = lp
        }

        val tvError = TextView(ctx).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#C81E1E"))
            typeface = fontRegular
            visibility = View.GONE
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(8)
            layoutParams = lp
        }

        etCode.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (tvError.visibility == View.VISIBLE) {
                    tvError.visibility = View.GONE
                    etCode.background = makeDialogInputBg(false)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val actions = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(18)
            layoutParams = lp
        }

        val btnCancel = TextView(ctx).apply {
            text = "Hủy"
            textSize = 15f
            setTextColor(Color.parseColor("#5E6B64"))
            typeface = fontMedium
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }

        val btnConfirm = TextView(ctx).apply {
            text = "Tham gia"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = fontMedium
            background = makeDialogPrimaryBtnBg()
            setPadding(dp(20), dp(12), dp(20), dp(12))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = dp(10)
            layoutParams = lp
        }

        actions.addView(btnCancel)
        actions.addView(btnConfirm)
        card.addView(tvTitle)
        card.addView(etCode)
        card.addView(tvError)
        card.addView(actions)

        val dialog = AlertDialog.Builder(ctx).setView(card).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnConfirm.setOnClickListener {
            val code = etCode.text.toString().trim().uppercase(Locale.ROOT)
            if (code.isEmpty()) {
                etCode.background = makeDialogInputBg(true)
                tvError.text = "Mã mời không đúng. Kiểm tra lại với người gửi."
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            btnConfirm.isEnabled = false
            btnConfirm.alpha = 0.6f
            joinChallenge(
                rawCode = code,
                onInvalidCode = { errMsg ->
                    btnConfirm.isEnabled = true
                    btnConfirm.alpha = 1f
                    etCode.background = makeDialogInputBg(true)
                    tvError.text = errMsg
                    tvError.visibility = View.VISIBLE
                },
                onJoined = {
                    if (dialog.isShowing) dialog.dismiss()
                }
            )
        }
        dialog.show()
    }



    private fun getSavedCode(): String? {

        val raw = prefs.getString(KEY_ACTIVE_CODE, null)?.trim()?.uppercase(Locale.ROOT)

        return if (raw.isNullOrEmpty()) null else raw

    }



    private fun saveCode(code: String) {

        prefs.edit { putString(KEY_ACTIVE_CODE, code.trim().uppercase(Locale.ROOT)) }

    }



    private fun clearSavedCode() {

        prefs.edit { remove(KEY_ACTIVE_CODE) }

    }



    private fun renderCurrentChallengeState() {

        val activeCode = getSavedCode()

        if (activeCode == null) {

            currentCode = null

            detachMembersListener()

            showEmptyState()

            return

        }

        currentCode = activeCode

        showActiveChallengeState(activeCode)

        observeLeaderboard(activeCode)

    }



    private fun showEmptyState() {

        emptyChallengeBox.visibility = View.VISIBLE

        activeChallengeCard.visibility = View.GONE

        leaderboardCard.visibility = View.GONE

        inviteCard.visibility = View.GONE

        containerLeaderboard.removeAllViews()

    }



    private fun showActiveChallengeState(code: String) {

        emptyChallengeBox.visibility = View.GONE

        activeChallengeCard.visibility = View.VISIBLE

        leaderboardCard.visibility = View.VISIBLE

        inviteCard.visibility = View.VISIBLE

        tvInviteCode.text = code



        database.reference.child("challenges").child(code)

            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    if (!isAdded || view == null) return

                    if (!snapshot.exists()) {

                        clearSavedCode()

                        renderCurrentChallengeState()

                        return

                    }



                    val title = snapshot.child("title").getValue(String::class.java)

                        ?: getString(R.string.challenges_default_title)

                    val totalDays = (snapshot.child("totalDays").getValue(Int::class.java) ?: 30)

                        .coerceAtLeast(1)

                    val inviteCode = snapshot.child("inviteCode").getValue(String::class.java) ?: code



                    currentTotalDays = totalDays

                    tvChallengeTitle.text = title

                    tvInviteCode.text = inviteCode

                    progressChallenge.max = totalDays

                    tvTeamMeta.text = "Mã nhóm: $inviteCode"

                    hideBanner()

                }



                override fun onCancelled(error: DatabaseError) {

                    if (!isAdded || view == null) return

                    showBanner("Không tải được dữ liệu thử thách: ${error.message}")

                }

            })

    }



    private fun generateInviteCode(): String {

        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

        val suffix = buildString(4) {

            repeat(4) {

                append(chars[Random.nextInt(chars.length)])

            }

        }

        return "HT-$suffix"

    }



    fun createChallenge(title: String, totalDays: Int) {

        val uid = auth.currentUser?.uid

        if (uid == null) {

            showSafeToast("Vui lòng đăng nhập trước khi tạo thử thách")

            return

        }



        val cleanTitle = title.trim().ifEmpty { "Thử thách mới" }

        val safeTotalDays = totalDays.coerceAtLeast(1)



        database.reference.child("users").child(uid)

            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(userSnap: DataSnapshot) {

                    if (!isAdded || view == null) return



                    val memberName = userSnap.child("name").getValue(String::class.java)

                        ?: auth.currentUser?.displayName

                        ?: "Thành viên"

                    val level = userSnap.child("level").getValue(Int::class.java) ?: 1

                    val frame = userSnap.child("frame").getValue(Int::class.java) ?: 0

                    val nameColor = userSnap.child("nameColor").getValue(Int::class.java) ?: 0

                    val todayKey = todayDateString()

                    val code = generateInviteCode()



                    // Mới tạo thử thách là 0 ngày, bấm "Điểm danh hôm nay" mới tính 1 ngày

                    val daysMap: Map<String, Boolean> = emptyMap()

                    val memberMap: Map<String, Any> = mapOf(

                        "name" to memberName,

                        "level" to level,

                        "frame" to frame,

                        "nameColor" to nameColor,

                        "days" to daysMap

                    )

                    val membersMap: Map<String, Any> = mapOf(uid to memberMap)



                    val challengePayload: Map<String, Any> = mapOf(

                        "title" to cleanTitle,

                        "totalDays" to safeTotalDays,

                        "createdAt" to System.currentTimeMillis(),

                        "ownerUid" to uid,

                        "inviteCode" to code,

                        "members" to membersMap

                    )



                    database.reference.child("challenges").child(code)

                        .setValue(challengePayload)

                        .addOnCompleteListener { task ->

                            if (!isAdded || view == null) return@addOnCompleteListener

                            if (task.isSuccessful) {

                                saveCode(code)

                                showSafeToast("Đã tạo thử thách: $code")

                                renderCurrentChallengeState()

                            } else {

                                showBanner("Không thể tạo thử thách (kiểm tra kết nối mạng)")

                                showSafeToast("Tạo thử thách thất bại, vui lòng thử lại")

                            }

                        }

                }



                override fun onCancelled(error: DatabaseError) {

                    if (!isAdded || view == null) return

                    showBanner("Lỗi đọc thông tin người dùng: ${error.message}")

                    showSafeToast("Không thể đọc hồ sơ người dùng")

                }

            })

    }



    fun joinChallenge(
        rawCode: String,
        onInvalidCode: ((String) -> Unit)? = null,
        onJoined: (() -> Unit)? = null
    ) {

        val code = rawCode.trim().uppercase(Locale.ROOT)

        if (code.isEmpty()) {

            if (onInvalidCode != null) {
                onInvalidCode("Mã mời không đúng. Kiểm tra lại với người gửi.")
            } else {
                showSafeToast("Vui lòng nhập mã thử thách")
            }

            return

        }



        val uid = auth.currentUser?.uid

        if (uid == null) {

            if (onInvalidCode != null) {
                onInvalidCode("Vui lòng đăng nhập trước khi tham gia thử thách.")
            } else {
                showSafeToast("Vui lòng đăng nhập trước khi tham gia thử thách")
            }

            return

        }



        val challengeRef = database.reference.child("challenges").child(code)

        challengeRef.addListenerForSingleValueEvent(object : ValueEventListener {

            override fun onDataChange(challengeSnap: DataSnapshot) {

                if (!isAdded || view == null) return

                if (!challengeSnap.exists()) {

                    if (onInvalidCode != null) {
                        onInvalidCode("Mã mời không đúng. Kiểm tra lại với người gửi.")
                    } else {
                        showSafeToast("Không tìm thấy mã thử thách")
                    }

                    return

                }



                database.reference.child("users").child(uid)

                    .addListenerForSingleValueEvent(object : ValueEventListener {

                        override fun onDataChange(userSnap: DataSnapshot) {

                            if (!isAdded || view == null) return



                            val memberName = userSnap.child("name").getValue(String::class.java)

                                ?: auth.currentUser?.displayName

                                ?: "Thành viên"

                            val level = userSnap.child("level").getValue(Int::class.java) ?: 1

                            val frame = userSnap.child("frame").getValue(Int::class.java) ?: 0

                            val nameColor = userSnap.child("nameColor").getValue(Int::class.java) ?: 0



                            val memberRef = challengeRef.child("members").child(uid)

                            val existingDaysSnap = challengeSnap.child("members").child(uid).child("days")



                            val updates = hashMapOf<String, Any>(

                                "name" to memberName,

                                "level" to level,

                                "frame" to frame,

                                "nameColor" to nameColor

                            )

                            if (!existingDaysSnap.exists()) {

                                val emptyDays: Map<String, Boolean> = emptyMap()

                                updates["days"] = emptyDays

                            }



                            memberRef.updateChildren(updates)

                                .addOnCompleteListener { task ->

                                    if (!isAdded || view == null) return@addOnCompleteListener

                                    if (task.isSuccessful) {

                                        onJoined?.invoke()

                                        saveCode(code)

                                        showSafeToast("Đã tham gia thử thách $code")

                                        renderCurrentChallengeState()

                                    } else {

                                        if (onInvalidCode != null) {
                                            onInvalidCode("Không thể tham gia, kiểm tra mạng rồi thử lại.")
                                        } else {
                                            showBanner("Không thể tham gia thử thách (kiểm tra mạng)")
                                            showSafeToast("Tham gia thất bại, vui lòng thử lại")
                                        }

                                    }

                                }

                        }



                        override fun onCancelled(error: DatabaseError) {

                            if (!isAdded || view == null) return

                            if (onInvalidCode != null) {
                                onInvalidCode("Lỗi kết nối, vui lòng thử lại.")
                            } else {
                                showBanner("Lỗi đọc thông tin người dùng: ${error.message}")
                                showSafeToast("Không đọc được thông tin người dùng")
                            }

                        }

                    })

            }



            override fun onCancelled(error: DatabaseError) {

                if (!isAdded || view == null) return

                if (onInvalidCode != null) {
                    onInvalidCode("Không kiểm tra được mã, kiểm tra mạng rồi thử lại.")
                } else {
                    showBanner("Không thể kiểm tra mã thử thách (kiểm tra mạng)")
                    showSafeToast("Lỗi kết nối khi tìm mã thử thách")
                }

            }

        })

    }



    fun checkInToday() {

        val code = currentCode ?: getSavedCode()

        if (code.isNullOrBlank()) {

            showSafeToast("Bạn chưa tham gia thử thách nào")

            return

        }



        val uid = auth.currentUser?.uid

        if (uid == null) {

            showSafeToast("Vui lòng đăng nhập để điểm danh")

            return

        }



        val todayKey = todayDateString()

        val dayRef = database.reference

            .child("challenges")

            .child(code)

            .child("members")

            .child(uid)

            .child("days")

            .child(todayKey)



        dayRef.addListenerForSingleValueEvent(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                if (!isAdded || view == null) return

                val alreadyChecked = snapshot.getValue(Boolean::class.java) == true

                if (alreadyChecked) {

                    showSafeToast("Bạn đã điểm danh hôm nay rồi")

                    return

                }



                dayRef.setValue(true)

                    .addOnCompleteListener { task ->

                        if (!isAdded || view == null) return@addOnCompleteListener

                        if (task.isSuccessful) {

                            showSafeToast("Điểm danh hôm nay thành công")

                        } else {

                            showBanner("Điểm danh thất bại (kiểm tra kết nối mạng)")

                            showSafeToast("Không thể điểm danh lúc này")

                        }

                    }

            }



            override fun onCancelled(error: DatabaseError) {

                if (!isAdded || view == null) return

                showBanner("Lỗi kiểm tra điểm danh: ${error.message}")

                showSafeToast("Không kiểm tra được trạng thái điểm danh")

            }

        })

    }



    private fun observeLeaderboard(code: String) {

        detachMembersListener()

        membersRef = database.reference

            .child("challenges")

            .child(code)

            .child("members")



        val listener = object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                if (!isAdded || view == null) return



                val items = mutableListOf<MemberRankItem>()

                for (memberSnap in snapshot.children) {

                    val memberUid = memberSnap.key ?: continue

                    val name = memberSnap.child("name").getValue(String::class.java) ?: "Thành viên"

                    val level = memberSnap.child("level").getValue(Int::class.java) ?: 1

                    val frame = memberSnap.child("frame").getValue(Int::class.java) ?: 0

                    val nameColor = memberSnap.child("nameColor").getValue(Int::class.java) ?: 0



                    var dayCount = 0

                    for (daySnap in memberSnap.child("days").children) {

                        val isDone = try {

                            daySnap.getValue(Boolean::class.java)

                        } catch (_: DatabaseException) {

                            null

                        }

                        if (isDone == true) {

                            dayCount++

                        }

                    }



                    items.add(

                        MemberRankItem(

                            uid = memberUid,

                            name = name,

                            level = level,

                            frame = frame,

                            nameColor = nameColor,

                            dayCount = dayCount

                        )

                    )

                }



                val sorted = items.sortedByDescending { it.dayCount }

                updateSummaryProgress(sorted)

                renderLeaderboard(sorted)

                hideBanner()

            }



            override fun onCancelled(error: DatabaseError) {

                if (!isAdded || view == null) return

                showBanner("Mất kết nối hoặc không tải được bảng xếp hạng: ${error.message}")

            }

        }



        membersListener = listener

        membersRef.addValueEventListener(listener)

    }



    private fun updateSummaryProgress(sorted: List<MemberRankItem>) {

        val myUid = auth.currentUser?.uid

        val myDays = sorted.firstOrNull { it.uid == myUid }?.dayCount

            ?: sorted.firstOrNull()?.dayCount

            ?: 0

        val total = currentTotalDays.coerceAtLeast(1)

        val clampedDays = myDays.coerceAtMost(total)

        val remaining = (total - clampedDays).coerceAtLeast(0)



        progressChallenge.max = total

        progressChallenge.progress = clampedDays

        tvDayProgress.text = "Đã đi được $clampedDays/$total ngày"

        tvDaysLeft.text = "Còn $remaining ngày"

        tvTeamMeta.text = "Mã: ${currentCode ?: ""} • ${sorted.size} thành viên"

    }



    private fun renderLeaderboard(items: List<MemberRankItem>) {

        val ctx = requireContext()

        containerLeaderboard.removeAllViews()



        if (items.isEmpty()) {

            val tvEmpty = TextView(ctx).apply {

                text = "Chưa có thành viên nào trong thử thách."

                setTextColor(Color.parseColor("#56635B"))

                textSize = 14f

            }

            containerLeaderboard.addView(tvEmpty)

            return

        }



        items.forEachIndexed { index, item ->

            val row = LinearLayout(ctx).apply {

                orientation = LinearLayout.HORIZONTAL

                gravity = Gravity.CENTER_VERTICAL

                setPadding(dp(4), dp(8), dp(4), dp(8))

            }



            val tvRank = TextView(ctx).apply {

                text = "#${index + 1}"

                setTextColor(Color.parseColor("#56635B"))

                textSize = 14f

                layoutParams = LinearLayout.LayoutParams(dp(34), LinearLayout.LayoutParams.WRAP_CONTENT)

            }



            val frameView = FrameLayout(ctx).apply {

                val lp = LinearLayout.LayoutParams(dp(44), dp(44))

                lp.marginEnd = dp(10)

                layoutParams = lp

                setPadding(dp(5), dp(5), dp(5), dp(5))

            }



            val myUid = auth.currentUser?.uid

            val avatarFile = if (item.uid == myUid) {

                File(ctx.filesDir, "avatar_${item.uid}.jpg")

            } else null

            val avatarBmp = if (avatarFile != null && avatarFile.exists() && avatarFile.length() > 0L) {

                BitmapFactory.decodeFile(avatarFile.absolutePath)

            } else null



            if (avatarBmp != null) {

                val avatarImg = ImageView(ctx).apply {

                    setImageBitmap(avatarBmp)

                    scaleType = ImageView.ScaleType.CENTER_CROP

                    setBackgroundResource(R.drawable.bg_avatar_circle_ink)

                    clipToOutline = true

                    layoutParams = FrameLayout.LayoutParams(

                        FrameLayout.LayoutParams.MATCH_PARENT,

                        FrameLayout.LayoutParams.MATCH_PARENT

                    )

                }

                frameView.addView(avatarImg)

            } else {

                val initials = item.name.trim().split(" ").filter { it.isNotEmpty() }.let { parts ->

                    when {

                        parts.isEmpty() -> "U"

                        parts.size == 1 -> parts[0].take(2).uppercase()

                        else -> "${parts.first().first()}${parts.last().first()}".uppercase()

                    }

                }

                val avatarCircle = TextView(ctx).apply {

                    text = initials

                    setTextColor(Color.WHITE)

                    textSize = 12f

                    typeface = Typeface.DEFAULT_BOLD

                    gravity = Gravity.CENTER

                    setBackgroundResource(R.drawable.bg_avatar_circle_ink)

                    layoutParams = FrameLayout.LayoutParams(

                        FrameLayout.LayoutParams.MATCH_PARENT,

                        FrameLayout.LayoutParams.MATCH_PARENT

                    )

                }

                frameView.addView(avatarCircle)

            }



            val nameView = TextView(ctx).apply {

                text = item.name

                textSize = 15f

                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

            }



            val tvDays = TextView(ctx).apply {

                text = "${item.dayCount} ngày"

                setTextColor(Color.parseColor("#13211A"))

                textSize = 14f

            }



            LevelRules.applyLook(frameView, nameView, item.frame, item.nameColor)



            row.addView(tvRank)

            row.addView(frameView)

            row.addView(nameView)

            row.addView(tvDays)

            containerLeaderboard.addView(row)

        }

    }



    private fun copyAndShareCode(code: String) {

        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        clipboard.setPrimaryClip(ClipData.newPlainText("InviteCode", code))



        val shareIntent = Intent(Intent.ACTION_SEND).apply {

            type = "text/plain"

            putExtra(Intent.EXTRA_TEXT, "Tham gia thử thách trên HabitTracker bằng mã: $code")

        }

        try {

            startActivity(Intent.createChooser(shareIntent, "Chia sẻ mã thử thách"))

        } catch (_: Exception) {

            showSafeToast("Đã sao chép mã $code")

        }

    }



    private fun showBanner(message: String) {

        if (!isAdded) return

        tvStatusBanner.text = message

        tvStatusBanner.visibility = View.VISIBLE

    }



    private fun hideBanner() {

        if (!isAdded) return

        tvStatusBanner.visibility = View.GONE

    }



    private fun detachMembersListener() {

        membersListener?.let {

            try {

                membersRef.removeEventListener(it)

            } catch (_: Exception) {

            }

        }

        membersListener = null

    }



    private fun todayDateString(): String {

        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    }



    private fun showSafeToast(message: String) {

        if (!isAdded) return

        Toast.makeText(requireContext().applicationContext, message, Toast.LENGTH_SHORT).show()

    }



    private fun dp(value: Int): Int {

        return (value * resources.displayMetrics.density).toInt()

    }



    companion object {

        private const val PREFS_NAME = "habit_prefs"

        private const val KEY_ACTIVE_CODE = "active_challenge_code"

    }

}