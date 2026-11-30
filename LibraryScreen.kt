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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.data.BookEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: LibraryViewModel, onOpen: (Long) -> Unit, onSettings: () -> Unit, onDiscover: () -> Unit = {}) {
    val books by vm.books.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val progress by vm.importProgress.collectAsStateWithLifecycle()
    val totalBytes by vm.totalBytes.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }

    var searching by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<BookEntity?>(null) }
    var editing by remember { mutableStateOf<BookEntity?>(null) }
    var removing by remember { mutableStateOf<BookEntity?>(null) }

    LaunchedEffect(Unit) { vm.messages.collect { if (it.isNotBlank()) snack.showSnackbar(it) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.import(uris)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = {
                    if (searching) {
                        TextField(
                            value = query,
                            onValueChange = { vm.query.value = it },
                            placeholder = { Text("বই খুঁজুন") },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(
                            "বইপড়ো",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (searching) vm.query.value = ""
                        searching = !searching
                    }) {
                        Icon(if (searching) Icons.Filled.Close else Icons.Filled.Search, "খুঁজুন")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "আরও") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            SortMode.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text((if (m == sort) "✓ " else "") + m.label) },
                                    onClick = { vm.setSort(m); menuOpen = false },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (grid) "লিস্ট ভিউ" else "গ্রিড ভিউ") },
                                onClick = { vm.toggleGrid(); menuOpen = false },
                            )
                            DropdownMenuItem(
                                text = { Text("সেটিংস") },
                                onClick = { menuOpen = false; onSettings() },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("PDF যোগ করুন") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            progress?.let { (done, total) ->
                LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
                Text(
                    "ইমপোর্ট হচ্ছে… $done / $total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusFilter.entries.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { vm.filter.value = f }, label = { Text(f.label) })
                }
            }
            Text(
                "সংরক্ষিত: ${Formatter.formatShortFileSize(context, totalBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )

            if (recent.isNotEmpty() && query.isBlank() && filter == StatusFilter.ALL) {
                Text(
                    "সম্প্রতি পড়া",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(recent, key = { it.id }) { b ->
                        Column(Modifier.width(96.dp).clickable { onOpen(b.id) }) {
                            Cover(b.coverPath, Modifier.fillMaxWidth().aspectRatio(0.7f))
                            Text(b.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (books.isEmpty()) {
                EmptyState(hasQuery = query.isNotBlank() || filter != StatusFilter.ALL, onDiscover = onDiscover)
            } else if (grid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp, 4.dp, 12.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(books, key = { it.id }) { b ->
                        GridBook(b, onOpen = { onOpen(b.id) }, onDetails = { details = b }, onEdit = { editing = b }, onRemove = { removing = b })
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp, 4.dp, 12.dp, 96.dp),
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
                    Text("লেখক: ${b.author.ifBlank { "অজানা (সম্পাদনা করে দিন)" }}")
                    Text("ফাইল: ${b.fileName}")
                    Text("মোট পৃষ্ঠা: ${b.pageCount}")
                    Text("আকার: ${Formatter.formatShortFileSize(context, b.fileSize)}")
                    Text("অগ্রগতি: ${b.progressPercent}%")
                    Text("যোগ করা: ${df.format(Date(b.addedAt))}")
                    Text(if (b.lastOpenedAt == 0L) "শেষ পড়া: এখনো খোলা হয়নি" else "শেষ পড়া: ${df.format(Date(b.lastOpenedAt))}")
                }
            },
            confirmButton = {
                TextButton(onClick = { details = null; onOpen(b.id) }) {
                    Text(if (b.lastOpenedAt == 0L) "পড়া শুরু করুন" else "পড়া চালিয়ে যান")
                }
            },
            dismissButton = { TextButton(onClick = { details = null }) { Text("বন্ধ") } },
        )
    }

    editing?.let { b ->
        var title by remember(b.id) { mutableStateOf(b.title) }
        var author by remember(b.id) { mutableStateOf(b.author) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("বইয়ের তথ্য সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("নাম") }, singleLine = true)
                    OutlinedTextField(author, { author = it }, label = { Text("লেখক") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.edit(b, title, author); editing = null }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("বাতিল") } },
        )
    }

    removing?.let { b ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("বইটি সরাবেন?") },
            text = {
                Text(
                    "“${b.title}” লাইব্রেরি থেকে সরে যাবে এবং অ্যাপের ভেতরের কপিটি মুছে যাবে, " +
                        "সঙ্গে এর বুকমার্ক ও পড়ার অগ্রগতিও যাবে। আপনার ফোনের মূল PDF ফাইলটি মুছবে না।"
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.remove(b); removing = null }) { Text("সরান") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("বাতিল") } },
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
        Text("📖", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(
            if (hasQuery) "কোনো বই মেলেনি" else "PDF নয়, বই পড়ো।",
            style = MaterialTheme.typography.titleLarge,
        )
        if (!hasQuery) {
            Spacer(Modifier.height(8.dp))
            Text(
                "নিচের “PDF যোগ করুন” বোতামে চেপে নিজের বই যোগ করুন, অথবা বৈধ উৎস থেকে নতুন বই খুঁজে নিন।",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.FilledTonalButton(onClick = onDiscover) { Text("বই আবিষ্কার করুন") }
        }
    }
}

@Composable
private fun BookMenu(onDetails: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "অ্যাকশন") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("বইয়ের তথ্য") }, onClick = { open = false; onDetails() })
            DropdownMenuItem(text = { Text("সম্পাদনা / নাম বদল") }, onClick = { open = false; onEdit() })
            DropdownMenuItem(text = { Text("সরান") }, onClick = { open = false; onRemove() })
        }
    }
}

@Composable
private fun GridBook(b: BookEntity, onOpen: () -> Unit, onDetails: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    Column(Modifier.clickable(onClick = onOpen).semantics(mergeDescendants = true) {}) {
        Cover(b.coverPath, Modifier.fillMaxWidth().aspectRatio(0.7f))
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(b.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${b.pageCount} পৃষ্ঠা · ${b.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BookMenu(onDetails, onEdit, onRemove)
        }
        LinearProgressIndicator(progress = { b.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ListBook(b: BookEntity, onOpen: () -> Unit, onDetails: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Cover(b.coverPath, Modifier.width(64.dp).aspectRatio(0.7f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(b.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            if (b.author.isNotBlank()) {
                Text(b.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${b.pageCount} পৃষ্ঠা · ${b.progressPercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { b.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
        }
        BookMenu(onDetails, onEdit, onRemove)
    }
}

@Composable
private fun Cover(path: String?, modifier: Modifier) {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { path?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.shadow(3.dp, shape).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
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
