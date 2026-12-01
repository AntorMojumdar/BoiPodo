package com.antor.boipodo.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.discover.BookFile
import com.antor.boipodo.discover.DiscoverBook
import com.antor.boipodo.discover.FormatFilter
import com.antor.boipodo.discover.FormatType
import com.antor.boipodo.discover.LangFilter
import com.antor.boipodo.download.DlStatus
import com.antor.boipodo.download.DownloadItem
import java.io.File

/** ডাউনলোড-রেকর্ডগুলো থেকে একটি বইয়ের সবচেয়ে প্রাসঙ্গিক অবস্থা; লাইব্রেরি থেকে সরানো হলে null */
internal fun relevantDownload(list: List<DownloadItem>, key: String, libraryIds: Set<Long>): DownloadItem? {
    val mine = list.filter { it.bookKey == key }
    val done = mine.firstOrNull {
        it.status == DlStatus.COMPLETED &&
            ((it.libraryBookId != null && it.libraryBookId in libraryIds) ||
                (it.filePath != null && File(it.filePath).exists()))
    }
    return mine.firstOrNull { it.isActive } ?: mine.firstOrNull { it.status == DlStatus.PAUSED }
        ?: done ?: mine.firstOrNull { it.status == DlStatus.FAILED }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    vm: DiscoverViewModel,
    libraryIds: Set<Long>,
    onOpenBook: (Long) -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val query by vm.query.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val loadingMore by vm.loadingMore.collectAsStateWithLifecycle()
    val searched by vm.searched.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val warnings by vm.warnings.collectAsStateWithLifecycle()
    val canLoadMore by vm.canLoadMore.collectAsStateWithLifecycle()
    val history by vm.historyList.collectAsStateWithLifecycle()
    val popular by vm.popular.collectAsStateWithLifecycle()
    val details by vm.details.collectAsStateWithLifecycle()
    val downloads by vm.downloader.items.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var authorText by rememberSaveable { mutableStateOf(filters.author) }

    LaunchedEffect(Unit) { vm.messages.collect { snack.showSnackbar(it) } }

    val prefs = remember { context.getSharedPreferences("discover", Context.MODE_PRIVATE) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val startDownload: (DiscoverBook, FormatType?) -> Unit = { b, t ->
        if (Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("asked_notif", false) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.download(b, t)
    }
    val openItem: (DownloadItem) -> Unit = { it ->
        val id = it.libraryBookId
        if (id != null && id in libraryIds) onOpenBook(id)
        else if (it.filePath != null && !openFileExternally(context, File(it.filePath), it.format.mime)) {
            vm.messages.tryEmit(tr("EPUB খোলার মতো কোনো অ্যাপ পাওয়া যায়নি"))
        }
    }
    val activeCount = downloads.count { it.isActive }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr("আবিষ্কার"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    TextButton(onClick = onOpenDownloads) {
                        Text(if (activeCount > 0) tr("ডাউনলোড ({0})", activeCount) else tr("ডাউনলোড"))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.query.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(tr("নাম, লেখক বা ISBN দিয়ে খুঁজুন")) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { vm.clearQuery() }) { Icon(Icons.Filled.Close, tr("মুছুন")) }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.setAuthor(authorText); vm.search(); focus.clearFocus() }),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showFilters = !showFilters }) {
                        Text(if (filters.activeCount > 0) tr("ফিল্টার ({0})", filters.activeCount) else tr("ফিল্টার"))
                    }
                    if (filters.activeCount > 0) {
                        TextButton(onClick = { authorText = ""; vm.resetFilters() }) { Text(tr("মুছুন")) }
                    }
                }
                AnimatedVisibility(showFilters) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("ভাষা"), style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LangFilter.entries.forEach { l ->
                                FilterChip(selected = filters.lang == l, onClick = { vm.setLang(l) }, label = { Text(tr(l.label)) })
                            }
                        }
                        Text(tr("ফরম্যাট"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormatFilter.entries.forEach { f ->
                                FilterChip(selected = filters.format == f, onClick = { vm.setFormat(f) }, label = { Text(tr(f.label)) })
                            }
                        }
                        OutlinedTextField(
                            value = authorText,
                            onValueChange = { authorText = it },
                            label = { Text(tr("লেখক (ঐচ্ছিক)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { vm.setAuthor(authorText); vm.search(); focus.clearFocus() }),
                        )
                    }
                }
            }

            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    loading -> item { LoadingBlock(tr("উৎসগুলোতে খোঁজা হচ্ছে…")) }
                    error != null -> item {
                        StateMessage("📡", tr("ফল আনা যায়নি"), error ?: "", tr("আবার চেষ্টা")) { vm.search() }
                    }
                    !searched -> {
                        if (history.isNotEmpty()) {
                            item {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("সাম্প্রতিক খোঁজা"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { vm.clearHistory() }) { Text(tr("সব মুছুন")) }
                                }
                            }
                            items(history, key = { "h_$it" }) { h ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { vm.searchFor(h) }, modifier = Modifier.weight(1f)) {
                                        Text(h, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                                    }
                                    IconButton(onClick = { vm.removeHistory(h) }) { Icon(Icons.Filled.Close, tr("ইতিহাস থেকে সরান")) }
                                }
                            }
                        }
                        item {
                            Text(tr("জনপ্রিয় অনুসন্ধান"), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                popular.forEach { p -> AssistChip(onClick = { vm.searchFor(p) }, label = { Text(p) }) }
                            }
                        }
                        item {
                            Text(
                                tr("বই খোঁজা হয় Internet Archive, Open Library ও Project Gutenberg থেকে — শুধু পাবলিক ডোমেইন বা উন্মুক্ত-অ্যাক্সেস বই ডাউনলোডযোগ্য।"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    results.isEmpty() -> item {
                        StateMessage("🔍", tr("কিছু পাওয়া যায়নি"), tr("অন্য শব্দে, লেখকের নাম দিয়ে বা ফিল্টার কমিয়ে চেষ্টা করুন। ISBN দিলে শুধু বৈধভাবে ডাউনলোডযোগ্য সংস্করণ দেখানো হয়।"))
                    }
                    else -> {
                        if (warnings.isNotEmpty()) {
                            item {
                                Text(
                                    tr("কিছু উৎস সাড়া দেয়নি: {0}", warnings.joinToString(", ")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(results, key = { it.key }) { b ->
                            ResultCard(
                                book = b,
                                item = relevantDownload(downloads, b.key, libraryIds),
                                onDetails = { vm.openDetails(b) },
                                onDownload = { startDownload(b, null) },
                                onOpen = openItem,
                                onResume = { vm.downloader.resume(it) },
                            )
                        }
                        if (canLoadMore) {
                            item {
                                if (loadingMore) LoadingBlock(tr("আরও আনা হচ্ছে…"))
                                else OutlinedButton(onClick = { vm.loadMore() }, modifier = Modifier.fillMaxWidth()) { Text(tr("আরও দেখান")) }
                            }
                        }
                    }
                }
            }
        }
    }

    details?.let { d ->
        ModalBottomSheet(
            onDismissRequest = { vm.closeDetails() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            val b = d.book
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RemoteCover(b.coverUrl, Modifier.width(100.dp).height(144.dp), tr("{0}-এর প্রচ্ছদ", b.title))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(b.title, style = MaterialTheme.typography.titleLarge)
                        if (b.authors.isNotBlank()) Text(b.authors, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (b.language.isNotBlank()) FormatChip(b.language, false)
                            if (b.year.isNotBlank()) FormatChip(b.year, false)
                        }
                        Text(tr("উৎস: {0}", b.sourceName), style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (b.description.isNotBlank()) {
                    Text(b.description, style = MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider()
                Text(tr("ডাউনলোডের বিকল্প"), style = MaterialTheme.typography.titleSmall)
                when {
                    d.resolving -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(tr("উৎস থেকে ফাইলের তালিকা আনা হচ্ছে…"))
                    }
                    d.error != null -> {
                        Text(d.error, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = { vm.retryDetails() }) { Text(tr("আবার চেষ্টা")) }
                    }
                    else -> b.files.forEach { f ->
                        FileRow(
                            file = f,
                            item = downloads.firstOrNull { it.bookKey == b.key && it.format == f.type }
                                ?.let { relevantDownload(listOf(it), b.key, libraryIds) },
                            onDownload = { startDownload(b, f.type) },
                            onOpen = openItem,
                        )
                    }
                }
                TextButton(onClick = { openLink(context, b.sourceUrl) }) { Text(tr("উৎসের পাতা খুলুন")) }
                Text(
                    tr("শুধু বৈধভাবে বিতরণযোগ্য (পাবলিক ডোমেইন / উন্মুক্ত-অ্যাক্সেস) বই এখান থেকে ডাউনলোড হয়। অন্য ক্ষেত্রে উৎসের নিয়ম প্রযোজ্য।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultCard(
    book: DiscoverBook,
    item: DownloadItem?,
    onDetails: () -> Unit,
    onDownload: () -> Unit,
    onOpen: (DownloadItem) -> Unit,
    onResume: (String) -> Unit,
) {
    ElevatedCard(onClick = onDetails, modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RemoteCover(book.coverUrl, Modifier.width(76.dp).height(108.dp), tr("{0}-এর প্রচ্ছদ", book.title))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(book.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                if (book.authors.isNotBlank()) {
                    Text(book.authors, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    book.formatHints.forEach { FormatChip(it.label) }
                    if (book.language.isNotBlank()) FormatChip(book.language, false)
                    if (book.year.isNotBlank()) FormatChip(book.year, false)
                }
                Text(book.sourceName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                ActionArea(item, tr("ডাউনলোড"), onDownload, onOpen, onResume)
            }
        }
    }
}

@Composable
private fun ActionArea(
    item: DownloadItem?,
    downloadLabel: String,
    onDownload: () -> Unit,
    onOpen: (DownloadItem) -> Unit,
    onResume: (String) -> Unit,
) {
    when (item?.status) {
        null, DlStatus.FAILED -> FilledTonalButton(onClick = onDownload) {
            Text(if (item == null) downloadLabel else tr("আবার চেষ্টা"))
        }
        DlStatus.QUEUED -> Text(tr("কিউতে অপেক্ষা…"), style = MaterialTheme.typography.labelMedium)
        DlStatus.DOWNLOADING, DlStatus.VERIFYING -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (item.status == DlStatus.VERIFYING) tr("যাচাই হচ্ছে…") else tr("ডাউনলোড হচ্ছে {0}%", (item.progress * 100).toInt()),
                style = MaterialTheme.typography.labelMedium,
            )
            if (item.status == DlStatus.VERIFYING || item.total <= 0) LinearProgressIndicator(Modifier.fillMaxWidth())
            else LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
        }
        DlStatus.PAUSED -> OutlinedButton(onClick = { onResume(item.id) }) { Text(tr("চালু করুন ({0}%)", (item.progress * 100).toInt())) }
        DlStatus.COMPLETED -> Button(onClick = { onOpen(item) }) {
            Text(if (item.libraryBookId != null) tr("পড়ুন") else tr("খুলুন"))
        }
    }
}

@Composable
private fun FileRow(file: BookFile, item: DownloadItem?, onDownload: () -> Unit, onOpen: (DownloadItem) -> Unit) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(file.type.label, style = MaterialTheme.typography.titleSmall)
            val size = if (file.size > 0) android.text.format.Formatter.formatShortFileSize(ctx, file.size) else tr("আকার অজানা")
            Text(
                size + if (file.type == FormatType.EPUB) tr(" · অন্য রিডার অ্যাপে খুলবে") else tr(" · লাইব্রেরিতে যোগ হবে"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ActionArea(item, tr("ডাউনলোড"), onDownload, onOpen) { id ->
            com.antor.boipodo.download.BookDownloader.get(ctx).resume(id)
        }
    }
}
