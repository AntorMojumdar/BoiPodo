package com.antor.boipodo.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    onBack: () -> Unit,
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
                title = { Text("সেটিংস") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "পিছনে") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // ---------- পড়া ----------
            Section("পড়ার সেটিংস")
            Text("পৃষ্ঠা উল্টানোর অ্যানিমেশন", style = MaterialTheme.typography.labelLarge)
            AnimMode.entries.forEach { m ->
                FilterChip(selected = settings.animMode == m, onClick = { settings.updateAnim(m) }, label = { Text(m.label) })
            }
            SwitchRow("দুই পৃষ্ঠা একসঙ্গে (শুধু ল্যান্ডস্কেপে)", settings.doublePage) { settings.updateDoublePage(it) }
            SwitchRow("বই খুললে ফুলস্ক্রিনে পড়া", settings.fullscreenDefault) { settings.updateFullscreenDefault(it) }
            Text(
                "পড়ার দিক: বাঁ থেকে ডানে (ডান থেকে বাঁয়ে পড়ার সুবিধা এখনো যোগ হয়নি)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()

            // ---------- চেহারা ----------
            Section("চেহারা")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { t ->
                    FilterChip(selected = settings.theme == t, onClick = { settings.updateTheme(t) }, label = { Text(t.label) })
                }
            }
            HorizontalDivider()

            // ---------- লাইব্রেরি ----------
            Section("লাইব্রেরি")
            SwitchRow("গ্রিড ভিউ (বন্ধ থাকলে লিস্ট)", grid) { library.toggleGrid() }
            Text("সাজানোর ধরন", style = MaterialTheme.typography.labelLarge)
            SortMode.entries.forEach { m ->
                FilterChip(selected = sort == m, onClick = { library.setSort(m) }, label = { Text(m.label) })
            }
            HorizontalDivider()

            // ---------- স্টোরেজ ----------
            Section("স্টোরেজ")
            Text("মোট ব্যবহৃত: ${Formatter.formatShortFileSize(context, totalBytes)} (${books.size} টি বই)")
            Text(
                "আমদানি করা বইয়ের কপি অ্যাপের নিজস্ব জায়গায় থাকে। সরালে শুধু সেই কপি মোছে, আপনার মূল PDF অক্ষত থাকে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (books.isEmpty()) {
                Text("কোনো বই নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    TextButton(onClick = { removing = b }) { Text("সরান") }
                }
            }
            HorizontalDivider()

            // ---------- আপডেট ----------
            Section("আপডেট")
            Text("বর্তমান সংস্করণ: ${updates.currentVersion()}")
            SwitchRow("অ্যাপ চালু হলে নিজে থেকে আপডেট খুঁজুন", settings.autoUpdateCheck) { settings.updateAutoUpdateCheck(it) }
            UpdateSection(update, updates, context)
            Text(
                "ইন্টারনেট শুধু আপডেট খোঁজা ও নামানোর জন্য ব্যবহৃত হয়। আপনার PDF বা পড়ার তথ্য কখনো পাঠানো হয় না।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()

            // ---------- সম্পর্কে ----------
            Section("সম্পর্কে")
            Text("BoiPodo (বইপড়ো) — PDF নয়, বই পড়ো।")
            Text("সংস্করণ: ${updates.currentVersion()}")
            Text("ডেভেলপার: Antor (AntorMojumdar)")
            OutlinedButton(onClick = { openUrl(context, UpdateChecker.REPO_URL) }) { Text("GitHub রিপোজিটরি খুলুন") }
            Text("গোপনীয়তা", style = MaterialTheme.typography.labelLarge)
            Text(
                "• কোনো লগইন, অ্যাকাউন্ট, বিজ্ঞাপন বা Analytics নেই।\n" +
                    "• PDF ও পড়ার সব তথ্য শুধু আপনার ফোনে থাকে।\n" +
                    "• ফাইল নির্বাচনে Android-এর নিরাপদ File Picker ব্যবহৃত হয়, কোনো Storage Permission লাগে না।",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    removing?.let { b ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("বইটি সরাবেন?") },
            text = {
                Text("“${b.title}”-এর অ্যাপের ভেতরের কপি, বুকমার্ক ও পড়ার অগ্রগতি মুছে যাবে। আপনার মূল PDF ফাইল মুছবে না।")
            },
            confirmButton = { TextButton(onClick = { library.remove(b); removing = null }) { Text("সরান") } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("বাতিল") } },
        )
    }
}

@Composable
private fun UpdateSection(update: UpdateUi, updates: UpdateViewModel, context: Context) {
    when (val u = update) {
        UpdateUi.Idle -> OutlinedButton(onClick = { updates.check(manual = true) }) { Text("আপডেট খুঁজুন") }
        UpdateUi.Checking -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(Modifier.padding(4.dp))
            Text("খোঁজা হচ্ছে…")
        }
        is UpdateUi.UpToDate -> {
            Text("আপনি সর্বশেষ সংস্করণ (${u.version}) ব্যবহার করছেন ✓")
            OutlinedButton(onClick = { updates.check(manual = true) }) { Text("আবার খুঁজুন") }
        }
        is UpdateUi.Available -> {
            Text("নতুন সংস্করণ পাওয়া গেছে: ${u.info.version}", style = MaterialTheme.typography.titleSmall)
            Text("নতুন কী আছে:", style = MaterialTheme.typography.labelLarge)
            Text(u.info.notes, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { updates.download(u.info) }) { Text("ডাউনলোড করুন") }
        }
        is UpdateUi.Downloading -> {
            Text("ডাউনলোড হচ্ছে… ${(u.progress * 100).toInt()}%")
            LinearProgressIndicator(progress = { u.progress }, modifier = Modifier.fillMaxWidth())
        }
        is UpdateUi.Ready -> {
            Text("ডাউনলোড ও SHA-256 যাচাই সম্পন্ন ✓ (${u.info.version})")
            Button(onClick = {
                if (UpdateChecker.canInstall(context)) {
                    runCatching { context.startActivity(UpdateChecker.installIntent(context, u.file)) }
                } else {
                    // প্রথমবার: ব্যবহারকারী নিজে অনুমতি দেবেন; এরপর আবার "ইনস্টল করুন" চাপবেন
                    runCatching { context.startActivity(UpdateChecker.unknownSourcesIntent(context)) }
                }
            }) { Text("ইনস্টল করুন") }
            Text(
                "ইনস্টল ব্লক করা থাকলে খোলা পাতায় BoiPodo-কে অনুমতি দিয়ে ফিরে এসে আবার “ইনস্টল করুন” চাপুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        is UpdateUi.Failed -> {
            Text(u.message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { updates.check(manual = true) }) { Text("আবার চেষ্টা করুন") }
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
