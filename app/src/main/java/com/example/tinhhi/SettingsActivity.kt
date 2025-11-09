package com.example.tinhhi // Thay bằng package của bạn

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tinhhi.databinding.ActivitySettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Khởi tạo SharedPreferences thông qua ThemeManager
        prefs = getSharedPreferences(ThemeManager.PREFS_NAME, Context.MODE_PRIVATE)

        setupToolbar()
        loadCurrentSettings()
        setupListeners()
    }

    /**
     * Sử dụng MaterialToolbar chuẩn, không dùng TextView nữa
     */
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarSettings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
    }

    /**
     * Xử lý sự kiện khi nhấn nút "Back" trên toolbar
     */
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    /**
     * Tải các cài đặt hiện tại từ SharedPreferences và cập nhật giao diện
     */
    private fun loadCurrentSettings() {
        // 1. Tải và hiển thị chế độ theme hiện tại
        updateThemeSummary()

        // 2. Tải và hiển thị cài đặt màu động (Material You)
        // Chỉ hiển thị tùy chọn này trên Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.switchDynamicColor.visibility = View.VISIBLE
            val isDynamicColorEnabled = prefs.getBoolean(ThemeManager.KEY_DYNAMIC_COLOR, true)
            binding.switchDynamicColor.isChecked = isDynamicColorEnabled
            // Tắt/mở mục chọn màu tùy chỉnh dựa trên switch
            binding.settingPrimaryColor.isEnabled = !isDynamicColorEnabled
            binding.btnResetDynamicColor.isEnabled = !isDynamicColorEnabled

        } else {
            binding.switchDynamicColor.visibility = View.GONE
            binding.settingPrimaryColor.isEnabled = true
            binding.btnResetDynamicColor.isEnabled = true
        }

        // 3. Tải và hiển thị màu chủ đạo hiện tại
        updatePrimaryColorPreview()
    }

    /**
     * Cài đặt các listener cho các thành phần UI
     */
    private fun setupListeners() {
        // Listener cho mục chọn Theme
        binding.settingAppTheme.setOnClickListener {
            showThemeSelectionDialog()
        }

        // Listener cho Switch bật/tắt màu động (Material You)
        binding.switchDynamicColor.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(ThemeManager.KEY_DYNAMIC_COLOR, isChecked).apply()
            // Tắt/mở mục chọn màu tùy chỉnh dựa trên switch
            binding.settingPrimaryColor.isEnabled = !isChecked
            binding.btnResetDynamicColor.isEnabled = !isChecked
            // Yêu cầu Activity khởi động lại để áp dụng màu mới
            recreate()
        }

        // Listener cho mục chọn màu chủ đạo
        binding.settingPrimaryColor.setOnClickListener {
            // TODO: Mở một Dialog chọn màu (Color Picker Dialog)
            // Tạm thời hiển thị Toast
            MaterialAlertDialogBuilder(this)
                .setTitle("Thông báo")
                .setMessage("Tính năng chọn màu sẽ được thêm vào trong bản cập nhật sau.")
                .setPositiveButton("OK", null)
                .show()
        }

        // Listener cho nút reset màu
        binding.btnResetDynamicColor.setOnClickListener {
            // Xóa cài đặt màu đã lưu
            prefs.edit().remove(ThemeManager.KEY_PRIMARY_COLOR).apply()
            updatePrimaryColorPreview() // Cập nhật lại UI
            // Yêu cầu khởi động lại Activity để áp dụng theme mặc định
            recreate()
        }
    }

    /**
     * Hiển thị Dialog để người dùng chọn Theme (Sáng/Tối/Hệ thống)
     */
    private fun showThemeSelectionDialog() {
        val themes = arrayOf("Sáng", "Tối", "Theo hệ thống")
        val themeValues = arrayOf(ThemeManager.LIGHT_MODE, ThemeManager.DARK_MODE, ThemeManager.SYSTEM_MODE)

        val currentTheme = prefs.getString(ThemeManager.KEY_THEME, ThemeManager.SYSTEM_MODE)
        var checkedItem = themeValues.indexOf(currentTheme)
        if (checkedItem == -1) checkedItem = 2 // Mặc định là hệ thống

        MaterialAlertDialogBuilder(this)
            .setTitle("Chọn giao diện")
            .setSingleChoiceItems(themes, checkedItem) { dialog, which ->
                val selectedTheme = themeValues[which]
                ThemeManager.saveTheme(this, selectedTheme)
                ThemeManager.applyTheme(this)
                updateThemeSummary() // Cập nhật text tóm tắt
                dialog.dismiss()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    /**
     * Cập nhật Text tóm tắt cho mục chọn Theme
     */
    private fun updateThemeSummary() {
        val savedTheme = prefs.getString(ThemeManager.KEY_THEME, ThemeManager.SYSTEM_MODE)
        binding.tvCurrentThemeSummary.text = when (savedTheme) {
            ThemeManager.LIGHT_MODE -> "Sáng"
            ThemeManager.DARK_MODE -> "Tối"
            else -> "Theo hệ thống"
        }
    }

    /**
     * Cập nhật màu sắc cho ô xem trước (preview) và text tóm tắt
     */
    private fun updatePrimaryColorPreview() {
        // Lấy màu đã lưu, nếu không có thì dùng màu mặc định của theme (?attr/colorPrimary)
        val defaultColor = ContextCompat.getColor(this, R.color.colorPrimaryDefault)
        val savedColor = prefs.getInt(ThemeManager.KEY_PRIMARY_COLOR, defaultColor)

        if (savedColor == defaultColor) {
            binding.tvCurrentColorSummary.text = "Mặc định"
            // Khi ở chế độ mặc định, lấy màu từ theme hiện tại
            binding.viewDynamicColorPreview.setBackgroundColor(getThemeColor(com.google.android.material.R.attr.colorPrimary))
        } else {
            binding.tvCurrentColorSummary.text = String.format("#%06X", 0xFFFFFF and savedColor)
            binding.viewDynamicColorPreview.setBackgroundColor(savedColor)
        }
    }

    /**
     * Helper function to get a color from the current theme attribute
     */
    private fun getThemeColor(attrId: Int): Int {
        val typedArray = theme.obtainStyledAttributes(intArrayOf(attrId))
        val color = typedArray.getColor(0, 0)
        typedArray.recycle()
        return color
    }
}