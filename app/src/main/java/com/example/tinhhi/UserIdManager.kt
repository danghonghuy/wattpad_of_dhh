package com.example.tinhhi

import android.content.Context
import java.util.UUID

object UserIdManager {

    private const val PREFS_NAME = "AppUserPrefs"
    private const val KEY_USER_ID = "anonymous_user_id"

    // Hàm này sẽ trả về ID của người dùng.
    // Nếu chưa có, nó sẽ tạo mới và lưu lại.
    fun getUserId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var id = prefs.getString(KEY_USER_ID, null)

        if (id.isNullOrEmpty()) {
            id = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_USER_ID, id).apply()
        }
        return id
    }
}