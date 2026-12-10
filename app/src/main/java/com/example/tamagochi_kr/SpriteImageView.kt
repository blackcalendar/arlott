package com.example.tamagochi_kr

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.RectF
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView

/** Scales the visible part of artwork that was exported on a larger transparent canvas. */
class SpriteImageView(context: Context, attrs: AttributeSet) : AppCompatImageView(context, attrs) {
    private val source = (tag as? String)?.split(',')?.mapNotNull(String::toFloatOrNull)
        ?.takeIf { it.size == 4 }
        ?.let { RectF(it[0], it[1], it[2], it[3]) }
    private val destination = RectF()
    private val cropFit = if (scaleType == ScaleType.FIT_XY) Matrix.ScaleToFit.FILL
        else Matrix.ScaleToFit.CENTER

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val crop = source ?: return
        scaleType = ScaleType.MATRIX
        val matrix = Matrix()
        matrix.setRectToRect(crop, RectF(0f, 0f, w.toFloat(), h.toFloat()), cropFit)
        matrix.mapRect(destination, crop)
        imageMatrix = matrix
    }

    override fun onDraw(canvas: Canvas) {
        if (source == null) {
            super.onDraw(canvas)
            return
        }
        val checkpoint = canvas.save()
        canvas.clipRect(destination)
        super.onDraw(canvas)
        canvas.restoreToCount(checkpoint)
    }
}
