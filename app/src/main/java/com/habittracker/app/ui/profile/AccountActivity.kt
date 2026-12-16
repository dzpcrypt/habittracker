package com.habittracker.app.ui.profile

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.habittracker.app.R
import com.habittracker.app.ui.auth.ForgotPasswordActivity
import com.habittracker.app.ui.auth.LoginActivity
import java.io.File

class AccountActivity : AppCompatActivity() {

    private lateinit var ivAccountAvatar: ImageView
    private lateinit var tvAccountInitials: TextView
    private lateinit var etDisplayName: EditText
    private lateinit var etEmailReadOnly: EditText

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // Đổi ảnh đại diện: GetContent() -> lưu cục bộ avatar.jpg (C8) -> hiển thị lại ảnh
    private val pickAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val outFile = avatarFileForCurrentUser()
            contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            renderAvatar(etDisplayName.text.toString().ifBlank { "Người dùng" })
            Toast.makeText(this, "Đã cập nhật ảnh đại diện trên máy này", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        ivAccountAvatar = findViewById(R.id.ivAccountAvatar)
        tvAccountInitials = findViewById(R.id.tvAccountInitials)
        val btnChangeAvatar = findViewById<Button>(R.id.btnChangeAvatar)
        etDisplayName = findViewById(R.id.etDisplayName)
        etEmailReadOnly = findViewById(R.id.etEmailReadOnly)
        val btnSaveChanges = findViewById<Button>(R.id.btnSaveChanges)
        val rowChangePassword = findViewById<View>(R.id.rowChangePassword)
        val btnDeleteAccount = findViewById<Button>(R.id.btnDeleteAccount)

        val currentUser = auth.currentUser
        val currentName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Minh Anh"
        val currentEmail = currentUser?.email ?: "minhanh@gmail.com"

        etDisplayName.setText(currentName)
        etEmailReadOnly.setText(currentEmail)
        renderAvatar(currentName)

        btnBack.setOnClickListener { finish() }

        btnChangeAvatar.setOnClickListener {
            pickAvatarLauncher.launch("image/*")
        }

        btnSaveChanges.setOnClickListener {
            saveDisplayName()
        }

        rowChangePassword.setOnClickListener {
            val emailToSend = etEmailReadOnly.text.toString().trim()
            val intent = Intent(this, ForgotPasswordActivity::class.java).apply {
                putExtra("email", emailToSend)
            }
            startActivity(intent)
        }

        btnDeleteAccount.setOnClickListener {
            showDeleteConfirmDialog()
        }
    }

    private fun saveDisplayName() {
        val newName = etDisplayName.text.toString().trim()
        if (newName.isEmpty()) {
            etDisplayName.error = "Tên hiển thị không được để trống"
            etDisplayName.requestFocus()
            return
        }

        val user = auth.currentUser
        renderAvatar(newName)

        if (user == null) {
            Toast.makeText(this, "Đã lưu tên hiển thị cục bộ", Toast.LENGTH_SHORT).show()
            return
        }

        val profileUpdates = userProfileChangeRequest {
            displayName = newName
        }

        user.updateProfile(profileUpdates)
            .addOnCompleteListener { authTask ->
                if (!authTask.isSuccessful) {
                    Toast.makeText(this, "Không cập nhật được tên hồ sơ", Toast.LENGTH_SHORT).show()
                    return@addOnCompleteListener
                }

                FirebaseDatabase.getInstance().reference
                    .child("users")
                    .child(user.uid)
                    .child("name")
                    .setValue(newName)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Đã lưu thay đổi", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Lỗi lưu tên lên máy chủ", Toast.LENGTH_SHORT).show()
                    }
            }
    }

    private fun showDeleteConfirmDialog() {
        AlertDialog.Builder(this)
            .setTitle("Xóa tài khoản")
            .setMessage("Xóa tài khoản sẽ xóa vĩnh viễn thói quen, lịch sử và nhật ký trên máy chủ. Bạn có chắc muốn xóa?")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa tài khoản") { _, _ ->
                deleteUserDataAndAccount()
            }
            .show()
    }

    private fun deleteUserDataAndAccount() {
        val user = auth.currentUser
        if (user == null) {
            goToLogin()
            return
        }

        val uid = user.uid
        val rootRef = FirebaseDatabase.getInstance().reference
        val targets = listOf("users/$uid", "habits/$uid", "logs/$uid", "journals/$uid")
        var doneCount = 0
        var failed = false

        targets.forEach { path ->
            rootRef.child(path).removeValue()
                .addOnCompleteListener { task ->
                    if (!task.isSuccessful && !failed) {
                        failed = true
                        Toast.makeText(
                            this,
                            "Không thể xóa dữ liệu máy chủ. Vui lòng thử lại.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@addOnCompleteListener
                    }
                    doneCount++
                    if (doneCount == targets.size && !failed) {
                        deleteFirebaseAuthAccount(user)
                    }
                }
        }
    }

    private fun deleteFirebaseAuthAccount(user: FirebaseUser) {
        user.delete()
            .addOnSuccessListener {
                goToLogin()
            }
            .addOnFailureListener { e ->
                if (e is FirebaseAuthRecentLoginRequiredException) {
                    Toast.makeText(
                        this,
                        "Vì bảo mật, hãy đăng xuất rồi đăng nhập lại trước khi xóa tài khoản",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        e.localizedMessage ?: "Xóa tài khoản thất bại",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun avatarFileForCurrentUser(): File {
        val uid = auth.currentUser?.uid ?: "guest"
        return File(filesDir, "avatar_$uid.jpg")
    }

    private fun renderAvatar(name: String) {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val initials = when {
            words.isEmpty() -> "U"
            words.size == 1 -> words.first().take(2).uppercase()
            else -> "${words.first().first()}${words.last().first()}".uppercase()
        }
        tvAccountInitials.text = initials

        val avatarFile = avatarFileForCurrentUser()
        val bmp = if (avatarFile.exists() && avatarFile.length() > 0L) {
            BitmapFactory.decodeFile(avatarFile.absolutePath)
        } else null
        if (bmp != null) {
            ivAccountAvatar.setImageBitmap(bmp)
            ivAccountAvatar.visibility = View.VISIBLE
            tvAccountInitials.visibility = View.GONE
        } else {
            ivAccountAvatar.visibility = View.GONE
            tvAccountInitials.visibility = View.VISIBLE
        }
    }
}
