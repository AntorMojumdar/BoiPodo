package com.antor.boipodo.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.antor.boipodo.discover.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Collections

/** হালকা ছবি-লোডার (কোনো বাড়তি Library ছাড়া): মেমরি-ক্যাশ, ছোট করে ডিকোড, একসঙ্গে সর্বোচ্চ ৩টি অনুরোধ */
object CoverLoader {
    private val cache = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024) / 12).toInt().coerceAtLeast(2048)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
    private val failed: MutableSet<String> = Collections.synchronizedSet(HashSet())
    private val gate = Semaphore(3)

    suspend fun load(url: String, targetWidth: Int): Bitmap? {
        cache.get(url)?.let { return it }
        if (failed.contains(url)) return null
        return gate.withPermit {
            cache.get(url)?.let { return@withPermit it }
            val bytes = Net.getBytes(url)
            if (bytes == null) { failed.add(url); return@withPermit null }
            val bmp = withContext(Dispatchers.Default) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= targetWidth) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
            if (bmp == null) failed.add(url) else cache.put(url, bmp)
            bmp
        }
    }
}
