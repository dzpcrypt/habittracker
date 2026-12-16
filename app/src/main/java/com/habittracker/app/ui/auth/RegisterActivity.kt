package com.habittracker.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest
import com.habittracker.app.MainActivity
import com.habittracker.app.R

class RegisterActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnRegister: Button

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnRegister = findViewById(R.id.btnRegister)
        val tvGoLogin = findViewById<TextView>(R.id.tvGoLogin)

        btnRegister.setOnClickListener {
            registerWithFirebase()
        }

        tvGoLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerWithFirebase() {
        val name = etName.text.toString().trim()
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

        if (password.length < 6) {
            etPassword.error = "Mật khẩu phải có ít nhất 6 ký tự"
            etPassword.requestFocus()
            return
        }

        btnRegister.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (!task.isSuccessful) {
                    btnRegister.isEnabled = true
                    val errorMsg = when (val ex = task.exception) {
                        is FirebaseAuthUserCollisionException ->
                            "Email này đã được sử dụng cho tài khoản khác"
                        is FirebaseAuthWeakPasswordException ->
                            "Mật khẩu quá yếu, vui lòng nhập tối thiểu 6 ký tự"
                        is FirebaseAuthInvalidCredentialsException ->
                            "Định dạng email không hợp lệ"
                        is FirebaseNetworkException ->
                            "Lỗi kết nối mạng, vui lòng kiểm tra internet"
                        else ->
                            ex?.localizedMessage ?: "Đăng ký thất bại, vui lòng thử lại"
                    }
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                    return@addOnCompleteListener
                }

                val currentUser = auth.currentUser
                if (currentUser != null && name.isNotEmpty()) {
                    val profileUpdates = userProfileChangeRequest {
                        displayName = name
                    }
                    currentUser.updateProfile(profileUpdates)
                }

                btnRegister.isEnabled = true

                // Nếu team đã có SetupActivity thì mở SetupActivity, chưa có thì mở MainActivity
                val intent = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
    }
}
