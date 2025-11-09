package com.example.tinhhi.adapters

import android.content.Context
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tinhhi.R

class ChapterSpinnerAdapter(
    context: Context,
    private val chapterTitles: List<String>
) : ArrayAdapter<String>(context, R.layout.spinner_selected_item, chapterTitles) {

    private var currentChapterIndex = -1

    init {
        setDropDownViewResource(R.layout.spinner_dropdown_item)
    }

    fun setCurrentChapterIndex(index: Int) {
        currentChapterIndex = index
        notifyDataSetChanged()
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = super.getDropDownView(position, convertView, parent) as TextView

        if (position == currentChapterIndex) {
            view.setTextColor(ContextCompat.getColor(context, R.color.md_theme_primary))
            view.setTypeface(null, Typeface.BOLD)
        } else {
            view.setTextColor(ContextCompat.getColor(context, R.color.md_theme_onSurface))
            view.setTypeface(null, Typeface.NORMAL)
        }

        return view
    }
}