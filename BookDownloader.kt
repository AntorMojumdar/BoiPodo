package com.antor.boipodo.download

import com.antor.boipodo.ui.tr
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.antor.boipodo.data.BookRepository
import com.antor.boipodo.data.ImportResult
import com.antor.boipodo.discover.BookFile
import com.antor.boipodo.discover.DiscoverBook
import com.antor.boipodo.discover.FormatType
import com.antor.boipodo.discover.Net
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile
import kotlin.coroutines.coroutineContext

/**
 * ডাউনলোড ম্যানেজার (সিঙ্গলটন): কিউ, সর্বোচ্চ ২টি সমান্তরাল ডাউনলোড, বিরতি/চালু (HTTP Range),
 * স্বয়ংক্রিয় পুনরায় চেষ্টা, অখণ্ডতা যাচাই, লাইব্রেরিতে স্বয়ংক্রিয় যোগ।
 * কোনো বাড়তি Library লাগে না।
 */
class BookDownloader private constructor(context: Context) {
    private val ctx: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store = DownloadStore(ctx)
    private val lock = Any()
    private val jobs = HashMap<String, Job>()
    private val connections = ConcurrentHashMap<String, HttpURLConnection>()
    private val libraryRepo by lazy { BookRepository(ctx) }
    private val settingsPrefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val downloadsDir: File get() = File(ctx.filesDir, "downloads").apply { mkdirs() }

    private val _items = MutableStateFlow(recover(store.load()))
    val items: StateFlow<List<DownloadItem>> = _items.asStateFlow()

    /** ব্যবহারকারীকে দেখানোর মতো ছোট বার্তা (Snackbar) */
    val events = MutableSharedFlow<String>(extraBufferCapacity = 16)

    init { cleanupOrphans() }

    companion object {
        private const val MAX_PARALLEL = 2
        private const val MAX_RETRIES = 3
        const val CH_PROGRESS = "downloads_progress"
        const val CH_DONE = "downloads_done"

        @Volatile private var instance: BookDownloader? = null
        fun get(context: Context): BookDownloader = instance ?: synchronized(this) {
            instance ?: BookDownloader(context).also { instance = it }
        }
    }

    // ---------------- অবস্থা ----------------

    private fun partFile(id: String) = File(downloadsDir, "$id.part")

    private fun recover(list: List<DownloadItem>): List<DownloadItem> = list.map {
        if (it.isActive) it.copy(status = DlStatus.PAUSED, downloaded = partFile(it.id).let { f -> if (f.exists()) f.length() else 0L }, error = null)
        else it
    }

    private fun get(id: String): DownloadItem? = _items.value.firstOrNull { it.id == id }

    private fun update(id: String, f: (DownloadItem) -> DownloadItem) {
        _items.update { list -> list.map { if (it.id == id) f(it) else it } }
    }

    private fun persist() = store.save(_items.value)

    private fun cleanupOrphans() {
        val known = _items.value.map { it.id }.toSet()
        downloadsDir.listFiles()?.forEach { f ->
            if (f.name.endsWith(".part") && f.name.removeSuffix(".part") !in known) f.delete()
            if (f.name.endsWith(".pdf") && f.name.removeSuffix(".pdf") in known) f.delete()
        }
    }

    // ---------------- কিউ নিয়ন্ত্রণ ----------------

    fun enqueue(book: DiscoverBook, file: BookFile): EnqueueResult {
        synchronized(lock) {
            val existing = _items.value.firstOrNull { it.bookKey == book.key && it.format == file.type }
            if (existing != null) {
                when (existing.status) {
                    DlStatus.COMPLETED -> {
                        val present = existing.libraryBookId != null ||
                            (existing.filePath?.let { File(it).exists() } == true)
                        if (present) return EnqueueResult.AlreadyDownloaded(existing.libraryBookId)
                        _items.update { l -> l.filterNot { it.id == existing.id } }
                    }
                    DlStatus.PAUSED, DlStatus.FAILED -> {
                        resumeLocked(existing.id)
                        return EnqueueResult.Resumed
                    }
                    else -> return EnqueueResult.AlreadyQueued
                }
            }
            if (!file.url.startsWith("https://")) return EnqueueResult.Rejected(tr("অনিরাপদ লিংক"))
            val safe = book.title.replace(Regex("[^\\p{L}\\p{N}\\p{M} ._-]"), "_").trim().take(60).ifEmpty { "book" }
            val item = DownloadItem(
                id = UUID.randomUUID().toString(),
                bookKey = book.key,
                title = book.title,
                author = book.authors,
                coverUrl = book.coverUrl,
                format = file.type,
                url = file.url,
                fileName = "$safe.${file.type.ext}",
                expectedSize = file.size,
                md5 = file.md5,
                sourceName = book.sourceName,
                sourceUrl = book.sourceUrl,
                status = DlStatus.QUEUED,
                total = file.size,
                createdAt = System.currentTimeMillis(),
            )
            _items.update { it + item }
        }
        persist()
        pump()
        DownloadService.ensureRunning(ctx)
        return EnqueueResult.Added
    }

    private fun resumeLocked(id: String) {
        update(id) { if (it.status == DlStatus.PAUSED || it.status == DlStatus.FAILED) it.copy(status = DlStatus.QUEUED, error = null) else it }
    }

    fun resume(id: String) {
        synchronized(lock) { resumeLocked(id) }
        persist(); pump(); DownloadService.ensureRunning(ctx)
    }

    fun pause(id: String) {
        update(id) { if (it.status == DlStatus.QUEUED || it.status == DlStatus.DOWNLOADING) it.copy(status = DlStatus.PAUSED, error = null) else it }
        synchronized(lock) { jobs[id]?.cancel(CancellationException("pause")) }
        connections.remove(id)?.disconnect()
        persist()
    }

    fun pauseAll() = _items.value.filter { it.status == DlStatus.QUEUED || it.status == DlStatus.DOWNLOADING }.forEach { pause(it.id) }

    fun resumeAll() {
        _items.value.filter { it.status == DlStatus.PAUSED || it.status == DlStatus.FAILED }.forEach { resumeLocked(it.id) }
        persist(); pump(); DownloadService.ensureRunning(ctx)
    }

    /** চলমান/অপেক্ষমাণ ডাউনলোড বাতিল — আংশিক ফাইল মোছে */
    fun cancel(id: String) {
        val item = get(id) ?: return
        if (item.status == DlStatus.VERIFYING) return
        synchronized(lock) { jobs[id]?.cancel(CancellationException("cancel")) }
        connections.remove(id)?.disconnect()
        _items.update { l -> l.filterNot { it.id == id } }
        partFile(id).delete()
        persist()
    }

    /** ইতিহাস থেকে রেকর্ড সরায়; [deleteFile] সত্য হলে EPUB ফাইলও মোছে */
    fun removeRecord(id: String, deleteFile: Boolean) {
        val item = get(id) ?: return
        if (item.isActive) return
        if (deleteFile) item.filePath?.let { File(it).delete() }
        partFile(id).delete()
        _items.update { l -> l.filterNot { it.id == id } }
        persist()
    }

    fun clearHistory() {
        _items.value.filter { it.status == DlStatus.COMPLETED || it.status == DlStatus.FAILED }.forEach { partFile(it.id).delete() }
        _items.update { l -> l.filter { it.status != DlStatus.COMPLETED && it.status != DlStatus.FAILED } }
        persist()
    }

    /** লাইব্রেরি থেকে বই সরানো হলে সংশ্লিষ্ট ডাউনলোড-রেকর্ড থেকে সংযোগ মোছে (আবার ডাউনলোড সম্ভব হয়) */
    fun onBookRemoved(bookId: Long) {
        _items.update { l -> l.map { if (it.libraryBookId == bookId) it.copy(libraryBookId = null) else it } }
        persist()
    }

    fun downloadsFolderBytes(): Long = downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L

    // ---------------- কাজ চালানো ----------------

    private fun pump() {
        synchronized(lock) {
            var slots = MAX_PARALLEL - jobs.size
            for (it in _items.value) {
                if (slots <= 0) break
                if (it.status == DlStatus.QUEUED && !jobs.containsKey(it.id)) {
                    val id = it.id
                    val job = scope.launch { run(id) }
                    jobs[id] = job
                    job.invokeOnCompletion {
                        synchronized(lock) { jobs.remove(id) }
                        connections.remove(id)
                        pump()
                    }
                    slots--
                }
            }
        }
    }

    private suspend fun run(id: String) {
        update(id) { it.copy(status = DlStatus.DOWNLOADING, error = null) }
        var attempt = 0
        while (true) {
            try {
                transfer(id)
                finish(id)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: DlException) {
                if (e.discardPart) partFile(id).delete()
                fail(id, e.message ?: tr("ডাউনলোড ব্যর্থ"))
                return
            } catch (e: IOException) {
                if (!coroutineContext.isActive) throw CancellationException("stopped")
                if (!Net.isOnline(ctx)) {
                    fail(id, tr("ইন্টারনেট সংযোগ নেই — সংযোগ ফিরলে “আবার চেষ্টা” চাপুন"))
                    return
                }
                attempt++
                if (attempt > MAX_RETRIES) {
                    fail(id, tr("সংযোগ বারবার বিচ্ছিন্ন হয়েছে — পরে আবার চেষ্টা করুন"))
                    return
                }
                update(id) { it.copy(error = tr("সংযোগে সমস্যা, আবার চেষ্টা হচ্ছে ({0}/{1})…", attempt, MAX_RETRIES)) }
                delay(2000L * attempt)
            }
        }
    }

    private fun connect(url: String, rangeStart: Long, id: String): HttpURLConnection {
        var current = url
        for (hop in 0..6) {
            if (!Net.isTrusted(current)) throw DlException(tr("অনুমোদিত নয় এমন বা অনিরাপদ লিংক"))
            val c = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", Net.USER_AGENT)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Accept-Encoding", "identity")
                if (rangeStart > 0) setRequestProperty("Range", "bytes=$rangeStart-")
            }
            connections[id] = c
            val code = c.responseCode
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val loc = c.getHeaderField("Location") ?: throw IOException("redirect without location")
                c.disconnect()
                current = URL(URL(current), loc).toString()
                continue
            }
            return c
        }
        throw IOException("too many redirects")
    }

    private suspend fun transfer(id: String) {
        val item = get(id) ?: throw CancellationException("removed")
        if (settingsPrefs.getBoolean("wifi_only", false) && !Net.isUnmetered(ctx)) {
            throw DlException(tr("“শুধু Wi-Fi-তে ডাউনলোড” চালু আছে, কিন্তু Wi-Fi সংযোগ নেই"))
        }
        val part = partFile(id)
        val existing = if (part.exists()) part.length() else 0L
        val conn = connect(item.url, existing, id)
        try {
            val code = conn.responseCode
            when {
                code == 416 -> { part.delete(); throw IOException("range not satisfiable") }
                code == 404 || code == 410 -> throw DlException(tr("ফাইলটি উৎসে আর পাওয়া যাচ্ছে না"))
                code == 401 || code == 403 -> throw DlException(tr("এই ফাইলটি ডাউনলোডের অনুমতি নেই (সীমাবদ্ধ)"))
                code == 429 || code >= 500 -> throw IOException("HTTP $code")
                code !in 200..299 -> throw DlException(tr("সার্ভার ত্রুটি (কোড {0})", code))
            }
            val type = conn.contentType.orEmpty().lowercase()
            if (type.startsWith("text/html")) throw DlException(tr("সার্ভার ফাইলের বদলে ওয়েব পাতা পাঠিয়েছে"))

            val resumed = existing > 0 && code == 206
            val startAt = if (resumed) existing else 0L
            val len = conn.contentLengthLong
            val total = when {
                resumed -> conn.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                    ?: (if (len > 0) startAt + len else item.expectedSize)
                len > 0 -> len
                else -> item.expectedSize
            }
            if (total > 0) {
                val free = StatFs(downloadsDir.absolutePath).availableBytes
                if (free < (total - startAt) + 20L * 1024 * 1024) throw DlException(tr("ফোনে পর্যাপ্ত জায়গা নেই"))
            }
            update(id) { it.copy(downloaded = startAt, total = total) }

            conn.inputStream.use { input ->
                FileOutputStream(part, resumed).use { out ->
                    val buf = ByteArray(32 * 1024)
                    var done = startAt
                    var tick = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val now = SystemClock.elapsedRealtime()
                        if (now - tick > 300) {
                            tick = now
                            update(id) { it.copy(downloaded = done) }
                        }
                    }
                    out.flush()
                }
            }
            val size = part.length()
            if (total > 0 && size < total) throw IOException("incomplete")
            if (total > 0 && size > total) throw DlException(tr("ফাইলের আকার প্রত্যাশার চেয়ে বেশি"), discardPart = true)
            update(id) { it.copy(downloaded = size, total = size) }
        } finally {
            connections.remove(id)
            conn.disconnect()
        }
    }

    // ---------------- যাচাই ও লাইব্রেরিতে যোগ ----------------

    private fun looksValid(file: File, type: FormatType): Boolean = runCatching {
        FileInputStream(file).use { ins ->
            val head = ByteArray(1024)
            val n = ins.read(head)
            if (n < 4) return@use false
            when (type) {
                FormatType.PDF -> String(head, 0, n, Charsets.ISO_8859_1).contains("%PDF-")
                FormatType.EPUB -> head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()
            }
        }
    }.getOrDefault(false)

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    private suspend fun finish(id: String) {
        val item = get(id) ?: return
        update(id) { it.copy(status = DlStatus.VERIFYING, error = null) }
        val part = partFile(id)
        if (!part.exists() || part.length() == 0L) throw DlException(tr("ফাইল খালি"), discardPart = true)
        if (item.expectedSize > 0 && part.length() != item.expectedSize) {
            throw DlException(tr("ফাইলের আকার মেলেনি (অসম্পূর্ণ বা পরিবর্তিত)"), discardPart = true)
        }
        if (!looksValid(part, item.format)) throw DlException(tr("ফাইলটি বৈধ {0} নয়", item.format.label), discardPart = true)
        if (item.md5 != null) {
            val md = MessageDigest.getInstance("MD5")
            FileInputStream(part).use { ins ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val n = ins.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                }
            }
            if (!hex(md.digest()).equals(item.md5, true)) throw DlException(tr("ফাইলের চেকসাম মেলেনি (নষ্ট ডাউনলোড)"), discardPart = true)
        }

        when (item.format) {
            FormatType.PDF -> {
                val pdf = File(downloadsDir, "$id.pdf")
                if (!part.renameTo(pdf)) { part.copyTo(pdf, overwrite = true); part.delete() }
                val (result, bookId) = libraryRepo.importDownloaded(pdf, item.fileName, item.title, item.author)
                when (result) {
                    is ImportResult.Added -> {
                        complete(id, null, bookId)
                        events.tryEmit(tr("“{0}” লাইব্রেরিতে যোগ হয়েছে", item.title))
                    }
                    is ImportResult.Duplicate -> {
                        complete(id, null, bookId)
                        events.tryEmit(tr("“{0}” আগে থেকেই লাইব্রেরিতে ছিল", result.title))
                    }
                    is ImportResult.Failed -> throw DlException(tr("PDF নষ্ট বা পড়া যায়নি: {0}", result.reason))
                }
            }
            FormatType.EPUB -> {
                val ok = runCatching { ZipFile(part).use { it.getEntry("META-INF/container.xml") != null } }.getOrDefault(false)
                if (!ok) throw DlException(tr("EPUB ফাইলটি নষ্ট"), discardPart = true)
                val dest = uniqueFile(downloadsDir, item.fileName)
                if (!part.renameTo(dest)) { part.copyTo(dest, overwrite = true); part.delete() }
                complete(id, dest.absolutePath, null)
                events.tryEmit(tr("“{0}” ডাউনলোড সম্পন্ন (EPUB)", item.title))
            }
        }
        get(id)?.let { notifyDone(it, true) }
    }

    private fun uniqueFile(dir: File, name: String): File {
        var f = File(dir, name)
        var n = 1
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "")
        while (f.exists()) { f = File(dir, "$base-$n.$ext"); n++ }
        return f
    }

    private fun complete(id: String, path: String?, bookId: Long?) {
        update(id) {
            it.copy(status = DlStatus.COMPLETED, filePath = path, libraryBookId = bookId,
                error = null, downloaded = it.total.coerceAtLeast(it.downloaded), finishedAt = System.currentTimeMillis())
        }
        persist()
    }

    private fun fail(id: String, msg: String) {
        update(id) { it.copy(status = DlStatus.FAILED, error = msg, finishedAt = System.currentTimeMillis()) }
        persist()
        get(id)?.let {
            events.tryEmit(tr("“{0}” ডাউনলোড ব্যর্থ: {1}", it.title, msg))
            notifyDone(it, false)
        }
    }

    // ---------------- বিজ্ঞপ্তি ----------------

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun notifyDone(item: DownloadItem, ok: Boolean) {
        if (!canNotify()) return
        runCatching {
            DownloadService.createChannels(ctx)
            val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
            val pi = launch?.let { PendingIntent.getActivity(ctx, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
            val n = NotificationCompat.Builder(ctx, CH_DONE)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(if (ok) tr("ডাউনলোড সম্পন্ন") else tr("ডাউনলোড ব্যর্থ"))
                .setContentText(item.title)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(item.id.hashCode(), n)
        }
    }
}
