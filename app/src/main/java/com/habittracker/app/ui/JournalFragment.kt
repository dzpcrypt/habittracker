package com.habittracker.app.ui

import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.R
import com.habittracker.app.data.JournalEntry
import com.habittracker.app.data.JournalRepository
import com.habittracker.app.ui.ImageUtils
import com.habittracker.app.ui.JournalAdapter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JournalFragment : Fragment() {

    private val repo = JournalRepository()
    private var listener: ValueEventListener? = null
    private lateinit var adapter: JournalAdapter

    private var selectedMood: Int = 0
    private var selectedMoodLabel: String = ""
    private var selectedImageFile: String? = null
    private var isSaving: Boolean = false

    private lateinit var tvSubtitle: TextView
    private lateinit var rgMood: RadioGroup
    private lateinit var etJournalNote: EditText
    private lateinit var tvCharCount: TextView
    private lateinit var btnPickImage: Button
    private lateinit var layoutImagePreview: LinearLayout
    private lateinit var ivImagePreview: ImageView
    private lateinit var btnRemoveImage: Button
    private lateinit var btnSaveJournal: Button
    private lateinit var tvEmptyJournal: TextView
    private lateinit var rvJournalHistory: RecyclerView

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            val ctx = context ?: return@registerForActivityResult
            val savedFileName = ImageUtils.saveFromUri(ctx, uri)
            if (savedFileName.isNullOrBlank()) {
                Toast.makeText(ctx, "Không đọc được ảnh", Toast.LENGTH_SHORT).show()
            } else {
                selectedImageFile = savedFileName
                showImagePreview(savedFileName)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_journal, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnBack = view.findViewById<ImageButton>(R.id.btnBack)
        tvSubtitle = view.findViewById(R.id.tvSubtitle)
        rgMood = view.findViewById(R.id.rgMood)
        etJournalNote = view.findViewById(R.id.etJournalNote)
        tvCharCount = view.findViewById(R.id.tvCharCount)
        btnPickImage = view.findViewById(R.id.btnPickImage)
        layoutImagePreview = view.findViewById(R.id.layoutImagePreview)
        ivImagePreview = view.findViewById(R.id.ivImagePreview)
        btnRemoveImage = view.findViewById(R.id.btnRemoveImage)
        btnSaveJournal = view.findViewById(R.id.btnSaveJournal)
        tvEmptyJournal = view.findViewById(R.id.tvEmptyJournal)
        rvJournalHistory = view.findViewById(R.id.rvJournalHistory)

        btnBack.setOnClickListener {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                activity?.finish()
            }
        }

        setupSubtitle()
        setupMoodGroup()
        setupNoteCounter()
        setupImageActions()
        setupRecyclerView()
        setupSaveButton()
        startListeningEntries()
    }

    private fun setupSubtitle() {
        val todayStr = formatTodayHeader()
        val habitName = arguments?.getString("HABIT_NAME")
            ?: activity?.intent?.getStringExtra("HABIT_NAME")
        tvSubtitle.text = if (!habitName.isNullOrBlank()) {
            "$todayStr · $habitName"
        } else {
            todayStr
        }
    }

    private fun setupMoodGroup() {
        rgMood.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbMood1 -> {
                    selectedMood = 1
                    selectedMoodLabel = "Rất tệ"
                }
                R.id.rbMood2 -> {
                    selectedMood = 2
                    selectedMoodLabel = "Tệ"
                }
                R.id.rbMood3 -> {
                    selectedMood = 3
                    selectedMoodLabel = "Bình thường"
                }
                R.id.rbMood4 -> {
                    selectedMood = 4
                    selectedMoodLabel = "Vui"
                }
                R.id.rbMood5 -> {
                    selectedMood = 5
                    selectedMoodLabel = "Rất vui"
                }
                else -> {
                    selectedMood = 0
                    selectedMoodLabel = ""
                }
            }
            if (btnSaveJournal.text.toString() == "Đã lưu ✓") {
                btnSaveJournal.text = "Lưu nhật ký"
            }
        }
    }

    private fun setupNoteCounter() {
        tvCharCount.text = "${etJournalNote.text.length}/500"
        etJournalNote.doAfterTextChanged { text ->
            val len = text?.length ?: 0
            tvCharCount.text = "$len/500"
            if (btnSaveJournal.text.toString() == "Đã lưu ✓") {
                btnSaveJournal.text = "Lưu nhật ký"
            }
        }
    }

    private fun setupImageActions() {
        btnPickImage.setOnClickListener {
            if (!isSaving) {
                pickImageLauncher.launch("image/*")
            }
        }

        btnRemoveImage.setOnClickListener {
            selectedImageFile = null
            layoutImagePreview.visibility = View.GONE
            ivImagePreview.setImageDrawable(null)
        }
    }

    private fun showImagePreview(fileName: String) {
        val ctx = context ?: return
        layoutImagePreview.visibility = View.VISIBLE
        val file = File(ctx.filesDir, fileName)
        val bitmap = if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        if (bitmap != null) {
            ivImagePreview.setImageBitmap(bitmap)
        } else {
            ivImagePreview.setImageDrawable(null)
            ivImagePreview.setBackgroundColor(Color.LTGRAY)
        }
    }

    private fun setupSaveButton() {
        btnSaveJournal.setOnClickListener {
            if (isSaving) return@setOnClickListener

            if (selectedMood == 0) {
                Toast.makeText(context, "Vui lòng chọn cảm xúc hôm nay", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val noteText = etJournalNote.text?.toString()?.trim().orEmpty()
            if (noteText.isEmpty() && selectedImageFile.isNullOrBlank()) {
                Toast.makeText(context, "Hãy viết vài dòng hoặc chọn ảnh", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            isSaving = true
            btnSaveJournal.isEnabled = false
            btnPickImage.isEnabled = false
            btnSaveJournal.text = "Đang lưu…"

            val entry = JournalEntry(
                mood = selectedMood,
                moodLabel = selectedMoodLabel,
                dateText = formatShortDate(),
                habitName = arguments?.getString("HABIT_NAME")
                    ?: activity?.intent?.getStringExtra("HABIT_NAME")
                    ?: "",
                text = noteText,
                imageFile = selectedImageFile
            )

            repo.save(entry) { error ->
                val ctx = context ?: return@save
                isSaving = false
                btnSaveJournal.isEnabled = true
                btnPickImage.isEnabled = true

                if (error == null) {
                    btnSaveJournal.text = "Đã lưu ✓"
                    etJournalNote.setText("")
                    rgMood.clearCheck()
                    selectedMood = 0
                    selectedMoodLabel = ""
                    selectedImageFile = null
                    layoutImagePreview.visibility = View.GONE
                    ivImagePreview.setImageDrawable(null)
                    Toast.makeText(ctx, "Đã lưu nhật ký", Toast.LENGTH_SHORT).show()
                } else {
                    btnSaveJournal.text = "Lưu nhật ký"
                    Toast.makeText(ctx, "Lưu thất bại: $error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = JournalAdapter(mutableListOf()) { item ->
            confirmDeleteEntry(item)
        }
        rvJournalHistory.layoutManager = LinearLayoutManager(context)
        rvJournalHistory.adapter = adapter
    }

    private fun startListeningEntries() {
        listener = repo.listenEntries(
            onChange = { list ->
                adapter.updateData(list)
                val isEmpty = list.isEmpty()
                tvEmptyJournal.visibility = if (isEmpty) View.VISIBLE else View.GONE
                rvJournalHistory.visibility = if (isEmpty) View.GONE else View.VISIBLE
            },
            onError = { errMsg ->
                context?.let {
                    Toast.makeText(it, "Lỗi tải nhật ký: $errMsg", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun confirmDeleteEntry(item: JournalEntry) {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Xóa nhật ký")
            .setMessage("Bạn có chắc muốn xóa mục nhật ký ngày ${item.dateText} không?")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa") { _, _ ->
                repo.delete(item.id) { err ->
                    if (err != null) {
                        Toast.makeText(ctx, "Xóa thất bại: $err", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Đã xóa nhật ký", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun formatTodayHeader(): String {
        val now = Date()
        val dayOfWeek = when (SimpleDateFormat("u", Locale.US).format(now)) {
            "1" -> "Thứ Hai"
            "2" -> "Thứ Ba"
            "3" -> "Thứ Tư"
            "4" -> "Thứ Năm"
            "5" -> "Thứ Sáu"
            "6" -> "Thứ Bảy"
            "7" -> "Chủ Nhật"
            else -> ""
        }
        val dayMonth = SimpleDateFormat("dd/MM", Locale.getDefault()).format(now)
        return if (dayOfWeek.isNotEmpty()) "$dayOfWeek, $dayMonth" else dayMonth
    }

    private fun formatShortDate(): String {
        return SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date())
    }

    override fun onDestroyView() {
        repo.removeListener(listener)
        listener = null
        super.onDestroyView()
    }
}