package com.example.tinhhi.models

import android.os.Parcelable

import com.google.firebase.firestore.ServerTimestamp
import kotlinx.parcelize.Parcelize
import java.util.Date

@Parcelize
data class Story(
    val id: String = "",
    val title: String = "",
    val coverImageBase64: String = "",
    val chapterCount: Long = 0,
    val averageRating: Double = 0.0,
    @ServerTimestamp
    val timestamp: Date? = null,


    val viewCount: Long = 0,
    val isFeatured: Boolean = false
) : Parcelable