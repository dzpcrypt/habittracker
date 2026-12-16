package com.habittracker.app.ui.auth

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.habittracker.app.R
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val edtEmail = findViewById<EditText>(R.id.edtEmail)
        val btnSendReset = findViewById<Button>(R.id.btnSendReset)
        val tvSuccessMessage = findViewById<TextView>(R.id.tvSuccessMessage)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)

        // Nút quay lại
        btnBack.setOnClickListener {
            finish()
        }

        // Chỉ bật nút "Gửi link đặt lại" khi email đúng định dạng
        edtEmail.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val email = s?.toString()?.trim().orEmpty()
                val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
                btnSendReset.isEnabled = isValid
                if (email.isNotEmpty() && !isValid) {
                    edtEmail.error = "Email không đúng định dạng"
                } else {
                    edtEmail.error = null
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Bấm gửi link đặt lại
        btnSendReset.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                edtEmail.error = "Vui lòng nhập email hợp lệ"
                return@setOnClickListener
            }
            tvSuccessMessage.visibility = View.GONE
            viewModel.sendPasswordReset(email)
        }

        // Lắng nghe StateFlow
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.resetState.collect { state ->
                    when (state) {
                        is AuthViewModel.ResetState.Idle -> {
                            progressBar.visibility = View.GONE
                        }
                        is AuthViewModel.ResetState.Loading -> {
                            progressBar.visibility = View.VISIBLE
                            btnSendReset.isEnabled = false
                        }
                        is AuthViewModel.ResetState.Success -> {
                            progressBar.visibility = View.GONE
                            btnSendReset.isEnabled = true
                            tvSuccessMessage.text = "Nếu email này đã đăng ký, link đặt lại sẽ tới trong vài phút."
                            tvSuccessMessage.visibility = View.VISIBLE
                        }
                        is AuthViewModel.ResetState.Error -> {
                            progressBar.visibility = View.GONE
                            btnSendReset.isEnabled = true
                            Toast.makeText(this@ForgotPasswordActivity, state.message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }
}
