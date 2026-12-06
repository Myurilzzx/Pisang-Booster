package com.banana.booster.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.min

class BananaLogoView(ctx: Context) : View(ctx) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF4C832.toInt()
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3A2B16.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val k = s / 24f
        strokePaint.strokeWidth = (1.6f * k).coerceAtLeast(1.5f)

        path.reset()
        path.moveTo(5.2f * k, 4.4f * k)
        path.cubicTo(4.0f * k, 13.5f * k, 10.5f * k, 20.0f * k, 19.6f * k, 18.8f * k)
        path.cubicTo(13.8f * k, 16.5f * k, 9.6f * k, 11.2f * k, 7.6f * k, 5.2f * k)
        path.close()

        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
        canvas.drawLine(6.2f * k, 4.6f * k, 4.0f * k, 2.5f * k, strokePaint)
    }
}

class TabIconView(
    ctx: Context,
    private val tabId: String,
    private var tint: Int
) : View(ctx) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.FILL
    }
    private val path = Path()
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val k = s / 24f
        val ox = (width - s) / 2f
        val oy = (height - s) / 2f
        stroke.strokeWidth = (2.0f * k).coerceAtLeast(1.6f)
        stroke.color = tint
        fill.color = tint

        when (tabId) {
            "booster" -> {
                path.reset()
                path.moveTo(ox + 5.5f * k, oy + 4.5f * k)
                path.cubicTo(ox + 4.3f * k, oy + 13.5f * k, ox + 10.5f * k, oy + 19.8f * k, ox + 19.5f * k, oy + 18.6f * k)
                path.cubicTo(ox + 13.8f * k, oy + 16.3f * k, ox + 9.6f * k, oy + 11.2f * k, ox + 7.7f * k, oy + 5.2f * k)
                path.close()
                canvas.drawPath(path, stroke)
                canvas.drawLine(ox + 6.3f * k, oy + 4.6f * k, ox + 4.2f * k, oy + 2.6f * k, stroke)
            }
            "music" -> {
                path.reset()
                path.moveTo(ox + 9f * k, oy + 17.5f * k)
                path.lineTo(ox + 9f * k, oy + 6f * k)
                path.lineTo(ox + 19f * k, oy + 4f * k)
                path.lineTo(ox + 19f * k, oy + 15.5f * k)
                canvas.drawPath(path, stroke)
                canvas.drawCircle(ox + 6.8f * k, oy + 17.8f * k, 2.3f * k, stroke)
                canvas.drawCircle(ox + 16.8f * k, oy + 15.8f * k, 2.3f * k, stroke)
            }
            "adv" -> {
                canvas.drawLine(ox + 4f * k, oy + 7.5f * k, ox + 12.5f * k, oy + 7.5f * k, stroke)
                canvas.drawLine(ox + 17.5f * k, oy + 7.5f * k, ox + 20f * k, oy + 7.5f * k, stroke)
                canvas.drawCircle(ox + 15f * k, oy + 7.5f * k, 2.1f * k, stroke)
                canvas.drawLine(ox + 4f * k, oy + 16.5f * k, ox + 6.5f * k, oy + 16.5f * k, stroke)
                canvas.drawLine(ox + 11.5f * k, oy + 16.5f * k, ox + 20f * k, oy + 16.5f * k, stroke)
                canvas.drawCircle(ox + 9f * k, oy + 16.5f * k, 2.1f * k, stroke)
            }
            "apps" -> {
                val r = 1.6f * k
                rect.set(ox + 4f * k, oy + 4f * k, ox + 10.2f * k, oy + 10.2f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                rect.set(ox + 13.8f * k, oy + 4f * k, ox + 20f * k, oy + 10.2f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                rect.set(ox + 4f * k, oy + 13.8f * k, ox + 10.2f * k, oy + 20f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                rect.set(ox + 13.8f * k, oy + 13.8f * k, ox + 20f * k, oy + 20f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
            }
            "side" -> {
                val r = 2.2f * k
                rect.set(ox + 3.8f * k, oy + 5f * k, ox + 20.2f * k, oy + 19f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                canvas.drawLine(ox + 14.8f * k, oy + 5f * k, ox + 14.8f * k, oy + 19f * k, stroke)
            }
        }
    }
}

class ModeIconView(
    ctx: Context,
    private val iconId: String,
    private val tint: Int
) : View(ctx) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val k = s / 24f
        val ox = (width - s) / 2f
        val oy = (height - s) / 2f
        stroke.strokeWidth = (2.0f * k).coerceAtLeast(1.8f)

        when (iconId) {
            "hemat" -> {
                rect.set(ox + 7f * k, oy + 5.5f * k, ox + 17f * k, oy + 20.5f * k)
                canvas.drawRoundRect(rect, 1.8f * k, 1.8f * k, stroke)
                canvas.drawLine(ox + 9.5f * k, oy + 3.5f * k, ox + 14.5f * k, oy + 3.5f * k, stroke)
                canvas.drawLine(ox + 12f * k, oy + 10f * k, ox + 12f * k, oy + 16f * k, stroke)
                canvas.drawLine(ox + 9.5f * k, oy + 13f * k, ox + 14.5f * k, oy + 13f * k, stroke)
            }
            "seimbang" -> {
                canvas.drawLine(ox + 4f * k, oy + 7.5f * k, ox + 12.5f * k, oy + 7.5f * k, stroke)
                canvas.drawLine(ox + 17.5f * k, oy + 7.5f * k, ox + 20f * k, oy + 7.5f * k, stroke)
                canvas.drawCircle(ox + 15f * k, oy + 7.5f * k, 2.0f * k, stroke)
                canvas.drawLine(ox + 4f * k, oy + 16.5f * k, ox + 6.5f * k, oy + 16.5f * k, stroke)
                canvas.drawLine(ox + 11.5f * k, oy + 16.5f * k, ox + 20f * k, oy + 16.5f * k, stroke)
                canvas.drawCircle(ox + 9f * k, oy + 16.5f * k, 2.0f * k, stroke)
            }
            "turbo" -> {
                path.reset()
                path.moveTo(ox + 13f * k, oy + 2.5f * k)
                path.lineTo(ox + 5f * k, oy + 13.5f * k)
                path.lineTo(ox + 11.5f * k, oy + 13.5f * k)
                path.lineTo(ox + 10.5f * k, oy + 21.5f * k)
                path.lineTo(ox + 19f * k, oy + 10.5f * k)
                path.lineTo(ox + 12.5f * k, oy + 10.5f * k)
                path.close()
                canvas.drawPath(path, stroke)
            }
            "dingin" -> {
                canvas.drawLine(ox + 12f * k, oy + 2.5f * k, ox + 12f * k, oy + 21.5f * k, stroke)
                canvas.drawLine(ox + 3.8f * k, oy + 7.2f * k, ox + 20.2f * k, oy + 16.8f * k, stroke)
                canvas.drawLine(ox + 3.8f * k, oy + 16.8f * k, ox + 20.2f * k, oy + 7.2f * k, stroke)
            }
            "reset" -> {
                rect.set(ox + 4.5f * k, oy + 4.5f * k, ox + 19.5f * k, oy + 19.5f * k)
                canvas.drawArc(rect, -35f, 305f, false, stroke)
                path.reset()
                path.moveTo(ox + 19.5f * k, oy + 4.5f * k)
                path.lineTo(ox + 19.5f * k, oy + 9.2f * k)
                path.lineTo(ox + 14.8f * k, oy + 9.2f * k)
                canvas.drawPath(path, stroke)
            }
            "games" -> {
                canvas.drawLine(ox + 4f * k, oy + 7f * k, ox + 20f * k, oy + 7f * k, stroke)
                canvas.drawLine(ox + 4f * k, oy + 12f * k, ox + 20f * k, oy + 12f * k, stroke)
                canvas.drawLine(ox + 4f * k, oy + 17f * k, ox + 14f * k, oy + 17f * k, stroke)
            }
            "apps" -> {
                val r = 1.6f * k
                rect.set(ox + 4f * k, oy + 4f * k, ox + 10f * k, oy + 10f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                rect.set(ox + 14f * k, oy + 4f * k, ox + 20f * k, oy + 10f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                rect.set(ox + 4f * k, oy + 14f * k, ox + 10f * k, oy + 20f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                rect.set(ox + 14f * k, oy + 14f * k, ox + 20f * k, oy + 20f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
            }
            "side" -> {
                val r = 2.2f * k
                rect.set(ox + 4f * k, oy + 5f * k, ox + 20f * k, oy + 19f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                canvas.drawLine(ox + 15f * k, oy + 5f * k, ox + 15f * k, oy + 19f * k, stroke)
            }
            "notes" -> {
                val r = 2.0f * k
                rect.set(ox + 5f * k, oy + 4f * k, ox + 19f * k, oy + 20f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                canvas.drawLine(ox + 8.5f * k, oy + 9f * k, ox + 15.5f * k, oy + 9f * k, stroke)
                canvas.drawLine(ox + 8.5f * k, oy + 13f * k, ox + 15.5f * k, oy + 13f * k, stroke)
                canvas.drawLine(ox + 8.5f * k, oy + 17f * k, ox + 12.5f * k, oy + 17f * k, stroke)
            }
            "calc" -> {
                val r = 2.0f * k
                rect.set(ox + 5f * k, oy + 3.5f * k, ox + 19f * k, oy + 20.5f * k)
                canvas.drawRoundRect(rect, r, r, stroke)
                canvas.drawLine(ox + 8.5f * k, oy + 8f * k, ox + 15.5f * k, oy + 8f * k, stroke)
                canvas.drawLine(ox + 8.5f * k, oy + 13f * k, ox + 10.5f * k, oy + 13f * k, stroke)
                canvas.drawLine(ox + 13.5f * k, oy + 13f * k, ox + 15.5f * k, oy + 13f * k, stroke)
                canvas.drawLine(ox + 8.5f * k, oy + 16.8f * k, ox + 10.5f * k, oy + 16.8f * k, stroke)
                canvas.drawLine(ox + 13.5f * k, oy + 16.8f * k, ox + 15.5f * k, oy + 16.8f * k, stroke)
            }
        }
    }
}

class MediaActionIconView(
    ctx: Context,
    private val kind: String,
    private val tint: Int
) : View(ctx) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.FILL
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val k = s / 24f
        val ox = (width - s) / 2f
        val oy = (height - s) / 2f
        stroke.strokeWidth = (2.1f * k).coerceAtLeast(1.8f)

        when (kind) {
            "prev" -> {
                canvas.drawLine(ox + 6f * k, oy + 6f * k, ox + 6f * k, oy + 18f * k, stroke)
                path.reset()
                path.moveTo(ox + 18f * k, oy + 6f * k)
                path.lineTo(ox + 18f * k, oy + 18f * k)
                path.lineTo(ox + 9f * k, oy + 12f * k)
                path.close()
                canvas.drawPath(path, fill)
            }
            "next" -> {
                canvas.drawLine(ox + 18f * k, oy + 6f * k, ox + 18f * k, oy + 18f * k, stroke)
                path.reset()
                path.moveTo(ox + 6f * k, oy + 6f * k)
                path.lineTo(ox + 6f * k, oy + 18f * k)
                path.lineTo(ox + 15f * k, oy + 12f * k)
                path.close()
                canvas.drawPath(path, fill)
            }
            "play" -> {
                path.reset()
                path.moveTo(ox + 8.5f * k, oy + 5.5f * k)
                path.lineTo(ox + 19f * k, oy + 12f * k)
                path.lineTo(ox + 8.5f * k, oy + 18.5f * k)
                path.close()
                canvas.drawPath(path, fill)
            }
            "pause" -> {
                val r = 1.1f * k
                rect.set(ox + 6.5f * k, oy + 5.5f * k, ox + 10.5f * k, oy + 18.5f * k)
                canvas.drawRoundRect(rect, r, r, fill)
                rect.set(ox + 13.5f * k, oy + 5.5f * k, ox + 17.5f * k, oy + 18.5f * k)
                canvas.drawRoundRect(rect, r, r, fill)
            }
        }
    }
}

class ChevronView(
    ctx: Context,
    private val dir: String,
    private val tint: Int
) : View(ctx) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val k = s / 24f
        val ox = (width - s) / 2f
        val oy = (height - s) / 2f
        stroke.strokeWidth = (2.4f * k).coerceAtLeast(2.0f)

        path.reset()
        when (dir) {
            "left" -> {
                path.moveTo(ox + 14.5f * k, oy + 6f * k)
                path.lineTo(ox + 8.5f * k, oy + 12f * k)
                path.lineTo(ox + 14.5f * k, oy + 18f * k)
            }
            "check" -> {
                path.moveTo(ox + 5.5f * k, oy + 12.5f * k)
                path.lineTo(ox + 10f * k, oy + 17f * k)
                path.lineTo(ox + 18.5f * k, oy + 7.5f * k)
            }
            else -> {
                path.moveTo(ox + 9.5f * k, oy + 6f * k)
                path.lineTo(ox + 15.5f * k, oy + 12f * k)
                path.lineTo(ox + 9.5f * k, oy + 18f * k)
            }
        }
        canvas.drawPath(path, stroke)
    }
}

class SparklineView(
    ctx: Context,
    private val points: List<Int>,
    private val accent: Int
) : View(ctx) {
    private val areaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC3A2B16.toInt()
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val areaPath = Path()
    private val linePath = Path()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || points.size < 2) return

        val lo = (points.minOrNull() ?: 50) - 6f
        val hi = (points.maxOrNull() ?: 60) + 6f
        val span = (hi - lo).coerceAtLeast(4f)
        val pad = resources.displayMetrics.density * 1.5f
        val usableH = (h - pad * 2f).coerceAtLeast(2f)

        linePath.reset()
        areaPath.reset()
        areaPath.moveTo(0f, h)

        val stepX = w / (points.size - 1)
        points.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = ((v - lo) / span).coerceIn(0f, 1f)
            val y = h - pad - norm * usableH
            if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
            areaPath.lineTo(x, y)
        }
        areaPath.lineTo(w, h)
        areaPath.close()

        val alphaAcc = (0x58 shl 24) or (accent and 0x00FFFFFF)
        areaPaint.color = alphaAcc
        linePaint.strokeWidth = resources.displayMetrics.density * 1.4f

        canvas.drawPath(areaPath, areaPaint)
        canvas.drawPath(linePath, linePaint)
    }
}

class VinylDiscView(
    ctx: Context,
    private val accent: Int,
    private val spinning: Boolean
) : View(ctx) {
    private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3A2B16.toInt()
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF2A1E0E.toInt()
        style = Paint.Style.STROKE
    }
    private val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5A4630.toInt()
        style = Paint.Style.STROKE
    }
    private val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33FFFFFF
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val arcRect = RectF()
    private var spinAnim: ObjectAnimator? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (spinning) {
            spinAnim = ObjectAnimator.ofFloat(this, "rotation", 0f, 360f).apply {
                duration = 6500L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        spinAnim?.cancel()
        spinAnim = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        val r = s * 0.48f
        val d = resources.displayMetrics.density

        canvas.drawCircle(cx, cy, r, outerPaint)
        rimPaint.strokeWidth = d * 1.2f
        canvas.drawCircle(cx, cy, r, rimPaint)

        groovePaint.strokeWidth = d * 0.9f
        canvas.drawCircle(cx, cy, r * 0.80f, groovePaint)
        canvas.drawCircle(cx, cy, r * 0.66f, groovePaint)
        canvas.drawCircle(cx, cy, r * 0.52f, groovePaint)

        glossPaint.strokeWidth = d * 2.2f
        val gr = r * 0.88f
        arcRect.set(cx - gr, cy - gr, cx + gr, cy + gr)
        canvas.drawArc(arcRect, -95f, 55f, false, glossPaint)

        val lr = r * 0.36f
        labelPaint.shader = LinearGradient(
            cx - lr, cy - lr, cx + lr, cy + lr,
            accent, Color.rgb(125, 190, 106), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, lr, labelPaint)
        canvas.drawCircle(cx, cy, r * 0.08f, outerPaint)
    }
}

class PhonePreviewView(
    ctx: Context,
    private val side: String,
    private val yPreset: Int,
    private val handleYRatio: Float?,
    private val alphaPct: Int,
    private val sizePct: Int,
    private val radiusDp: Int,
    private val accent: Int
) : View(ctx) {
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE3D9BC.toInt()
        style = Paint.Style.STROKE
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val accStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.STROKE
    }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val r = 16f * d

        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF1B2A4A.toInt(), 0xFF3B4E7A.toInt(), 0xFF1A1526.toInt()),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        rect.set(d, d, w - d, h - d)
        canvas.drawRoundRect(rect, r, r, bgPaint)

        borderPaint.strokeWidth = 2f * d
        canvas.drawRoundRect(rect, r, r, borderPaint)

        val innerW = w - 4f * d
        val innerH = h - 4f * d
        val pvW = innerW * 0.65f * (sizePct / 100f)
        val pvH = innerH * 0.24f * (sizePct / 100f)
        val pvLeft = if (side == "kiri") 3f * d else w - 3f * d - pvW
        val pvTop = if (handleYRatio != null) {
            5f * d + handleYRatio * (innerH - pvH - 10f * d).coerceAtLeast(0f)
        } else {
            when (yPreset) {
                0 -> 5f * d
                1 -> (h - pvH) / 2f
                else -> h - pvH - 5f * d
            }
        }
        val pvRadius = (radiusDp / 4f) * d
        val pvAlpha = ((alphaPct / 100f) * 255).toInt().coerceIn(80, 255)
        panelPaint.color = (pvAlpha shl 24) or 0x003A2B16
        accStroke.strokeWidth = 1.5f * d

        rect.set(pvLeft, pvTop, pvLeft + pvW, pvTop + pvH)
        canvas.drawRoundRect(rect, pvRadius, pvRadius, panelPaint)
        canvas.drawRoundRect(rect, pvRadius, pvRadius, accStroke)
    }
}
