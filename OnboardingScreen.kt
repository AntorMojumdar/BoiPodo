package com.antor.boipodo.ui

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File

object OnboardingPrefs {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** আগে থেকে বই থাকা (আপডেট করা) ব্যবহারকারীকে অনবোর্ডিং দেখানো হয় না */
    fun isDone(ctx: Context): Boolean {
        val p = prefs(ctx)
        if (p.getBoolean("onboarding_done", false)) return true
        if (File(ctx.filesDir, "books").exists()) {
            p.edit().putBoolean("onboarding_done", true).apply()
            return true
        }
        return false
    }

    fun markDone(ctx: Context) { prefs(ctx).edit().putBoolean("onboarding_done", true).apply() }
}

private data class Slide(val emoji: String, val title: String, val text: String)

private val SLIDES = listOf(
    Slide("📖", "PDF নয়, বই পড়ো", "বাস্তব বইয়ের মতো পৃষ্ঠা উল্টে পড়ুন। আপনার সংগ্রহ সাজানো থাকবে ডিজিটাল বুকশেলফে।"),
    Slide("🔎", "বৈধ বই আবিষ্কার করুন", "নাম, লেখক বা ISBN দিয়ে খুঁজুন। শুধু পাবলিক ডোমেইন ও উন্মুক্ত-অ্যাক্সেস বই দেখানো হয়; এক ট্যাপে ডাউনলোড হয়ে লাইব্রেরিতে যোগ হয়।"),
    Slide("🔒", "আপনার তথ্য আপনার ফোনে", "কোনো লগইন, বিজ্ঞাপন বা ট্র্যাকিং নেই। অফলাইনে নির্বিঘ্নে পড়ুন।"),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(settings: AppSettings, onFinish: () -> Unit) {
    val pager = rememberPagerState(pageCount = { SLIDES.size })
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == SLIDES.size - 1
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // প্রথম খোলাতেই ভাষা বেছে নেওয়া যায়
        LanguageChips(current = settings.language, onSelect = { settings.updateLanguage(it) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!last) TextButton(onClick = onFinish) { Text(tr("এড়িয়ে যান")) }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val s = SLIDES[i]
            Column(
                Modifier.fillMaxSize().padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(s.emoji, style = MaterialTheme.typography.displayLarge)
                Box(Modifier.size(24.dp))
                Text(tr(s.title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                Box(Modifier.size(12.dp))
                Text(tr(s.text), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 16.dp)) {
            repeat(SLIDES.size) { i ->
                Box(
                    Modifier.size(if (i == pager.currentPage) 10.dp else 8.dp).clip(CircleShape).background(
                        if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }
        Button(
            onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(tr(if (last) "শুরু করুন" else "পরবর্তী")) }
    }
}
