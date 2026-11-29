package com.antor.boipodo.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.IOException

data class PdfInfo(val pageCount: Int, val cover: Bitmap)

object PdfTools {
    /**
     * PDF খুলে পৃষ্ঠা-সংখ্যা ও প্রথম পৃষ্ঠার Cover বের করে।
     * Password-protected হলে SecurityException, নষ্ট/অবৈধ হলে IOException ছোঁড়ে।
     */
    fun inspect(file: File): PdfInfo {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = PdfRenderer(pfd)
            try {
                val count = renderer.pageCount
                if (count <= 0) throw IOException("empty pdf")
                val page = renderer.openPage(0)
                try {
                    val w = 400
                    val h = (w * page.height.toFloat() / page.width).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return PdfInfo(count, bmp)
                } finally {
                    page.close()
                }
            } finally {
                renderer.close()
            }
        } finally {
            pfd.close()
        }
    }
}
