// File: models/Chapter.kt
package com.example.tinhhi.models

import android.os.Parcelable
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith // << Import thêm
import java.util.Date

@Parcelize
data class Chapter(
    @DocumentId
    var id: String? = null,
    var title: String = "",
    val ratingCount: Long = 0L,
    @Transient var content: String? = "",
    val averageRating: Double = 0.0,
    var chapterNumber: Long = 0,
    @ServerTimestamp
    var timestamp: Date? = null

) : Parcelable