package com.example.tinhhi // Thay bằng package của bạn

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {

    const val PREFS_NAME = "theme_prefs"
    const val KEY_THEME = "prefs_theme_key"

    // Thêm key cho các cài đặt mới
    const val KEY_DYNAMIC_COLOR = "prefs_dynamic_color_key" // Bật/tắt màu động (Material You)
    const val KEY_PRIMARY_COLOR = "prefs_primary_color_key" // Màu tùy chỉnh

    // Các giá trị cho chế độ Sáng/Tối/Hệ thống
    const val LIGHT_MODE = "light"
    const val DARK_MODE = "dark"
    const val SYSTEM_MODE = "system"

    private fun getPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Lưu chế độ theme được chọn vào SharedPreferences
     */
    fun saveTheme(context: Context, theme: String) {
        getPreferences(context).edit().putString(KEY_THEME, theme).apply()
    }

    /**
     * Áp dụng theme đã lưu cho toàn bộ ứng dụng
     */
    fun applyTheme(context: Context) {
        val savedTheme = getPreferences(context).getString(KEY_THEME, SYSTEM_MODE)
        when (savedTheme) {
            LIGHT_MODE -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            DARK_MODE -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }
}