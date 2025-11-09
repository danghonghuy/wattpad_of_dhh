// File mới: models/ChapterMetadata.kt
package com.example.tinhhi.models

import android.os.Parcelable
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.parcelize.Parcelize
import java.util.Date

@Parcelize
data class ChapterMetadata(
    @DocumentId
    var id: String? = null,
    var title: String = "",
    var chapterNumber: Long = 0,
    @ServerTimestamp
    var timestamp: Date? = null
    // <<< Tuyệt đối KHÔNG có trường content ở đây >>>
) : Parcelable