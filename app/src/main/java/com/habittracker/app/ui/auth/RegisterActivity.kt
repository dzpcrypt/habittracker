package com.habittracker.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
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

    private lateinit var btnBack: ImageButton
    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var tvEmailError: TextView
    private lateinit var etPassword: EditText
    private lateinit var etPassword2: EditText
    private lateinit var tvPassword2Error: TextView
    private lateinit var cbAgree: CheckBox
    private lateinit var btnRegister: Button
    private lateinit var progress: ProgressBar
    private lateinit var tvGoLogin: TextView

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        btnBack = findViewById(R.id.btnBack)
        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        tvEmailError = findViewById(R.id.tvEmailError)
        etPassword = findViewById(R.id.etPassword)
        etPassword2 = findViewById(R.id.etPassword2)
        tvPassword2Error = findViewById(R.id.tvPassword2Error)
        cbAgree = findViewById(R.id.cbAgree)
        btnRegister = findViewById(R.id.btnRegister)
        progress = findViewById(R.id.progress)
        tvGoLogin = findViewById(R.id.tvGoLogin)

        btnBack.setOnClickListener {
            finish()
        }

        tvGoLogin.setOnClickListener {
            finish()
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                tvEmailError.visibility = View.GONE
                tvPassword2Error.visibility = View.GONE
                updateRegisterButtonState()
            }
        }

        etName.addTextChangedListener(watcher)
        etEmail.addTextChangedListener(watcher)
        etPassword.addTextChangedListener(watcher)
        etPassword2.addTextChangedListener(watcher)

        cbAgree.setOnCheckedChangeListener { _, _ ->
            updateRegisterButtonState()
        }

        updateRegisterButtonState()

        btnRegister.setOnClickListener {
            registerWithFirebase()
        }
    }

    private fun updateRegisterButtonState() {
        val hasEmail = etEmail.text.toString().trim().isNotEmpty()
        val hasPassword = etPassword.text.toString().isNotEmpty()
        val hasPassword2 = etPassword2.text.toString().isNotEmpty()
        val canSubmit = hasEmail && hasPassword && hasPassword2 && cbAgree.isChecked

        btnRegister.isEnabled = canSubmit
        if (canSubmit) {
            btnRegister.setBackgroundResource(R.drawable.bg_button_primary)
        } else {
            btnRegister.setBackgroundResource(R.drawable.bg_button_disabled)
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        if (loading) {
            btnRegister.isEnabled = false
        } else {
            updateRegisterButtonState()
        }
    }

    private fun registerWithFirebase() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val password2 = etPassword2.text.toString()

        if (email.isEmpty()) {
            tvEmailError.text = "Vui lòng nhập email"
            tvEmailError.visibility = View.VISIBLE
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

        if (password2 != password) {
            tvPassword2Error.text = "Mật khẩu nhập lại không khớp"
            tvPassword2Error.visibility = View.VISIBLE
            etPassword2.requestFocus()
            return
        }

        if (!cbAgree.isChecked) {
            Toast.makeText(this, "Vui lòng đồng ý với điều khoản và chính sách quyền riêng tư", Toast.LENGTH_SHORT).show()
            cbAgree.requestFocus()
            return
        }

        setLoading(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (!task.isSuccessful) {
                    setLoading(false)
                    val errorMsg = when (val ex = task.exception) {
                        is FirebaseAuthUserCollisionException -> {
                            tvEmailError.text = "Email này đã được sử dụng"
                            tvEmailError.visibility = View.VISIBLE
                            "Email này đã được sử dụng cho tài khoản khác"
                        }
                        is FirebaseAuthWeakPasswordException ->
                            "Mật khẩu quá yếu, vui lòng nhập tối thiểu 6 ký tự"
                        is FirebaseAuthInvalidCredentialsException -> {
                            tvEmailError.text = "Định dạng email không hợp lệ"
                            tvEmailError.visibility = View.VISIBLE
                            "Định dạng email không hợp lệ"
                        }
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

                setLoading(false)

                val intent = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
    }
}
