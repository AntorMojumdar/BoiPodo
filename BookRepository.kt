package com.antor.boipodo.data

import com.antor.boipodo.ui.tr
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

sealed interface ImportResult {
    data class Added(val title: String) : ImportResult
    data class Duplicate(val title: String) : ImportResult
    data class Failed(val name: String, val reason: String) : ImportResult
}

class BookRepository(private val context: Context) {
    private val dao = AppDatabase.get(context).bookDao()
    private val bookmarkDao = AppDatabase.get(context).bookmarkDao()
    val books = dao.observeAll()

    suspend fun getBook(id: Long): BookEntity? = withContext(Dispatchers.IO) { dao.getById(id) }

    suspend fun saveProgress(id: Long, page: Int) {
        withContext(Dispatchers.IO) { dao.saveProgress(id, page, System.currentTimeMillis()) }
    }

    fun observeBookmarks(bookId: Long) = bookmarkDao.observe(bookId)

    suspend fun toggleBookmark(bookId: Long, page: Int) {
        withContext(Dispatchers.IO) {
            if (bookmarkDao.countAt(bookId, page) > 0) {
                bookmarkDao.deleteAt(bookId, page)
            } else {
                bookmarkDao.insert(
                    BookmarkEntity(
                        bookId = bookId,
                        page = page,
                        title = tr("পৃষ্ঠা {0}", page + 1),
                        createdAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    suspend fun deleteBookmark(id: Long) {
        withContext(Dispatchers.IO) { bookmarkDao.deleteById(id) }
    }

    private val booksDir get() = File(context.filesDir, "books").apply { mkdirs() }
    private val coversDir get() = File(context.filesDir, "covers").apply { mkdirs() }

    /** PDF-এর একটি কপি অ্যাপের নিজস্ব Storage-এ রাখা হয়; ফলে কোনো Permission লাগে না। */
    suspend fun import(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val name = displayName(uri)
        val tmp = File(booksDir, "${UUID.randomUUID()}.pdf")
        try {
            val md = MessageDigest.getInstance("SHA-256")
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext ImportResult.Failed(name, tr("ফাইলটি খোলা যায়নি"))
            input.use { inp ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = inp.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            }
            val hash = md.digest().joinToString("") { "%02x".format(it) }
            dao.findByHash(hash)?.let {
                tmp.delete()
                return@withContext ImportResult.Duplicate(it.title)
            }

            val info = PdfTools.inspect(tmp)
            val coverFile = File(coversDir, "$hash.jpg")
            coverFile.outputStream().use { info.cover.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            info.cover.recycle()

            val title = name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
                .replace('_', ' ').trim().ifEmpty { tr("নামহীন বই") }
            dao.insert(
                BookEntity(
                    title = title,
                    fileName = name,
                    filePath = tmp.absolutePath,
                    coverPath = coverFile.absolutePath,
                    pageCount = info.pageCount,
                    fileSize = tmp.length(),
                    sha256 = hash,
                    addedAt = System.currentTimeMillis(),
                )
            )
            ImportResult.Added(title)
        } catch (e: SecurityException) {
            tmp.delete()
            ImportResult.Failed(name, tr("পাসওয়ার্ড-সুরক্ষিত PDF (এখনো সমর্থিত নয়)"))
        } catch (e: IOException) {
            tmp.delete()
            ImportResult.Failed(name, tr("ফাইলটি নষ্ট বা বৈধ PDF নয়"))
        } catch (e: Exception) {
            tmp.delete()
            ImportResult.Failed(name, tr("ইমপোর্ট করা যায়নি"))
        }
    }

    /**
     * Download Manager-এর যাচাইকৃত PDF লাইব্রেরিতে যোগ করে (ফাইলটি অ্যাপের books ফোল্ডারে সরানো হয়)।
     * ফেরত: ফলাফল ও বইয়ের id (Duplicate হলে আগের বইয়ের id)।
     */
    suspend fun importDownloaded(src: File, fileName: String, title: String, author: String): Pair<ImportResult, Long?> =
        withContext(Dispatchers.IO) {
            val displayTitle = title.trim().ifEmpty { fileName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "") }
                .ifEmpty { tr("নামহীন বই") }
            val dest = File(booksDir, "${UUID.randomUUID()}.pdf")
            try {
                val md = MessageDigest.getInstance("SHA-256")
                src.inputStream().use { inp ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = inp.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                    }
                }
                val hash = md.digest().joinToString("") { "%02x".format(it) }
                dao.findByHash(hash)?.let {
                    src.delete()
                    return@withContext Pair(ImportResult.Duplicate(it.title), it.id)
                }
                if (!src.renameTo(dest)) {
                    src.copyTo(dest, overwrite = true)
                    src.delete()
                }
                val info = PdfTools.inspect(dest)
                val coverFile = File(coversDir, "$hash.jpg")
                coverFile.outputStream().use { info.cover.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                info.cover.recycle()
                val id = dao.insert(
                    BookEntity(
                        title = displayTitle,
                        author = author.trim(),
                        fileName = fileName,
                        filePath = dest.absolutePath,
                        coverPath = coverFile.absolutePath,
                        pageCount = info.pageCount,
                        fileSize = dest.length(),
                        sha256 = hash,
                        addedAt = System.currentTimeMillis(),
                    )
                )
                Pair(ImportResult.Added(displayTitle), id)
            } catch (e: SecurityException) {
                dest.delete(); src.delete()
                Pair(ImportResult.Failed(fileName, tr("পাসওয়ার্ড-সুরক্ষিত PDF")), null)
            } catch (e: IOException) {
                dest.delete(); src.delete()
                Pair(ImportResult.Failed(fileName, tr("ফাইলটি নষ্ট বা বৈধ PDF নয়")), null)
            } catch (e: Exception) {
                dest.delete(); src.delete()
                Pair(ImportResult.Failed(fileName, tr("লাইব্রেরিতে যোগ করা যায়নি")), null)
            }
        }

    suspend fun edit(book: BookEntity, title: String, author: String) = withContext(Dispatchers.IO) {
        dao.update(book.copy(title = title.trim().ifEmpty { book.title }, author = author.trim()))
    }

    /** লাইব্রেরি থেকে সরায় এবং অ্যাপের ভেতরের কপি মোছে। আপনার মূল PDF অক্ষত থাকে। */
    suspend fun remove(book: BookEntity) = withContext(Dispatchers.IO) {
        dao.delete(book)
        bookmarkDao.deleteForBook(book.id)
        File(book.filePath).delete()
        book.coverPath?.let { File(it).delete() }
    }

    fun totalStorageBytes(books: List<BookEntity>): Long = books.sumOf { it.fileSize }

    private fun displayName(uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: "book.pdf"
}
