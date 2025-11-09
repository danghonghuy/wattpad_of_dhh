// File LoginActivity.kt của bạn PHẢI bắt đầu bằng dòng này
package com.example.tinhhi

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tinhhi.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    companion object {
        private const val TAG = "AdminLoginActivity"
    }
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Kiểm tra nếu ID của item được chọn là nút "home" (nút back của toolbar)
        if (item.itemId == android.R.id.home) {
            finish() // Đóng Activity hiện tại và quay về màn hình trước đó
            return true
        }
        return super.onOptionsItemSelected(item)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar) // Thiết lập toolbar làm ActionBar
        supportActionBar?.setDisplayHomeAsUpEnabled(true) // Hiển thị nút back (mũi tên)
        auth = FirebaseAuth.getInstance()

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (validateInput(email, password)) {
                performAdminLogin(email, password)
            }
        }
    }

    // Rất quan trọng: Đăng xuất mọi tài khoản cũ khi màn hình này bắt đầu
    // để đảm bảo an toàn, buộc admin phải nhập lại thông tin.
    override fun onStart() {
        super.onStart()
        auth.signOut()
    }

    private fun validateInput(email: String, password: String): Boolean {
        binding.tilEmail.error = null
        binding.tilPassword.error = null

        if (email.isEmpty()) {
            binding.tilEmail.error = "Email không được để trống"
            binding.etEmail.requestFocus()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Định dạng email không hợp lệ"
            binding.etEmail.requestFocus()
            return false
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = "Mật khẩu không được để trống"
            binding.etPassword.requestFocus()
            return false
        }

        return true
    }

    private fun performAdminLogin(email: String, password: String) {
        toggleLoading(true)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                toggleLoading(false)

                if (task.isSuccessful) {
                    navigateToDashboard()
                } else {
                    handleLoginFailure(task.exception)
                }
            }
    }

    private fun handleLoginFailure(exception: Exception?) {
        val errorMessage = when (exception) {
            is FirebaseAuthInvalidUserException -> "Tài khoản admin này không tồn tại."
            is FirebaseAuthInvalidCredentialsException -> "Sai mật khẩu admin."
            else -> "Đăng nhập thất bại. Kiểm tra kết nối mạng."
        }
        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
    }

    private fun navigateToDashboard() {
        Toast.makeText(this, "Đăng nhập admin thành công!", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, AdminDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun toggleLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !isLoading
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
    }
}