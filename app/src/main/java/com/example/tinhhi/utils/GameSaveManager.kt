package com.example.tinhhi.utils

import android.content.Context
import com.example.tinhhi.models.AdvancedGameState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Quản lý việc lưu và tải trạng thái game vào một file JSON.
 * Đây là một 'object' (Singleton) để có thể gọi từ bất cứ đâu.
 */
object GameSaveManager {

    private const val SAVE_FILE_NAME = "gamestate.json"

    /**
     * Lưu trạng thái game hiện tại vào file JSON.
     * @param context Context của Activity/Application để biết nơi lưu file.
     * @param gameState Đối tượng trạng thái game cần lưu.
     */
    fun saveGame(context: Context, gameState: AdvancedGameState) {
        try {
            // Chuyển đối tượng gameState thành một chuỗi JSON
            val jsonString = Json.encodeToString(gameState)

            // Lấy đường dẫn tới file lưu trữ nội bộ của app
            val file = File(context.filesDir, SAVE_FILE_NAME)

            // Ghi chuỗi JSON vào file
            file.writeText(jsonString)

            println("Game đã được lưu thành công vào: ${file.absolutePath}")

        } catch (e: IOException) {
            e.printStackTrace()
            println("Lỗi: Không thể lưu game.")
        }
    }

    /**
     * Tải trạng thái game từ file JSON.
     * @param context Context của Activity/Application.
     * @return Đối tượng AdvancedGameState nếu có file save, hoặc null nếu không có.
     */
    fun loadGame(context: Context): AdvancedGameState? {
        val file = File(context.filesDir, SAVE_FILE_NAME)

        // Kiểm tra xem file save có tồn tại không
        if (!file.exists()) {
            println("Không tìm thấy file save.")
            return null
        }

        return try {
            // Đọc toàn bộ nội dung file
            val jsonString = file.readText()

            // Chuyển đổi chuỗi JSON ngược lại thành đối tượng GameState
            val gameState = Json.decodeFromString<AdvancedGameState>(jsonString)

            println("Game đã được tải thành công!")
            gameState

        } catch (e: Exception) { // Bắt tất cả các lỗi (file hỏng, đọc lỗi...)
            e.printStackTrace()
            println("Lỗi: Không thể tải game, file có thể đã bị hỏng.")
            return null
        }
    }
    fun hasSaveFile(context: Context): Boolean {
        val file = File(context.filesDir, SAVE_FILE_NAME)
        return file.exists()
    }

    /**
     * Xóa file save game.
     * @param context Context của Activity/Application.
     */
    fun deleteGame(context: Context): Boolean {
        val file = File(context.filesDir, SAVE_FILE_NAME)
        if (file.exists()) {
            println("Đã xóa file save.")
            return file.delete()
        }
        return false
    }
}