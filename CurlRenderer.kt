package com.antor.boipodo.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.hypot
import kotlin.math.min

/**
 * পৃষ্ঠা-উল্টানোর (Page Curl) আঁকার কাজ।
 *
 * ধারণা: কোণা (C) থেকে আঙুল (F) পর্যন্ত রেখার লম্ব-সমদ্বিখণ্ডকই ভাঁজ-রেখা।
 *  - ভাঁজের যে পাশে C আছে সেখানে নিচের পৃষ্ঠা (under) দেখা যায়,
 *  - উল্টো পাশে ওপরের পৃষ্ঠা (top) থাকে,
 *  - C-পাশের অংশটি ভাঁজ-রেখা বরাবর প্রতিফলিত হয়ে পৃষ্ঠার উল্টো পিঠ (flap) হিসেবে ওপরে বসে।
 */
object CurlRenderer {
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint().apply { style = Paint.Style.FILL }
    private val shadePaint = Paint()
    private val path = Path()
    private val matrix = Matrix()
    private val dest = RectF()
    private val m = FloatArray(9)

    /** একটি পৃষ্ঠা rect-এর ভেতরে আঁকে (Aspect Ratio বজায় রেখে, মাঝখানে)। */
    fun drawPage(c: Canvas, rect: RectF, bmp: Bitmap?, paper: Int) {
        fillPaint.color = paper
        c.drawRect(rect, fillPaint)
        if (bmp != null) {
            val s = min(rect.width() / bmp.width, rect.height() / bmp.height)
            val w = bmp.width * s
            val h = bmp.height * s
            dest.set(
                rect.centerX() - w / 2f, rect.centerY() - h / 2f,
                rect.centerX() + w / 2f, rect.centerY() + h / 2f,
            )
            c.drawBitmap(bmp, null, dest, bmpPaint)
        }
    }

    fun draw(
        c: Canvas,
        rect: RectF,
        top: Bitmap?,
        under: Bitmap?,
        fingerX: Float,
        fingerY: Float,
        bottom: Boolean,
        paper: Int,
        shadowLen: Float,
    ) {
        val cx = rect.right
        val cy = if (bottom) rect.bottom else rect.top
        val maxDy = rect.height() * 0.55f
        val fx = fingerX.coerceIn(rect.left - rect.width(), cx)
        val fy = if (bottom) fingerY.coerceIn(cy - maxDy, cy) else fingerY.coerceIn(cy, cy + maxDy)
        val dx = fx - cx
        val dy = fy - cy
        val dist = hypot(dx, dy)
        if (dist < 2f) {
            drawPage(c, rect, top, paper)
            return
        }
        // n: F থেকে C-এর দিকে একক ভেক্টর; M: ভাঁজ-রেখার একটি বিন্দু
        val nx = -dx / dist
        val ny = -dy / dist
        val mx = (cx + fx) / 2f
        val my = (cy + fy) / 2f

        val corners = listOf(
            PointF(rect.left, rect.top), PointF(rect.right, rect.top),
            PointF(rect.right, rect.bottom), PointF(rect.left, rect.bottom),
        )
        val frontPoly = clip(corners, mx, my, nx, ny, false)
        val backPoly = clip(corners, mx, my, nx, ny, true)

        // ১) নিচের পৃষ্ঠা
        drawPage(c, rect, under, paper)

        // ২) ভাঁজের ছায়া — নিচের পৃষ্ঠার ওপর
        if (backPoly.size >= 3) {
            c.save()
            setPath(backPoly)
            c.clipPath(path)
            shadePaint.shader = LinearGradient(
                mx, my, mx + nx * shadowLen, my + ny * shadowLen,
                0x66000000, 0x00000000, Shader.TileMode.CLAMP,
            )
            c.drawRect(rect, shadePaint)
            shadePaint.shader = null
            c.restore()
        }

        // ৩) ওপরের পৃষ্ঠার অক্ষত অংশ
        if (frontPoly.size >= 3) {
            c.save()
            setPath(frontPoly)
            c.clipPath(path)
            drawPage(c, rect, top, paper)
            c.restore()
        }

        // ৪) উল্টে যাওয়া অংশ (পৃষ্ঠার উল্টো পিঠ)
        if (backPoly.size >= 3) {
            c.save()
            c.clipRect(rect)
            val d = 2f * (nx * mx + ny * my)
            m[0] = 1f - 2f * nx * nx; m[1] = -2f * nx * ny; m[2] = d * nx
            m[3] = -2f * nx * ny; m[4] = 1f - 2f * ny * ny; m[5] = d * ny
            m[6] = 0f; m[7] = 0f; m[8] = 1f
            matrix.setValues(m)
            c.concat(matrix)
            setPath(backPoly)
            c.clipPath(path)
            drawPage(c, rect, top, paper)
            // উল্টো পিঠ কাগজের রঙে ফ্যাকাশে দেখায়
            fillPaint.color = (paper and 0x00FFFFFF) or (0xA0 shl 24)
            c.drawRect(rect, fillPaint)
            // ভাঁজের কাছে গাঢ়, প্রান্তের দিকে হালকা
            shadePaint.shader = LinearGradient(
                mx, my, mx + nx * dist * 0.9f, my + ny * dist * 0.9f,
                0x55000000, 0x00000000, Shader.TileMode.CLAMP,
            )
            c.drawRect(rect, shadePaint)
            shadePaint.shader = null
            c.restore()
        }
    }

    private fun setPath(pts: List<PointF>) {
        path.reset()
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) path.lineTo(pts[i].x, pts[i].y)
        path.close()
    }

    /** Sutherland–Hodgman: বহুভুজকে একটি অর্ধ-তলে ছাঁটে। */
    private fun clip(
        pts: List<PointF>, mx: Float, my: Float, nx: Float, ny: Float, keepPositive: Boolean,
    ): List<PointF> {
        val sign = if (keepPositive) 1f else -1f
        val out = ArrayList<PointF>()
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            val sa = ((a.x - mx) * nx + (a.y - my) * ny) * sign
            val sb = ((b.x - mx) * nx + (b.y - my) * ny) * sign
            if (sa >= 0f) out.add(a)
            if ((sa >= 0f) != (sb >= 0f)) {
                val t = sa / (sa - sb)
                out.add(PointF(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
            }
        }
        return out
    }
}
