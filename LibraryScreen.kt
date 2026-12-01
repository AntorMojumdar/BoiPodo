package com.antor.boipodo.ui

import android.graphics.BitmapFactory
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.data.BookEntity
import com.antor.boipodo.data.BookStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(vm: LibraryViewModel, onOpen: (Long) -> Unit, onDiscover: () -> Unit = {}) {
    val books by vm.books.collectAsStateWithLifecycle()
    val allBooks by vm.all.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val progress by vm.importProgress.collectAsStateWithLifecycle()
    val totalBytes by vm.totalBytes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }

    var sortMenu by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<BookEntity?>(null) }
    var editing by remember { mutableStateOf<BookEntity?>(null) }
    var removing by remember { mutableStateOf<BookEntity?>(null) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val fabExpanded by remember(grid) {
        derivedStateOf { if (grid) gridState.firstVisibleItemIndex == 0 else listState.firstVisibleItemIndex == 0 }
    }

    LaunchedEffect(Unit) { vm.messages.collect { if (it.isNotBlank()) snack.showSnackbar(it) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.import(uris)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("লাইব্রেরি"),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            tr("{0} টি বই · {1}", allBooks.size, Formatter.formatShortFileSize(context, totalBytes)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.Filled.Sort, tr("সাজানোর ধরন")) }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SortMode.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text((if (m == sort) "✓ " else "") + tr(m.label)) },
                                    onClick = { vm.setSort(m); sortMenu = false },
                                )
                            }
                        }
                    }
                    IconButton(onClick = { vm.toggleGrid() }) {
                        Icon(if (grid) Icons.Filled.ViewList else Icons.Filled.GridView, tr(if (grid) "লিস্ট ভিউ" else "গ্রিড ভিউ"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                PillSearchField(
                    value = query,
                    onValueChange = { vm.query.value = it },
                    placeholder = tr("বই খুঁজুন"),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusFilter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { vm.filter.value = f }, label = { Text(tr(f.label)) })
                    }
                }
                progress?.let { (done, total) ->
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
                    Text(
                        tr("ইমপোর্ট হচ্ছে… {0} / {1}", done, total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                expanded = fabExpanded,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(tr("PDF যোগ করুন")) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (books.isEmpty()) {
                EmptyState(hasQuery = query.isNotBlank() || filter != StatusFilter.ALL, onDiscover = onDiscover)
            } else if (grid) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(140.dp),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(books, key = { it.id }) { b ->
                        GridBook(b, onOpen = { onOpen(b.id) }, onDetails = { details = b }, onEdit = { editing = b }, onRemove = { removing = b })
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(books, key = { it.id }) { b ->
                        ListBook(b, onOpen = { onOpen(b.id) }, onDetails = { details = b }, onEdit = { editing = b }, onRemove = { removing = b })
                    }
                }
            }
        }
    }

    details?.let { b ->
        val df = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { details = null },
            title = { Text(b.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("লেখক: {0}", b.author.ifBlank { tr("অজানা (সম্পাদনা করে দিন)") }))
                    Text(tr("ফাইল: {0}", b.fileName))
                    Text(tr("মোট পৃষ্ঠা: {0}", b.pageCount))
                    Text(tr("আকার: {0}", Formatter.formatShortFileSize(context, b.fileSize)))
                    Text(tr("অগ্রগতি: {0}%", b.progressPercent))
                    Text(tr("যোগ করা: {0}", df.format(Date(b.addedAt))))
                    Text(
                        if (b.lastOpenedAt == 0L) tr("শেষ পড়া: এখনো খোলা হয়নি")
                        else tr("শেষ পড়া: {0}", df.format(Date(b.lastOpenedAt)))
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { details = null; onOpen(b.id) }) {
                    Text(if (b.lastOpenedAt == 0L) tr("পড়া শুরু করুন") else tr("পড়া চালিয়ে যান"))
                }
            },
            dismissButton = { TextButton(onClick = { details = null }) { Text(tr("বন্ধ")) } },
        )
    }

    editing?.let { b ->
        var title by remember(b.id) { mutableStateOf(b.title) }
        var author by remember(b.id) { mutableStateOf(b.author) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(tr("বইয়ের তথ্য সম্পাদনা")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text(tr("নাম")) }, singleLine = true)
                    OutlinedTextField(author, { author = it }, label = { Text(tr("লেখক")) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.edit(b, title, author); editing = null }) { Text(tr("সংরক্ষণ")) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(tr("বাতিল")) } },
        )
    }

    removing?.let { b ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(tr("বইটি সরাবেন?")) },
            text = {
                Text(
                    tr("“{0}” লাইব্রেরি থেকে সরে যাবে এবং অ্যাপের ভেতরের কপিটি মুছে যাবে, সঙ্গে এর বুকমার্ক ও পড়ার অগ্রগতিও যাবে। আপনার ফোনের মূল PDF ফাইলটি মুছবে না।", b.title)
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.remove(b); removing = null }) { Text(tr("সরান")) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(tr("বাতিল")) } },
        )
    }
}

@Composable
private fun EmptyState(hasQuery: Boolean, onDiscover: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (hasQuery) "🔍" else "📖", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(
            if (hasQuery) tr("কোনো বই মেলেনি") else tr("PDF নয়, বই পড়ো।"),
            style = MaterialTheme.typography.titleLarge,
        )
        if (!hasQuery) {
            Spacer(Modifier.height(8.dp))
            Text(
                tr("নিচের “PDF যোগ করুন” বোতামে চেপে নিজের বই যোগ করুন, অথবা বৈধ উৎস থেকে নতুন বই খুঁজে নিন।"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onDiscover) { Text(tr("বই আবিষ্কার করুন")) }
        }
    }
}

@Composable
private fun BookMenu(onDetails: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, tr("অ্যাকশন")) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(tr("বইয়ের তথ্য")) }, onClick = { open = false; onDetails() })
            DropdownMenuItem(text = { Text(tr("সম্পাদনা / নাম বদল")) }, onClick = { open = false; onEdit() })
            DropdownMenuItem(text = { Text(tr("সরান")) }, onClick = { open = false; onRemove() })
        }
    }
}

/** কভারের কোণে ছোট অগ্রগতি ব্যাজ: পড়ছি → "৩৬%", শেষ → "✓" (শুরু না হলে কিছু দেখায় না) */
@Composable
internal fun ProgressBadge(b: BookEntity, modifier: Modifier = Modifier) {
    if (b.status == BookStatus.NOT_STARTED) return
    val done = b.status == BookStatus.COMPLETED
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (done) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.68f),
        contentColor = if (done) MaterialTheme.colorScheme.onPrimary else Color.White,
    ) {
        Text(
            if (done) "✓" else "${b.progressPercent}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun GridBook(b: BookEntity, onOpen: () -> Unit, onDetails: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    Column(Modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onOpen).semantics(mergeDescendants = true) {}) {
        Box {
            Cover(b.coverPath, Modifier.fillMaxWidth().aspectRatio(0.7f))
            ProgressBadge(b, Modifier.align(Alignment.BottomEnd).padding(8.dp))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(b.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (b.author.isNotBlank()) b.author else tr("{0} পৃষ্ঠা", b.pageCount),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BookMenu(onDetails, onEdit, onRemove)
        }
        if (b.status == BookStatus.READING) {
            LinearProgressIndicator(progress = { b.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ListBook(b: BookEntity, onOpen: () -> Unit, onDetails: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Cover(b.coverPath, Modifier.width(64.dp).aspectRatio(0.7f))
                ProgressBadge(b, Modifier.align(Alignment.BottomEnd).padding(4.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(b.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                if (b.author.isNotBlank()) {
                    Text(b.author, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    tr("{0} পৃষ্ঠা · {1}%", b.pageCount, b.progressPercent),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (b.status == BookStatus.READING) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { b.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                }
            }
            BookMenu(onDetails, onEdit, onRemove)
        }
    }
}

@Composable
internal fun Cover(path: String?, modifier: Modifier) {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { path?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.shadow(4.dp, shape).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val img = bmp
        if (img != null) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("📖") }
        }
    }
}
