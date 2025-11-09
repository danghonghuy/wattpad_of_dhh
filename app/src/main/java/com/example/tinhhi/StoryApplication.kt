package com.example.tinhhi

import android.app.Application

class StoryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Chỉ áp dụng chế độ Sáng/Tối/Hệ thống ở đây.
        ThemeManager.applyTheme(this)    }
}