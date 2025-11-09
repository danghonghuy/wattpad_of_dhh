package com.example.tinhhi.models

// Lớp này định nghĩa mọi thứ có thể hiển thị trên màn hình chính
sealed class DisplayableItem {
    // Đại diện cho một dòng chứa danh sách các bộ truyện
    data class CollectionRow(val collections: List<StoryCollection>) : DisplayableItem()

    // <<< THÊM MỚI: Dòng này đại diện cho hàng ngang chứa các truyện thịnh hành >>>
    data class TrendingRow(val stories: List<Story>) : DisplayableItem()

    // Đại diện cho tiêu đề "Tất cả truyện"
    object AllStoriesHeader : DisplayableItem()

    // Đại diện cho một ô truyện lẻ
    data class StoryItem(val story: Story) : DisplayableItem()
}