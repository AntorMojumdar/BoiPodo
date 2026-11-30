package com.antor.boipodo.download

import android.content.Context
import com.antor.boipodo.discover.FormatType
import org.json.JSONArray
import org.json.JSONObject

/** ডাউনলোড তালিকা/ইতিহাস — Local SharedPreferences-এ JSON (Room Database অপরিবর্তিত থাকে) */
class DownloadStore(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("downloads", Context.MODE_PRIVATE)

    fun load(): List<DownloadItem> = runCatching {
        val a = JSONArray(prefs.getString("items_v1", "[]"))
        (0 until a.length()).mapNotNull { i -> runCatching { fromJson(a.getJSONObject(i)) }.getOrNull() }
    }.getOrDefault(emptyList())

    fun save(items: List<DownloadItem>) {
        // শেষ হওয়া/ব্যর্থ ইতিহাস সর্বোচ্চ ১০০টি
        val finished = items.filter { !it.isActive && it.status != DlStatus.PAUSED }
            .sortedByDescending { it.finishedAt }.drop(100).map { it.id }.toSet()
        val a = JSONArray()
        items.filter { it.id !in finished }.forEach { a.put(toJson(it)) }
        prefs.edit().putString("items_v1", a.toString()).apply()
    }

    private fun toJson(i: DownloadItem) = JSONObject().apply {
        put("id", i.id); put("bookKey", i.bookKey); put("title", i.title); put("author", i.author)
        put("coverUrl", i.coverUrl ?: JSONObject.NULL)
        put("format", i.format.name); put("url", i.url); put("fileName", i.fileName)
        put("expectedSize", i.expectedSize); put("md5", i.md5 ?: JSONObject.NULL)
        put("sourceName", i.sourceName); put("sourceUrl", i.sourceUrl)
        put("status", i.status.name); put("downloaded", i.downloaded); put("total", i.total)
        put("error", i.error ?: JSONObject.NULL); put("filePath", i.filePath ?: JSONObject.NULL)
        put("libraryBookId", i.libraryBookId ?: JSONObject.NULL)
        put("createdAt", i.createdAt); put("finishedAt", i.finishedAt)
    }

    private fun JSONObject.optStr(k: String): String? =
        if (isNull(k)) null else optString(k, "").ifEmpty { null }

    private fun fromJson(o: JSONObject) = DownloadItem(
        id = o.getString("id"),
        bookKey = o.getString("bookKey"),
        title = o.getString("title"),
        author = o.optString("author", ""),
        coverUrl = o.optStr("coverUrl"),
        format = FormatType.valueOf(o.getString("format")),
        url = o.getString("url"),
        fileName = o.getString("fileName"),
        expectedSize = o.optLong("expectedSize", 0L),
        md5 = o.optStr("md5"),
        sourceName = o.optString("sourceName", ""),
        sourceUrl = o.optString("sourceUrl", ""),
        status = DlStatus.valueOf(o.getString("status")),
        downloaded = o.optLong("downloaded", 0L),
        total = o.optLong("total", 0L),
        error = o.optStr("error"),
        filePath = o.optStr("filePath"),
        libraryBookId = if (o.isNull("libraryBookId")) null else o.optLong("libraryBookId"),
        createdAt = o.optLong("createdAt", 0L),
        finishedAt = o.optLong("finishedAt", 0L),
    )
}
