package com.habittracker.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.habittracker.app.R

class ChangePasswordActivity : AppCompatActivity() {

    private lateinit var etOldPassword: EditText
    private lateinit var etNewPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnConfirmChange: Button
    private lateinit var progress: ProgressBar

    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_change_password)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.changePasswordRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        etOldPassword = findViewById(R.id.etOldPassword)
        etNewPassword = findViewById(R.id.etNewPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnConfirmChange = findViewById(R.id.btnConfirmChange)
        progress = findViewById(R.id.progress)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        btnConfirmChange.setOnClickListener { changePassword() }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnConfirmChange.isEnabled = !loading
    }

    private fun changePassword() {
        val oldPw = etOldPassword.text.toString()
        val newPw = etNewPassword.text.toString()
        val confirmPw = etConfirmPassword.text.toString()

        if (oldPw.isEmpty()) {
            etOldPassword.error = "Vui lòng nhập mật khẩu cũ"
            etOldPassword.requestFocus()
            return
        }
        if (newPw.length < 6) {
            etNewPassword.error = "Mật khẩu mới phải có ít nhất 6 ký tự"
            etNewPassword.requestFocus()
            return
        }
        if (newPw == oldPw) {
            etNewPassword.error = "Mật khẩu mới phải khác mật khẩu cũ"
            etNewPassword.requestFocus()
            return
        }
        if (confirmPw != newPw) {
            etConfirmPassword.error = "Mật khẩu nhập lại không khớp"
            etConfirmPassword.requestFocus()
            return
        }

        val user = auth.currentUser
        val email = user?.email
        if (user == null || email.isNullOrBlank()) {
            Toast.makeText(this, "Vui lòng đăng nhập lại trước khi đổi mật khẩu", Toast.LENGTH_LONG).show()
            return
        }

        setLoading(true)
        // Bước 1: Xác thực lại mật khẩu cũ với Firebase Auth (A15.2)
        val credential = EmailAuthProvider.getCredential(email, oldPw)
        user.reauthenticate(credential).addOnCompleteListener(this) { reauthTask ->
            if (!reauthTask.isSuccessful) {
                setLoading(false)
                val msg = when (reauthTask.exception) {
                    is FirebaseAuthInvalidCredentialsException -> "Mật khẩu cũ không đúng"
                    is FirebaseNetworkException -> "Lỗi kết nối mạng, vui lòng kiểm tra internet"
                    else -> "Mật khẩu cũ không đúng hoặc không thể xác thực"
                }
                etOldPassword.error = msg
                etOldPassword.requestFocus()
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }

            // Bước 2: Cập nhật mật khẩu mới rồi đăng xuất về màn Đăng nhập
            user.updatePassword(newPw).addOnCompleteListener(this) { updateTask ->
                setLoading(false)
                if (!updateTask.isSuccessful) {
                    val msg = when (updateTask.exception) {
                        is FirebaseNetworkException -> "Lỗi kết nối mạng, vui lòng thử lại"
                        else -> updateTask.exception?.localizedMessage ?: "Đổi mật khẩu thất bại"
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    return@addOnCompleteListener
                }

                Toast.makeText(
                    this,
                    "Đổi mật khẩu thành công! Vui lòng đăng nhập lại bằng mật khẩu mới.",
                    Toast.LENGTH_LONG
                ).show()
                auth.signOut()
                val intent = Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
        }
    }
}
