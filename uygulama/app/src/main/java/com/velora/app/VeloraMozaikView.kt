package com.velora.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.min
import kotlin.math.sin


class VeloraMozaikView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val sheets = listOf(
        BitmapFactory.decodeResource(resources, R.drawable.velora_bakim_mozaik),
        BitmapFactory.decodeResource(resources, R.drawable.velora_bakim_mozaik_iki)
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()
    private val target = RectF()
    private val source = Rect()
    private val density = resources.displayMetrics.density
    private var phase = 0f
    private var animation: ValueAnimator? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncAnimation()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (isAttachedToWindow) syncAnimation()
    }

    override fun onDetachedFromWindow() {
        animation?.cancel()
        animation = null
        super.onDetachedFromWindow()
    }

    private fun syncAnimation() {
        val enabled = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
        if (!enabled || windowVisibility != VISIBLE || !isAttachedToWindow) {
            animation?.cancel()
            animation = null
            return
        }
        if (animation != null) return
        animation = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 5000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val gap = 8f * density
        val safe = 6f * density
        fun sizeFor(c: Int): Float = min(
            (width - safe * 2 - gap * (c - 1)) / c,
            (height - safe * 2 - gap * (12 / c - 1)) / (12 / c)
        )
        val columns = listOf(2, 3, 4, 6).maxByOrNull { sizeFor(it) } ?: 3
        val rows = 12 / columns
        val side = sizeFor(columns)
        if (side < 2f) return
        val left = (width - (side * columns + gap * (columns - 1))) / 2f
        val top = (height - (side * rows + gap * (rows - 1))) / 2f
        for (i in 0 until 12) {
            val bitmap = sheets[i % 2] ?: continue
            val cell = i / 2
            val cellW = bitmap.width / 3
            val cellH = bitmap.height / 2
            val shift = sin(phase * 2.0 * Math.PI + i * 0.94).toFloat() * 4f * density
            val x = left + (i % columns) * (side + gap)
            val y = top + (i / columns) * (side + gap) + shift
            target.set(x, y, x + side, y + side)
            source.set((cell % 3) * cellW + 1, (cell / 3) * cellH + 1,
                (cell % 3 + 1) * cellW - 1, (cell / 3 + 1) * cellH - 1)
            clip.reset()
            val radius = min(18f * density, side * 0.17f)
            clip.addRoundRect(target, radius, radius, Path.Direction.CW)
            val saved = canvas.save()
            canvas.clipPath(clip)
            canvas.drawBitmap(bitmap, source, target, paint)
            canvas.restoreToCount(saved)
        }
    }
}
