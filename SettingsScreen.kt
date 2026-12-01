package com.antor.boipodo.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.data.BookEntity
import com.antor.boipodo.update.UpdateChecker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    library: LibraryViewModel,
    updates: UpdateViewModel,
    onAbout: () -> Unit,
    onDownloads: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val books by library.all.collectAsStateWithLifecycle()
    val totalBytes by library.totalBytes.collectAsStateWithLifecycle()
    val grid by library.grid.collectAsStateWithLifecycle()
    val sort by library.sort.collectAsStateWithLifecycle()
    val update by updates.state.collectAsStateWithLifecycle()
    var removing by remember { mutableStateOf<BookEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(tr("সেটিংস"), fontWeight = FontWeight.Bold) },
                navigationIcon = { if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, tr("পিছনে")) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ---------- ভাষা ----------
            PremiumCard(title = tr("ভাষা"), icon = Icons.Filled.Translate) {
                LanguageChips(current = settings.language, onSelect = { settings.updateLanguage(it) })
                Text(
                    tr("অ্যাপের ভাষা বদলালে সঙ্গে সঙ্গে প্রযোজ্য হয়। “ফোনের ভাষা” বাছলে ফোনের ভাষা অনুসরণ করবে।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ---------- পড়া ----------
            PremiumCard(title = tr("পড়ার সেটিংস"), icon = Icons.Filled.AutoStories) {
                Text(tr("পৃষ্ঠা উল্টানোর অ্যানিমেশন"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimMode.entries.forEach { m ->
                        FilterChip(selected = settings.animMode == m, onClick = { settings.updateAnim(m) }, label = { Text(tr(m.label)) })
                    }
                }
                PremiumSwitchRow(
                    tr("দুই পৃষ্ঠা একসঙ্গে"), settings.doublePage,
                    icon = Icons.Filled.ViewColumn,
                    subtitle = tr("শুধু ল্যান্ডস্কেপ মোডে কাজ করে"),
                ) { settings.updateDoublePage(it) }
                PremiumSwitchRow(
                    tr("বই খুললে ফুলস্ক্রিনে পড়া"), settings.fullscreenDefault,
                    icon = Icons.Filled.Fullscreen,
                ) { settings.updateFullscreenDefault(it) }
                Text(
                    tr("পড়ার দিক: বাঁ থেকে ডানে (ডান থেকে বাঁয়ে পড়ার সুবিধা এখনো যোগ হয়নি)"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ---------- চেহারা ----------
            PremiumCard(title = tr("চেহারা"), icon = Icons.Filled.Palette) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { t ->
                        FilterChip(selected = settings.theme == t, onClick = { settings.updateTheme(t) }, label = { Text(tr(t.label)) })
                    }
                }
            }

            // ---------- ডাউনলোড ----------
            PremiumCard(title = tr("ডাউনলোড"), icon = Icons.Filled.Download) {
                PremiumSwitchRow(
                    tr("শুধু Wi-Fi/মিটারবিহীন সংযোগে ডাউনলোড"), settings.wifiOnly,
                    icon = Icons.Filled.Wifi,
                ) { settings.updateWifiOnly(it) }
                OutlinedButton(onClick = onDownloads, modifier = Modifier.fillMaxWidth()) { Text(tr("ডাউনলোড ম্যানেজার খুলুন")) }
            }

            // ---------- লাইব্রেরি ----------
            PremiumCard(title = tr("লাইব্রেরি"), icon = Icons.Filled.GridView) {
                PremiumSwitchRow(tr("গ্রিড ভিউ (বন্ধ থাকলে লিস্ট)"), grid, icon = Icons.Filled.GridView) { library.toggleGrid() }
                Text(tr("সাজানোর ধরন"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SortMode.entries.forEach { m ->
                        FilterChip(selected = sort == m, onClick = { library.setSort(m) }, label = { Text(tr(m.label)) })
                    }
                }
            }

            // ---------- স্টোরেজ ----------
            PremiumCard(title = tr("স্টোরেজ"), icon = Icons.Filled.Storage) {
                Text(
                    tr("মোট ব্যবহৃত: {0} ({1} টি বই)", Formatter.formatShortFileSize(context, totalBytes), books.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    tr("আমদানি করা বইয়ের কপি অ্যাপের নিজস্ব জায়গায় থাকে। সরালে শুধু সেই কপি মোছে, আপনার মূল PDF অক্ষত থাকে।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (books.isEmpty()) {
                    Text(tr("কোনো বই নেই"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                books.sortedByDescending { it.fileSize }.forEach { b ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.title, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                Formatter.formatShortFileSize(context, b.fileSize),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { removing = b }) { Text(tr("সরান")) }
                    }
                }
            }

            // ---------- আপডেট ----------
            PremiumCard(title = tr("আপডেট"), icon = Icons.Filled.SystemUpdate) {
                Text(tr("বর্তমান সংস্করণ: {0}", updates.currentVersion()), style = MaterialTheme.typography.titleSmall)
                PremiumSwitchRow(
                    tr("অ্যাপ চালু হলে নিজে থেকে আপডেট খুঁজুন"), settings.autoUpdateCheck,
                ) { settings.updateAutoUpdateCheck(it) }
                UpdateSection(update, updates, context)
                Text(
                    tr("ইন্টারনেট ব্যবহৃত হয় বই খোঁজা/ডাউনলোড (শুধু বৈধ উৎস) ও আপডেট খোঁজার জন্য। আপনার PDF বা পড়ার তথ্য কখনো পাঠানো হয় না।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ---------- সম্পর্কে ----------
            PremiumCard(title = tr("সম্পর্কে"), icon = Icons.Filled.Info) {
                Text(tr("BoiPodo (বইপড়ো) — PDF নয়, বই পড়ো।"), style = MaterialTheme.typography.bodyMedium)
                Text(
                    tr("সংস্করণ: {0}", updates.currentVersion()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onAbout, modifier = Modifier.fillMaxWidth()) { Text(tr("সম্পর্কে, গোপনীয়তা ও লাইসেন্স")) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    removing?.let { b ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(tr("বইটি সরাবেন?")) },
            text = {
                Text(tr("“{0}”-এর অ্যাপের ভেতরের কপি, বুকমার্ক ও পড়ার অগ্রগতি মুছে যাবে। আপনার মূল PDF ফাইল মুছবে না।", b.title))
            },
            confirmButton = { TextButton(onClick = { library.remove(b); removing = null }) { Text(tr("সরান")) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(tr("বাতিল")) } },
        )
    }
}

@Composable
private fun UpdateSection(update: UpdateUi, updates: UpdateViewModel, context: Context) {
    when (val u = update) {
        UpdateUi.Idle -> OutlinedButton(onClick = { updates.check(manual = true) }, modifier = Modifier.fillMaxWidth()) { Text(tr("আপডেট খুঁজুন")) }
        UpdateUi.Checking -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(Modifier.padding(4.dp))
            Text(tr("খোঁজা হচ্ছে…"))
        }
        is UpdateUi.UpToDate -> {
            Text(tr("আপনি সর্বশেষ সংস্করণ ({0}) ব্যবহার করছেন ✓", u.version))
            OutlinedButton(onClick = { updates.check(manual = true) }, modifier = Modifier.fillMaxWidth()) { Text(tr("আবার খুঁজুন")) }
        }
        is UpdateUi.Available -> {
            Text(tr("নতুন সংস্করণ পাওয়া গেছে: {0}", u.info.version), style = MaterialTheme.typography.titleSmall)
            Text(tr("নতুন কী আছে:"), style = MaterialTheme.typography.labelLarge)
            Text(u.info.notes, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { updates.download(u.info) }, modifier = Modifier.fillMaxWidth()) { Text(tr("ডাউনলোড করুন")) }
        }
        is UpdateUi.Downloading -> {
            Text(tr("ডাউনলোড হচ্ছে… {0}%", (u.progress * 100).toInt()))
            LinearProgressIndicator(progress = { u.progress }, modifier = Modifier.fillMaxWidth())
        }
        is UpdateUi.Ready -> {
            Text(tr("ডাউনলোড ও SHA-256 যাচাই সম্পন্ন ✓ ({0})", u.info.version))
            Button(onClick = {
                if (UpdateChecker.canInstall(context)) {
                    runCatching { context.startActivity(UpdateChecker.installIntent(context, u.file)) }
                } else {
                    // প্রথমবার: ব্যবহারকারী নিজে অনুমতি দেবেন; এরপর আবার "ইনস্টল করুন" চাপবেন
                    runCatching { context.startActivity(UpdateChecker.unknownSourcesIntent(context)) }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(tr("ইনস্টল করুন")) }
            Text(
                tr("ইনস্টল ব্লক করা থাকলে খোলা পাতায় BoiPodo-কে অনুমতি দিয়ে ফিরে এসে আবার “ইনস্টল করুন” চাপুন।"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        is UpdateUi.Failed -> {
            Text(u.message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { updates.check(manual = true) }, modifier = Modifier.fillMaxWidth()) { Text(tr("আবার চেষ্টা করুন")) }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
