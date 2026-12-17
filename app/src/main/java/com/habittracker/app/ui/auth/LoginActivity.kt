package com.habittracker.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.habittracker.app.MainActivity
import com.habittracker.app.R

class LoginActivity : AppCompatActivity() {

    private lateinit var btnFillDemo: Button
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnToggleEye: ImageButton
    private lateinit var tvForgot: TextView
    private lateinit var tvError: TextView
    private lateinit var btnLogin: Button
    private lateinit var progress: ProgressBar
    private lateinit var tvGoRegister: TextView

    private var isPasswordVisible = false
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        btnFillDemo = findViewById(R.id.btnFillDemo)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnToggleEye = findViewById(R.id.btnToggleEye)
        tvForgot = findViewById(R.id.tvForgot)
        tvError = findViewById(R.id.tvError)
        btnLogin = findViewById(R.id.btnLogin)
        progress = findViewById(R.id.progress)
        tvGoRegister = findViewById(R.id.tvGoRegister)

        btnFillDemo.setOnClickListener {
            etEmail.setText("test@habit.com")
            etPassword.setText("123456")
            etEmail.error = null
            etPassword.error = null
            hideError()
        }

        btnToggleEye.setOnClickListener {
            togglePasswordVisibility()
        }

        tvForgot.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java).apply {
                putExtra("email", etEmail.text.toString().trim())
            }
            startActivity(intent)
        }

        tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        btnLogin.setOnClickListener {
            loginWithFirebase()
        }
    }

    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible
        val cursorPos = etPassword.selectionEnd.coerceAtLeast(0)

        if (isPasswordVisible) {
            etPassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            btnToggleEye.contentDescription = "Ẩn mật khẩu"
        } else {
            etPassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            btnToggleEye.contentDescription = "Hiện mật khẩu"
        }

        etPassword.setSelection(cursorPos.coerceAtMost(etPassword.text.length))
    }

    private fun showError(message: String) {
        tvError.text = message
        tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        tvError.text = ""
        tvError.visibility = View.GONE
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        progress.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun loginWithFirebase() {
        hideError()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (email.isEmpty()) {
            etEmail.error = "Vui lòng nhập email"
            etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Vui lòng nhập mật khẩu"
            etPassword.requestFocus()
            return
        }

        setLoading(true)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                setLoading(false)

                if (task.isSuccessful) {
                    val intent = Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                } else {
                    val errorMsg = when (val ex = task.exception) {
                        is FirebaseAuthInvalidCredentialsException ->
                            "Email hoặc mật khẩu không đúng"
                        is FirebaseAuthInvalidUserException ->
                            "Tài khoản không tồn tại hoặc đã bị vô hiệu hóa"
                        is FirebaseNetworkException ->
                            "Lỗi kết nối mạng, vui lòng kiểm tra internet"
                        else ->
                            ex?.localizedMessage ?: "Đăng nhập thất bại, vui lòng thử lại"
                    }
                    showError(errorMsg)
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                }
            }
    }
}
