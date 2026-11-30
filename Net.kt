package com.antor.boipodo.discover

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int) : IOException("HTTP $code")

/**
 * সব নেটওয়ার্ক অনুরোধ এখান দিয়ে যায়।
 * - শুধু HTTPS
 * - শুধু তালিকাভুক্ত বৈধ উৎস-হোস্ট (Internet Archive, Open Library, Project Gutenberg/Gutendex)
 */
object Net {
    const val USER_AGENT = "BoiPodo/1.1 (Android; +https://github.com/AntorMojumdar/BoiPodo)"
    private val TRUSTED_HOSTS = listOf("archive.org", "openlibrary.org", "gutendex.com", "gutenberg.org")

    fun isTrusted(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        val host = runCatching { URL(url).host.lowercase() }.getOrNull() ?: return false
        return TRUSTED_HOSTS.any { host == it || host.endsWith(".$it") }
    }

    fun isOnline(ctx: Context): Boolean {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Wi-Fi/ইথারনেটের মতো মিটারবিহীন সংযোগ কি না */
    fun isUnmetered(ctx: Context): Boolean {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        return !cm.isActiveNetworkMetered
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }

    private fun InputStream.readLimited(max: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > max) throw IOException("response too large")
        }
        return out.toString("UTF-8")
    }

    /** JSON/টেক্সট GET — একবার পুনরায় চেষ্টা করে (সাময়িক ত্রুটির জন্য) */
    suspend fun getText(url: String, maxBytes: Int = 4 * 1024 * 1024): String = withContext(Dispatchers.IO) {
        if (!isTrusted(url)) throw IOException("untrusted url")
        var last: IOException? = null
        for (attempt in 0..1) {
            var conn: HttpURLConnection? = null
            try {
                conn = open(url)
                val code = conn.responseCode
                if (code !in 200..299) throw HttpException(code)
                return@withContext conn.inputStream.use { it.readLimited(maxBytes) }
            } catch (e: HttpException) {
                if (e.code in 400..499 && e.code != 429) throw e
                last = e
            } catch (e: IOException) {
                last = e
            } finally {
                conn?.disconnect()
            }
            delay(700)
        }
        throw last ?: IOException("unknown network error")
    }

    /** ছোট বাইনারি (কভার ছবি) */
    suspend fun getBytes(url: String, maxBytes: Int = 2 * 1024 * 1024): ByteArray? = withContext(Dispatchers.IO) {
        if (!isTrusted(url)) return@withContext null
        var conn: HttpURLConnection? = null
        try {
            conn = open(url).apply { setRequestProperty("Accept", "image/*") }
            if (conn.responseCode !in 200..299) return@withContext null
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            conn.inputStream.use { ins ->
                while (true) {
                    val n = ins.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > maxBytes) return@withContext null
                }
            }
            out.toByteArray()
        } catch (e: IOException) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
