package com.habittracker.app.data.repository

import com.google.firebase.auth.FirebaseAuth

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun sendPasswordReset(
        email: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    val errorMessage = task.exception?.localizedMessage
                        ?: "Không thể gửi link đặt lại mật khẩu"
                    onResult(false, errorMessage)
                }
            }
    }

    fun logout() {
        auth.signOut()
    }
}
