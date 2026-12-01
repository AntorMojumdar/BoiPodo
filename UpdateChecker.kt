package com.antor.boipodo.update

import com.antor.boipodo.ui.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class ReleaseInfo(
    val version: String,
    val tag: String,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long,
    val sha256: String?,
    val pageUrl: String,
)

sealed interface CheckResult {
    data class Available(val info: ReleaseInfo) : CheckResult
    data class UpToDate(val latest: String) : CheckResult
    data class Failed(val message: String) : CheckResult
}

sealed interface DownloadResult {
    data class Ok(val file: File) : DownloadResult
    data class Fail(val message: String) : DownloadResult
}

/**
 * GitHub Releases থেকে আপডেট খোঁজা, ডাউনলোড, SHA-256 যাচাই ও ইনস্টলার চালু করা।
 * - শুধু HTTPS ও GitHub-এর হোস্ট গ্রহণযোগ্য
 * - `/releases/latest` শুধু স্থিতিশীল (Pre-release নয়) রিলিজ দেয়
 * - SHA-256 না মিললে বা না পাওয়া গেলে ইনস্টল করা হয় না
 */
object UpdateChecker {
    const val REPO = "AntorMojumdar/BoiPodo"
    const val REPO_URL = "https://github.com/$REPO"

    fun currentVersion(ctx: Context): String =
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "0.0.0"

    private fun currentVersionCode(ctx: Context): Long =
        runCatching {
            PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))
        }.getOrDefault(0L)

    /** "v1.2.3" বা "1.2.3-beta" — শুধু প্রথম তিনটি সংখ্যা তুলনা করা হয় */
    fun isNewer(latest: String, current: String): Boolean {
        fun parts(v: String): List<Int> {
            val nums = Regex("\\d+").findAll(v.substringBefore('-')).mapNotNull { it.value.toIntOrNull() }.toList()
            return List(3) { nums.getOrElse(it) { 0 } }
        }
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until 3) {
            if (a[i] != b[i]) return a[i] > b[i]
        }
        return false
    }

    private fun trustedHttps(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        val host = runCatching { URL(url).host.lowercase() }.getOrNull() ?: return false
        return host == "github.com" || host.endsWith(".github.com") || host.endsWith(".githubusercontent.com")
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "BoiPodo-Updater")
        }

    suspend fun check(ctx: Context): CheckResult = withContext(Dispatchers.IO) { checkBlocking(ctx) }

    private fun checkBlocking(ctx: Context): CheckResult {
        var conn: HttpURLConnection? = null
        try {
            conn = open("https://api.github.com/repos/$REPO/releases/latest")
            when (val code = conn.responseCode) {
                200 -> Unit
                404 -> return CheckResult.Failed(tr("এখনো কোনো স্থিতিশীল রিলিজ প্রকাশিত হয়নি"))
                403, 429 -> return CheckResult.Failed(tr("GitHub-এর অনুরোধ-সীমা পেরিয়ে গেছে। কিছুক্ষণ পরে আবার চেষ্টা করুন"))
                else -> return CheckResult.Failed(tr("আপডেট সার্ভার সাড়া দিচ্ছে না (কোড {0})", code))
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name")
            val version = tag.removePrefix("v")
            val current = currentVersion(ctx)
            if (!isNewer(version, current)) return CheckResult.UpToDate(version)

            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = 0L
            var digest: String? = null
            var shaUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    val url = a.optString("browser_download_url")
                    when {
                        name.endsWith(".apk", true) && apkUrl == null -> {
                            apkUrl = url
                            apkName = name
                            apkSize = a.optLong("size")
                            val d = a.optString("digest")
                            if (d.startsWith("sha256:")) digest = d.removePrefix("sha256:")
                        }
                        name.endsWith(".apk.sha256", true) -> shaUrl = url
                    }
                }
            }
            if (apkUrl == null || apkName == null) {
                return CheckResult.Failed(tr("এই রিলিজে APK ফাইল পাওয়া যায়নি"))
            }
            if (!trustedHttps(apkUrl)) return CheckResult.Failed(tr("ডাউনলোড লিংকটি নিরাপদ নয়, তাই বাতিল করা হয়েছে"))

            var sha: String? = null
            if (shaUrl != null && trustedHttps(shaUrl)) {
                sha = runCatching { fetchHash(shaUrl) }.getOrNull()
            }
            if (sha == null && digest != null && Regex("[0-9a-fA-F]{64}").matches(digest)) sha = digest.lowercase()

            return CheckResult.Available(
                ReleaseInfo(
                    version = version,
                    tag = tag,
                    notes = json.optString("body").ifBlank { tr("বিস্তারিত নেই") },
                    apkUrl = apkUrl,
                    apkName = apkName,
                    apkSize = apkSize,
                    sha256 = sha,
                    pageUrl = json.optString("html_url", REPO_URL),
                )
            )
        } catch (e: IOException) {
            return CheckResult.Failed(tr("ইন্টারনেট সংযোগ নেই বা সার্ভারে পৌঁছানো যায়নি"))
        } catch (e: Exception) {
            return CheckResult.Failed(tr("আপডেটের তথ্য পড়া যায়নি"))
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchHash(url: String): String? {
        val c = open(url)
        try {
            if (c.responseCode != 200) return null
            val text = c.inputStream.bufferedReader().use { it.readText() }
            return Regex("[0-9a-fA-F]{64}").find(text)?.value?.lowercase()
        } finally {
            c.disconnect()
        }
    }

    suspend fun download(ctx: Context, info: ReleaseInfo, onProgress: (Float) -> Unit): DownloadResult =
        withContext(Dispatchers.IO) { downloadBlocking(ctx, info, onProgress) }

    private fun downloadBlocking(ctx: Context, info: ReleaseInfo, onProgress: (Float) -> Unit): DownloadResult {
        val expected = info.sha256
            ?: return DownloadResult.Fail(tr("এই রিলিজে SHA-256 যাচাই-কোড নেই, তাই নিরাপত্তার জন্য ইনস্টল বন্ধ রাখা হলো"))
        if (!trustedHttps(info.apkUrl)) return DownloadResult.Fail(tr("ডাউনলোড লিংকটি নিরাপদ নয়"))

        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, info.apkName)
        var conn: HttpURLConnection? = null
        try {
            conn = open(info.apkUrl)
            if (conn.responseCode != 200) return DownloadResult.Fail(tr("ডাউনলোড শুরু করা যায়নি (কোড {0})", conn.responseCode))
            if (conn.url.protocol != "https") return DownloadResult.Fail(tr("অনিরাপদ সংযোগ শনাক্ত হয়েছে"))
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSize
            val md = MessageDigest.getInstance("SHA-256")
            var done = 0L
            conn.inputStream.use { input ->
                out.outputStream().use { os ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                        os.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            if (total > 0 && done != total) {
                out.delete()
                return DownloadResult.Fail(tr("ডাউনলোড অসম্পূর্ণ থেকে গেছে, আবার চেষ্টা করুন"))
            }
            val actual = md.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(expected, ignoreCase = true)) {
                out.delete()
                return DownloadResult.Fail(tr("SHA-256 মেলেনি — ফাইলটি নষ্ট বা পরিবর্তিত, তাই বাতিল করা হয়েছে"))
            }
            val pkg = ctx.packageManager.getPackageArchiveInfo(out.path, 0)
            if (pkg == null || pkg.packageName != ctx.packageName) {
                out.delete()
                return DownloadResult.Fail(tr("এটি বৈধ BoiPodo APK নয়"))
            }
            if (PackageInfoCompat.getLongVersionCode(pkg) <= currentVersionCode(ctx)) {
                out.delete()
                return DownloadResult.Fail(tr("ডাউনলোড করা APK বর্তমান সংস্করণের চেয়ে নতুন নয়"))
            }
            return DownloadResult.Ok(out)
        } catch (e: IOException) {
            out.delete()
            return DownloadResult.Fail(tr("ডাউনলোড মাঝপথে থেমে গেছে, আবার চেষ্টা করুন"))
        } catch (e: Exception) {
            out.delete()
            return DownloadResult.Fail(tr("ডাউনলোড করা যায়নি"))
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstall(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    fun unknownSourcesIntent(ctx: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Android-এর নিজস্ব ইনস্টলার চালু করে — ব্যবহারকারীর অনুমোদন ছাড়া ইনস্টল হয় না। */
    fun installIntent(ctx: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
