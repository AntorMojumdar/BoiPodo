package com.antor.boipodo.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.data.BookEntity
import com.antor.boipodo.data.BookStatus
import java.util.Calendar

/** হোম: পড়া চালিয়ে যান, পরিসংখ্যান, দ্রুত কাজ, সম্প্রতি পড়া ও যোগ করা বই */
@Composable
fun HomeScreen(
    vm: LibraryViewModel,
    onOpen: (Long) -> Unit,
    onDiscover: () -> Unit,
    onLibrary: () -> Unit,
    onDownloads: () -> Unit,
    onLanguage: () -> Unit,
) {
    val books by vm.all.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val progress by vm.importProgress.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { if (it.isNotBlank()) snack.showSnackbar(it) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.import(uris)
    }

    val reading = books.count { it.status == BookStatus.READING }
    val finished = books.count { it.status == BookStatus.COMPLETED }
    val pagesRead = books.filter { it.lastOpenedAt > 0 }.sumOf { minOf(it.lastPage + 1, it.pageCount) }
    val hero = books.filter { it.status == BookStatus.READING }.maxByOrNull { it.lastOpenedAt }
        ?: books.filter { it.status == BookStatus.NOT_STARTED }.maxByOrNull { it.addedAt }
    val fresh = books.sortedByDescending { it.addedAt }.take(10)

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> "শুভ সকাল"
        in 12..16 -> "শুভ অপরাহ্ন"
        in 17..20 -> "শুভ সন্ধ্যা"
        else -> "শুভ রাত্রি"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // ---------- হেডার ----------
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(greeting), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            tr("বইপড়ো"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(tr("PDF নয়, বই পড়ো।"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onLanguage) { Icon(Icons.Filled.Translate, tr("ভাষা")) }
                }
            }

            progress?.let { (done, total) ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
                        Text(tr("ইমপোর্ট হচ্ছে… {0} / {1}", done, total), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ---------- হিরো ----------
            if (hero != null) {
                item { HeroCard(hero) { onOpen(hero.id) } }
            } else {
                item {
                    WelcomeCard(
                        onAdd = { picker.launch(arrayOf("application/pdf")) },
                        onDiscover = onDiscover,
                    )
                }
            }

            // ---------- পরিসংখ্যান ----------
            if (books.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(books.size.toString(), tr("বই"), Icons.Filled.LibraryBooks, Modifier.weight(1f))
                            StatTile(reading.toString(), tr("পড়ছি"), Icons.Filled.AutoStories, Modifier.weight(1f), MaterialTheme.colorScheme.secondary)
                            StatTile(finished.toString(), tr("শেষ"), Icons.Filled.CheckCircle, Modifier.weight(1f), MaterialTheme.colorScheme.tertiary)
                        }
                        if (pagesRead > 0) {
                            Text(
                                tr("এ পর্যন্ত মোট {0} পৃষ্ঠা পড়া হয়েছে", pagesRead),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // ---------- দ্রুত কাজ ----------
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(tr("PDF যোগ করুন"), Icons.Filled.Add, Modifier.weight(1f)) { picker.launch(arrayOf("application/pdf")) }
                    QuickAction(tr("বই আবিষ্কার"), Icons.Filled.Explore, Modifier.weight(1f)) { onDiscover() }
                    QuickAction(tr("ডাউনলোড"), Icons.Filled.Download, Modifier.weight(1f)) { onDownloads() }
                }
            }

            // ---------- সম্প্রতি পড়া ----------
            if (recent.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(tr("সম্প্রতি পড়া"), tr("সব দেখুন"), onLibrary)
                        Shelf(recent, onOpen)
                    }
                }
            }

            // ---------- সম্প্রতি যোগ করা ----------
            if (fresh.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(tr("সম্প্রতি যোগ করা"), tr("সব দেখুন"), onLibrary)
                        Shelf(fresh, onOpen)
                    }
                }
            }
        }
    }
}

@Composable
private fun Shelf(list: List<BookEntity>, onOpen: (Long) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(list, key = { it.id }) { b ->
            Column(
                Modifier.width(112.dp).clip(MaterialTheme.shapes.medium).clickable { onOpen(b.id) },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box {
                    Cover(b.coverPath, Modifier.fillMaxWidth().aspectRatio(0.7f))
                    ProgressBadge(b, Modifier.align(Alignment.BottomEnd).padding(6.dp))
                }
                Text(
                    b.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun HeroCard(book: BookEntity, onClick: () -> Unit) {
    val started = book.lastOpenedAt > 0
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.extras.cardBorder),
    ) {
        Box(Modifier.background(MaterialTheme.extras.heroCard)) {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Cover(book.coverPath, Modifier.width(104.dp).aspectRatio(0.7f))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        tr(if (started) "পড়া চালিয়ে যান" else "নতুন বই — শুরু করুন"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (book.author.isNotBlank()) {
                        Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (started) {
                        LinearProgressIndicator(progress = { book.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                        Text(
                            tr("{0}% সম্পন্ন · পৃষ্ঠা {1}/{2}", book.progressPercent, book.lastPage + 1, book.pageCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            tr("{0} পৃষ্ঠা", book.pageCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Button(onClick = onClick) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(tr(if (started) "চালিয়ে যান" else "পড়া শুরু করুন"))
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeCard(onAdd: () -> Unit, onDiscover: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.extras.cardBorder),
    ) {
        Box(Modifier.background(MaterialTheme.extras.heroCard)) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("📖", style = MaterialTheme.typography.displayMedium)
                Text(tr("স্বাগতম!"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    tr("নিজের PDF যোগ করুন, অথবা বৈধ উৎস থেকে নতুন বই খুঁজে নিন।"),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(tr("PDF যোগ করুন")) }
                FilledTonalButton(onClick = onDiscover, modifier = Modifier.fillMaxWidth()) { Text(tr("বই আবিষ্কার করুন")) }
            }
        }
    }
}
