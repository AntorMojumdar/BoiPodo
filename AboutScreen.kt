package com.antor.boipodo.ui

import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build as BuildIcon
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.antor.boipodo.update.UpdateChecker
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLinks {
    const val DEVELOPER_NAME = "Antor Mojumdar"
    const val DEVELOPER_PROFILE = "https://github.com/AntorMojumdar"
    const val SUPPORT = "https://chakhawan.com/antormojumdar"
    const val PRIVACY_FULL = "${UpdateChecker.REPO_URL}/blob/main/PRIVACY.md"
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun bugUrl(ctx: Context): String =
        "${UpdateChecker.REPO_URL}/issues/new?labels=bug&title=${enc("[Bug] ")}&body=${enc(
            "সমস্যার বিবরণ:\n\nকীভাবে ঘটালাম:\n\n---\n" + deviceInfo(ctx)
        )}"

    fun featureUrl(): String =
        "${UpdateChecker.REPO_URL}/issues/new?labels=enhancement&title=${enc("[Feature] ")}&body=${enc("আপনার প্রস্তাব:\n")}"

    fun deviceInfo(ctx: Context): String =
        "BoiPodo ${UpdateChecker.currentVersion(ctx)} (${versionCode(ctx)})\n" +
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
            "ডিভাইস: ${Build.MANUFACTURER} ${Build.MODEL}"

    fun versionCode(ctx: Context): Long = runCatching {
        PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))
    }.getOrDefault(0L)
}

private data class Release(val version: String, val date: String, val notes: List<String>)

private val RELEASES = listOf(
    Release(
        "1.1.0", "ডিসেম্বর ২০২৬",
        listOf(
            "নতুন “আবিষ্কার”: নাম, লেখক বা ISBN দিয়ে বৈধ উৎসে বই খোঁজা (Internet Archive, Open Library, Project Gutenberg)",
            "ডাউনলোড ম্যানেজার: ব্যাকগ্রাউন্ড ডাউনলোড, বিরতি/চালু, কিউ, পুনরায় চেষ্টা, নোটিফিকেশন, ইতিহাস",
            "ডাউনলোড করা PDF নিজে থেকে লাইব্রেরিতে যোগ; ফাইল যাচাই ও ডুপ্লিকেট শনাক্ত",
            "নতুন নেভিগেশন (লাইব্রেরি / আবিষ্কার / সেটিংস), আরও পরিচ্ছন্ন Material 3 ডিজাইন, অনবোর্ডিং",
            "“সম্পর্কে” পাতা: ডেভেলপার, বাগ রিপোর্ট, ফিচার প্রস্তাব, গোপনীয়তা নীতি, ওপেন-সোর্স লাইসেন্স",
        ),
    ),
    Release(
        "1.0.0", "প্রথম প্রকাশ",
        listOf(
            "PDF Import ও Digital Bookshelf",
            "Page Curl রিডার, Double Page, Zoom",
            "বুকমার্ক ও পড়ার অগ্রগতি, লাইট/সেপিয়া/ডার্ক থিম",
            "অ্যাপের ভেতরে আপডেট-চেকার",
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    var page by rememberSaveable { mutableStateOf("main") }
    BackHandler { if (page == "main") onBack() else page = "main" }
    val title = when (page) {
        "privacy" -> "গোপনীয়তা নীতি"
        "licenses" -> "ওপেন-সোর্স লাইসেন্স"
        "whatsnew" -> "নতুন কী"
        "build" -> "সংস্করণ ও বিল্ড"
        else -> "সম্পর্কে"
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { if (page == "main") onBack() else page = "main" }) {
                        Icon(Icons.Filled.ArrowBack, "পিছনে")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (page) {
                "privacy" -> PrivacyPage()
                "licenses" -> LicensesPage()
                "whatsnew" -> WhatsNewPage()
                "build" -> BuildPage()
                else -> MainPage { page = it }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MainPage(go: (String) -> Unit) {
    val ctx = LocalContext.current
    Box(
        Modifier.fillMaxWidth().background(MaterialTheme.extras.heroGradient),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CircleBadgeEmoji("📖")
            Text("BoiPodo (বইপড়ো)", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(
                "সংস্করণ ${UpdateChecker.currentVersion(ctx)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    PremiumCard {
        Text("আমাদের লক্ষ্য", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            "PDF নয়, বই পড়ো। বইপড়ো একটি হালকা, অফলাইন-বান্ধব ও গোপনীয়তা-সচেতন বই-পাঠের অ্যাপ — " +
                "যেখানে পড়া হয় বাস্তব বইয়ের অনুভূতিতে, আর বৈধ উৎস থেকে বই খুঁজে নামানো যায়।",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    PremiumCard(icon = Icons.Filled.Person, title = "ডেভেলপার") {
        Text(AppLinks.DEVELOPER_NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "বইপড়োর নির্মাতা ও রক্ষণাবেক্ষণকারী। ওপেন-সোর্স প্রজেক্ট (MIT)।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { openLink(ctx, AppLinks.DEVELOPER_PROFILE) }, modifier = Modifier.fillMaxWidth()) { Text("ডেভেলপার প্রোফাইল") }
    }
    PremiumCard(icon = Icons.Filled.Favorite, title = "ডেভেলপারকে সমর্থন করুন (ঐচ্ছিক)") {
        Text(
            "অ্যাপের কোনো ফিচার এর ওপর নির্ভর করে না, কোনো বাধ্যবাধকতাও নেই। ভালো লাগলে চাইলে সমর্থন জানাতে পারেন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { openLink(ctx, AppLinks.SUPPORT) }, modifier = Modifier.fillMaxWidth()) { Text("Chakhawan-এ যান") }
    }

    PremiumCard {
        PremiumRow("বাগ রিপোর্ট করুন", icon = Icons.Filled.BugReport, trailing = { ChevronIcon() }) { openLink(ctx, AppLinks.bugUrl(ctx)) }
        PremiumRow("ফিচার প্রস্তাব করুন", icon = Icons.Filled.Lightbulb, trailing = { ChevronIcon() }) { openLink(ctx, AppLinks.featureUrl()) }
        PremiumRow("নতুন কী (Release Notes)", icon = Icons.Filled.NewReleases, trailing = { ChevronIcon() }) { go("whatsnew") }
        PremiumRow("গোপনীয়তা নীতি", icon = Icons.Filled.Policy, trailing = { ChevronIcon() }) { go("privacy") }
        PremiumRow("ওপেন-সোর্স লাইসেন্স", icon = Icons.Filled.Gavel, trailing = { ChevronIcon() }) { go("licenses") }
        PremiumRow("সংস্করণ ও বিল্ড তথ্য", icon = Icons.Filled.BuildIcon, trailing = { ChevronIcon() }) { go("build") }
    }
}

@Composable
private fun ChevronIcon() {
    Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CircleBadgeEmoji(emoji: String) {
    Box(
        Modifier
            .padding(bottom = 2.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.displayMedium)
    }
}

@Composable
private fun PrivacyPage() {
    val ctx = LocalContext.current
    PremiumCard(icon = Icons.Filled.Policy, title = "সংক্ষেপে") {
        Text(
            "• কোনো লগইন, অ্যাকাউন্ট, বিজ্ঞাপন বা Analytics নেই।\n" +
                "• আপনার PDF, বুকমার্ক ও পড়ার অগ্রগতি শুধু আপনার ফোনে থাকে; কোথাও পাঠানো হয় না।\n" +
                "• “আবিষ্কার” ব্যবহার করলে আপনার লেখা খোঁজার শব্দ (নাম/লেখক/ISBN) বইয়ের উৎস সার্ভারে (Internet Archive, Open Library, Project Gutenberg-এর Gutendex) পাঠানো হয়। আপনার নাম, ডিভাইস-আইডি বা অন্য ব্যক্তিগত তথ্য পাঠানো হয় না; তবে ইন্টারনেট সংযোগের সাধারণ তথ্য (যেমন IP ঠিকানা) সেই সার্ভারগুলো দেখতে পারে।\n" +
                "• খোঁজার ইতিহাস ও ডাউনলোডের তালিকা শুধু ফোনে সংরক্ষিত; সেটিংস/ইতিহাস থেকে যেকোনো সময় মোছা যায়।\n" +
                "• ডাউনলোড চলাকালীন নোটিফিকেশন দেখাতে অনুমতি চাওয়া হয় (ঐচ্ছিক)। Storage Permission লাগে না।\n" +
                "• আপডেট খোঁজা শুধু GitHub Releases-এ করা হয় এবং বন্ধ করা যায়।\n" +
                "• ডাউনলোড শুধু বৈধভাবে বিতরণযোগ্য (পাবলিক ডোমেইন / উন্মুক্ত-অ্যাক্সেস) বইয়ের জন্য।",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedButton(onClick = { openLink(ctx, AppLinks.PRIVACY_FULL) }, modifier = Modifier.fillMaxWidth()) { Text("পূর্ণ নীতি (GitHub)") }
    }
}

@Composable
private fun LicensesPage() {
    val ctx = LocalContext.current
    val items = listOf(
        Triple("BoiPodo", "MIT License", AppLinks.DEVELOPER_PROFILE + "/BoiPodo/blob/main/LICENSE"),
        Triple("Kotlin ও kotlinx.coroutines", "Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
        Triple("AndroidX (Core, Lifecycle, Activity, Room)", "Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
        Triple("Jetpack Compose ও Material 3", "Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
        Triple("Material Icons", "Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    )
    items.forEach { (name, lic, url) ->
        PremiumCard {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(lic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { openLink(ctx, url) }, modifier = Modifier.fillMaxWidth()) { Text("লাইসেন্স দেখুন") }
        }
    }
    Text("বইয়ের তথ্য ও ফাইলের উৎস", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Text(
        "Internet Archive (archive.org), Open Library (openlibrary.org) এবং Project Gutenberg (Gutendex API)-এর " +
            "সার্ভিস ও শর্ত প্রযোজ্য। বইয়ের কপিরাইট অবস্থা সংশ্লিষ্ট উৎস নির্ধারণ করে; বইপড়ো শুধু বৈধভাবে বিতরণযোগ্য বই দেখায়।",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun WhatsNewPage() {
    RELEASES.forEach { r ->
        PremiumCard {
            Text("${r.version} — ${r.date}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            r.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun BuildPage() {
    val ctx = LocalContext.current
    val updated = runCatching {
        val t = ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(t))
    }.getOrDefault("অজানা")
    PremiumCard(icon = Icons.Filled.BuildIcon, title = "বিল্ড তথ্য") {
        Text(
            "সংস্করণ: ${UpdateChecker.currentVersion(ctx)}\n" +
                "বিল্ড (versionCode): ${AppLinks.versionCode(ctx)}\n" +
                "প্যাকেজ: ${ctx.packageName}\n" +
                "ইনস্টল/আপডেটের সময়: $updated\n" +
                "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
                "ডিভাইস: ${Build.MANUFACTURER} ${Build.MODEL}",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
