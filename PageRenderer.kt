package com.antor.boipodo.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

/**
 * PDF-এর পৃষ্ঠা Lazy ভাবে Render করে। একসঙ্গে পুরো PDF Render হয় না;
 * Bitmap গুলো সীমিত আকারের LRU Cache-এ থাকে।
 */
class PageRenderer(file: File) {
    private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    private val mutex = Mutex()
    @Volatile private var closed = false

    val pageCount: Int = renderer.pageCount

    /** প্রথম পৃষ্ঠার width/height — বইয়ের "পৃষ্ঠার আকার" ঠিক করতে ব্যবহৃত */
    val firstAspect: Float = run {
        val p = renderer.openPage(0)
        try {
            p.width.toFloat() / p.height.toFloat()
        } finally {
            p.close()
        }
    }

    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 6).toInt().coerceAtMost(64 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** পৃষ্ঠাটি (maxW x maxH)-এর ভেতরে আঁটে এমন আকারে Render করে; Aspect Ratio ঠিক থাকে। */
    suspend fun render(page: Int, maxW: Int, maxH: Int): Bitmap? = withContext(Dispatchers.Default) {
        val key = "$page:$maxW:$maxH"
        cache.get(key)?.let { return@withContext it }
        mutex.withLock {
            cache.get(key)?.let { return@withLock it }
            if (closed) return@withLock null
            try {
                val p = renderer.openPage(page)
                try {
                    val s = min(maxW / p.width.toFloat(), maxH / p.height.toFloat())
                    val w = (p.width * s).toInt().coerceAtLeast(1)
                    val h = (p.height * s).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    cache.put(key, bmp)
                    bmp
                } finally {
                    p.close()
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun close() {
        mutex.withLock {
            if (closed) return
            closed = true
            runCatching { renderer.close() }
            runCatching { pfd.close() }
            cache.evictAll()
        }
    }
}
