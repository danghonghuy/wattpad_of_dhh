import android.content.Context
import com.example.tinhhi.core.Item
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

object ItemDatabase {
    private var items: Map<String, Item> = emptyMap()

    // Hàm này sẽ được gọi một lần khi game khởi động
    fun loadItemsFromAssets(context: Context) {
        if (items.isNotEmpty()) return // Chỉ load một lần

        val jsonString = context.assets.open("database/items.json").bufferedReader().use { it.readText() }
        val itemList = Json { ignoreUnknownKeys = true }.decodeFromString<List<Item>>(jsonString)

        // Chuyển từ List thành Map để truy cập nhanh hơn bằng ID
        items = itemList.associateBy { it.id }
    }

    fun getItem(itemId: String?): Item? {
        if (itemId == null) return null
        return items[itemId]
    }
}