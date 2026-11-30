package com.antor.boipodo.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.download.BookDownloader
import com.antor.boipodo.download.DlStatus
import com.antor.boipodo.download.DownloadItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(libraryIds: Set<Long>, onBack: () -> Unit, onOpenBook: (Long) -> Unit) {
    val context = LocalContext.current
    val dl = remember { BookDownloader.get(context) }
    val items by dl.items.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    var confirmClear by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<DownloadItem?>(null) }
    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    LaunchedEffect(Unit) { dl.events.collect { snack.showSnackbar(it) } }

    val queue = items.filter { it.isActive || it.status == DlStatus.PAUSED }.sortedBy { it.createdAt }
    val history = items.filter { it.status == DlStatus.COMPLETED || it.status == DlStatus.FAILED }
        .sortedByDescending { it.finishedAt }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text("ডাউনলোড") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "পিছনে") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "ডাউনলোড ফোল্ডারে ব্যবহৃত: ${Formatter.formatShortFileSize(context, dl.downloadsFolderBytes())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (items.isEmpty()) {
                item { StateMessage("⬇️", "কোনো ডাউনলোড নেই", "“আবিষ্কার” ট্যাব থেকে বই খুঁজে ডাউনলোড করুন।") }
            }
            if (queue.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("চলমান ও বিরতি", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { dl.pauseAll() }) { Text("সব বিরতি") }
                        TextButton(onClick = { dl.resumeAll() }) { Text("সব চালু") }
                    }
                }
                items(queue, key = { it.id }) { it ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(it.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${it.format.label} · ${it.sourceName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            when (it.status) {
                                DlStatus.QUEUED -> Text("কিউতে অপেক্ষা…")
                                DlStatus.VERIFYING -> {
                                    Text("যাচাই ও লাইব্রেরিতে যোগ হচ্ছে…")
                                    LinearProgressIndicator(Modifier.fillMaxWidth())
                                }
                                DlStatus.DOWNLOADING -> {
                                    val size = if (it.total > 0) " / ${Formatter.formatShortFileSize(context, it.total)}" else ""
                                    Text("${Formatter.formatShortFileSize(context, it.downloaded)}$size · ${(it.progress * 100).toInt()}%")
                                    if (it.total > 0) LinearProgressIndicator(progress = { it.progress }, modifier = Modifier.fillMaxWidth())
                                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                                }
                                else -> Text("বিরতিতে — ${Formatter.formatShortFileSize(context, it.downloaded)} নামানো হয়েছে")
                            }
                            it.error?.let { e -> Text(e, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (it.status) {
                                    DlStatus.PAUSED -> OutlinedButton(onClick = { dl.resume(it.id) }) { Text("চালু") }
                                    DlStatus.QUEUED, DlStatus.DOWNLOADING -> OutlinedButton(onClick = { dl.pause(it.id) }) { Text("বিরতি") }
                                    else -> {}
                                }
                                if (it.status != DlStatus.VERIFYING) {
                                    TextButton(onClick = { dl.cancel(it.id) }) { Text("বাতিল") }
                                }
                            }
                        }
                    }
                }
            }
            if (history.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("ইতিহাস", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { confirmClear = true }) { Text("ইতিহাস মুছুন") }
                    }
                }
                items(history, key = { it.id }) { it ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(it.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            val okText = if (it.status == DlStatus.COMPLETED) "সম্পন্ন" else "ব্যর্থ"
                            Text(
                                "$okText · ${it.format.label} · ${df.format(Date(it.finishedAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (it.status == DlStatus.FAILED) {
                                Text(it.error ?: "ডাউনলোড ব্যর্থ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (it.status == DlStatus.FAILED) {
                                    Button(onClick = { dl.resume(it.id) }) { Text("আবার চেষ্টা") }
                                } else {
                                    val lib = it.libraryBookId
                                    val canOpen = (lib != null && lib in libraryIds) || (it.filePath != null && File(it.filePath).exists())
                                    if (canOpen) {
                                        Button(onClick = {
                                            if (lib != null && lib in libraryIds) onOpenBook(lib)
                                            else if (it.filePath != null && !openFileExternally(context, File(it.filePath), it.format.mime)) {
                                                dl.events.tryEmit("EPUB খোলার মতো কোনো অ্যাপ পাওয়া যায়নি")
                                            }
                                        }) { Text(if (lib != null) "পড়ুন" else "খুলুন") }
                                    } else {
                                        Text("ফাইল আর নেই", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                TextButton(onClick = { removing = it }) { Text("সরান") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("ইতিহাস মুছবেন?") },
            text = { Text("শুধু ডাউনলোডের তালিকা মুছবে। লাইব্রেরির বই ও ডাউনলোড করা EPUB ফাইল থাকবে।") },
            confirmButton = { TextButton(onClick = { dl.clearHistory(); confirmClear = false }) { Text("মুছুন") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("বাতিল") } },
        )
    }
    removing?.let { r ->
        val hasFile = r.filePath != null && File(r.filePath).exists()
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("তালিকা থেকে সরাবেন?") },
            text = {
                Text(
                    if (hasFile) "এন্ট্রিটি সরবে। চাইলে ডাউনলোড করা ফাইলও ফোন থেকে মুছতে পারেন।"
                    else "শুধু এই এন্ট্রিটি ইতিহাস থেকে সরবে। লাইব্রেরির বই অক্ষত থাকবে।"
                )
            },
            confirmButton = { TextButton(onClick = { dl.removeRecord(r.id, false); removing = null }) { Text("শুধু এন্ট্রি") } },
            dismissButton = {
                Row {
                    if (hasFile) TextButton(onClick = { dl.removeRecord(r.id, true); removing = null }) { Text("ফাইলসহ মুছুন") }
                    TextButton(onClick = { removing = null }) { Text("বাতিল") }
                }
            },
        )
    }
}
