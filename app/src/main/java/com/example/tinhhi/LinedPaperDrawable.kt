// File: com/example/tinhhi/LinedPaperDrawable.kt

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.core.graphics.alpha

class LinedPaperDrawable(
    lineColor: Int,
    strokeWidth: Float,
    private val lineHeight: Int
) : Drawable() {

    // Thêm thuộc tính này để điều khiển vị trí bắt đầu vẽ
    var startOffsetY: Float = 0f

    private val paint = Paint().apply {
        color = lineColor
        isAntiAlias = true
        this.strokeWidth = strokeWidth
    }

    override fun draw(canvas: Canvas) {
        val bounds: Rect = bounds

        // Bắt đầu vẽ từ vị trí Y được tính toán động, thay vì số cứng 23f
        var y = bounds.top + startOffsetY

        while (y < bounds.bottom) {
            canvas.drawLine(
                bounds.left.toFloat(),
                y,
                bounds.right.toFloat(),
                y,
                paint
            )
            y += lineHeight
        }
    }

    // Các phương thức còn lại không thay đổi
    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int {
        return when (paint.color.alpha) {
            255 -> PixelFormat.OPAQUE
            0 -> PixelFormat.TRANSPARENT
            else -> PixelFormat.TRANSLUCENT
        }
    }
}