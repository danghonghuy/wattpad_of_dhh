package com.example.tinhhi.models

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class StoryCollection(
    var id: String = "",
    val title: String = "",
    val coverImageBase64: String = "",

    val storyIds: List<String> = emptyList(),
    @ServerTimestamp
    val timestamp: Date? = null
)