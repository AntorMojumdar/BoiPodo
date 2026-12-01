package com.antor.boipodo.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antor.boipodo.data.BookEntity
import com.antor.boipodo.data.BookRepository
import com.antor.boipodo.data.PageRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CurlUi(
    val top: Int,      // ওপরের "ইউনিট" (পৃষ্ঠা বা জোড়া-পৃষ্ঠা)
    val under: Int,    // নিচের ইউনিট
    val finger: Offset,
    val bottom: Boolean,
    val forward: Boolean,
)

private val PAPER = 0xFFF4EBDD.toInt()

/** একটি ইউনিট Render করে: Single Page-এ একটি পৃষ্ঠা, Double Page-এ পাশাপাশি দুটি পৃষ্ঠা জুড়ে একটি Bitmap */
private suspend fun loadUnit(renderer: PageRenderer, unit: Int, step: Int, pw: Int, ph: Int): Bitmap? {
    val first = unit * step
    if (first >= renderer.pageCount) return null
    if (step == 1) return renderer.render(first, pw, ph)
    val a = renderer.render(first, pw, ph) ?: return null
    val b = if (first + 1 < renderer.pageCount) renderer.render(first + 1, pw, ph) else null
    return withContext(Dispatchers.Default) {
        val out = Bitmap.createBitmap(pw * 2, ph, Bitmap.Config.ARGB_8888)
        val cv = AndroidCanvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        cv.drawColor(PAPER)
        fun fit(bm: Bitmap?, left: Float) {
            if (bm == null) return
            val s = min(pw / bm.width.toFloat(), ph / bm.height.toFloat())
            val w = bm.width * s
            val h = bm.height * s
            val x = left + (pw - w) / 2f
            val y = (ph - h) / 2f
            cv.drawBitmap(bm, null, RectF(x, y, x + w, y + h), paint)
        }
        fit(a, 0f)
        fit(b, pw.toFloat())
        out
    }
}

@Composable
fun ReaderScreen(bookId: Long, settings: AppSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { BookRepository(context.applicationContext) }
    var book by remember { mutableStateOf<BookEntity?>(null) }
    var renderer by remember { mutableStateOf<PageRenderer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bookId) {
        val b = repo.getBook(bookId)
        if (b == null) {
            error = tr("বইটি পাওয়া যায়নি")
            return@LaunchedEffect
        }
        val r = withContext(Dispatchers.IO) { runCatching { PageRenderer(File(b.filePath)) }.getOrNull() }
        if (r == null) {
            error = tr("PDF ফাইলটি খোলা যায়নি")
        } else {
            book = b
            renderer = r
        }
    }

    val r0 = renderer
    DisposableEffect(r0) {
        onDispose {
            if (r0 != null) CoroutineScope(Dispatchers.IO).launch { r0.close() }
        }
    }

    BackHandler(onBack = onBack)

    val b0 = book
    val bg = MaterialTheme.colorScheme.background
    when {
        error != null -> Box(Modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(error ?: "", color = MaterialTheme.colorScheme.onBackground)
                TextButton(onClick = onBack) { Text(tr("ফিরে যান")) }
            }
        }
        b0 == null || r0 == null -> Box(Modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> ReaderContent(b0, r0, repo, settings, onBack)
    }
}

@Composable
private fun ReaderContent(
    book: BookEntity,
    renderer: PageRenderer,
    repo: BookRepository,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val view = LocalView.current
    val count = renderer.pageCount
    val animMode = settings.animMode

    var page by rememberSaveable { mutableStateOf(book.lastPage.coerceIn(0, count - 1)) }
    var controls by remember { mutableStateOf(true) }
    var controlsTick by remember { mutableStateOf(0) }
    var fullscreen by remember { mutableStateOf(settings.fullscreenDefault) }
    var scale by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var curl by remember { mutableStateOf<CurlUi?>(null) }
    var animating by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var showGoTo by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    var hiRes by remember { mutableStateOf<Bitmap?>(null) }

    // Double Page শুধু Landscape-এ কার্যকর
    val step = if (settings.doublePage && size.width > size.height) 2 else 1
    val unitCount = (count + step - 1) / step

    val bookmarkFlow = remember(book.id) { repo.observeBookmarks(book.id) }
    val bookmarks by bookmarkFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val isBookmarked = bookmarks.any { it.page / step == page / step }

    // ---- পৃষ্ঠার জ্যামিতি ----
    val margin = with(density) { 10.dp.toPx() }
    val shadowLen = with(density) { 28.dp.toPx() }
    val pageRect: Rect? = remember(size, renderer, step) {
        if (size.width == 0 || size.height == 0) {
            null
        } else {
            val aw = size.width - 2f * margin
            val ah = size.height - 2f * margin
            val asp = renderer.firstAspect * step
            val w: Float
            val h: Float
            if (aw / ah > asp) {
                h = ah; w = ah * asp
            } else {
                w = aw; h = aw / asp
            }
            Rect(Offset((size.width - w) / 2f, (size.height - h) / 2f), Size(w, h))
        }
    }

    // ---- আশপাশের ইউনিট আগে থেকে Render ----
    val unitBitmaps = remember(pageRect, step) { mutableStateMapOf<Int, Bitmap>() }
    LaunchedEffect(page, pageRect, step) {
        val r = pageRect ?: return@LaunchedEffect
        val pw = (r.width / step).toInt().coerceAtLeast(1)
        val ph = r.height.toInt().coerceAtLeast(1)
        val u0 = page / step
        for (u in listOf(u0, u0 + 1, u0 - 1, u0 + 2).filter { it in 0 until unitCount }) {
            if (!unitBitmaps.containsKey(u)) {
                loadUnit(renderer, u, step, pw, ph)?.let { unitBitmaps[u] = it }
            }
        }
        val keep = (u0 - 2)..(u0 + 2)
        unitBitmaps.keys.toList().filter { it !in keep }.forEach { unitBitmaps.remove(it) }
    }

    // ---- জুম করলে উচ্চ রেজোলিউশনে Render ----
    val zoomed = scale > 1.15f
    val zoomLevel = if (scale > 2.2f) 3f else 2f
    LaunchedEffect(page, zoomed, zoomLevel, pageRect, step) {
        hiRes = null
        val r = pageRect
        if (zoomed && r != null) {
            val pw = min(r.width * zoomLevel, 2048f).toInt() / step
            val ph = min(r.height * zoomLevel, 2800f).toInt()
            hiRes = loadUnit(renderer, page / step, step, pw.coerceAtLeast(1), ph.coerceAtLeast(1))
        }
    }

    LaunchedEffect(page) { repo.saveProgress(book.id, page) }

    LaunchedEffect(controls, controlsTick) {
        if (controls) {
            delay(4000)
            controls = false
        }
    }

    DisposableEffect(fullscreen) {
        val window = (view.context as? Activity)?.window
        val ctrl = window?.let { WindowCompat.getInsetsController(it, view) }
        if (fullscreen) {
            ctrl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            ctrl?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            ctrl?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { ctrl?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    // ---------------- সহায়ক ফাংশন ----------------
    fun clampPan(p: Offset, s: Float): Offset {
        val r = pageRect ?: return Offset.Zero
        val mx = max(0f, (r.width * s - size.width) / 2f)
        val my = max(0f, (r.height * s - size.height) / 2f)
        return Offset(p.x.coerceIn(-mx, mx), p.y.coerceIn(-my, my))
    }

    fun makeCurl(forward: Boolean, pos: Offset): CurlUi? {
        val r = pageRect ?: return null
        val u = page / step
        if (forward && u >= unitCount - 1) return null
        if (!forward && u <= 0) return null
        val bottom = pos.y > size.height / 2f
        val cornerY = if (bottom) r.bottom else r.top
        return if (forward) {
            CurlUi(u, u + 1, Offset(r.right, cornerY), bottom, true)
        } else {
            CurlUi(u - 1, u, Offset(r.left - r.width, cornerY), bottom, false)
        }
    }

    fun runTurn(c: CurlUi, complete: Boolean) {
        val r = pageRect ?: return
        val cornerY = if (c.bottom) r.bottom else r.top
        val far = Offset(r.left - r.width, cornerY)
        val flat = Offset(r.right, cornerY)
        val target = if (c.forward) (if (complete) far else flat) else (if (complete) flat else far)
        val from = c.finger
        val dur = (animMode.ms * (if (complete) 1f else 0.7f)).toInt().coerceAtLeast(120)
        animating = true
        scope.launch {
            val a = Animatable(0f)
            a.animateTo(1f, tween(dur, easing = FastOutSlowInEasing)) {
                val t = this.value
                val arc = (if (c.bottom) -1f else 1f) * sin(PI * t).toFloat() * r.height * 0.06f
                curl = c.copy(finger = Offset(lerp(from.x, target.x, t), lerp(from.y, target.y, t) + arc))
            }
            if (complete) page = (if (c.forward) c.under else c.top) * step
            curl = null
            animating = false
        }
    }

    fun autoTurn(forward: Boolean, pos: Offset) {
        if (animating || curl != null) return
        val u = page / step
        if (forward && u >= unitCount - 1) return
        if (!forward && u <= 0) return
        if (animMode == AnimMode.OFF) {
            page = (if (forward) u + 1 else u - 1) * step
            return
        }
        val c = makeCurl(forward, pos) ?: return
        curl = c
        runTurn(c, true)
    }

    fun goTo(p: Int) {
        page = p.coerceIn(0, count - 1)
        scale = 1f
        pan = Offset.Zero
        curl = null
    }

    fun singleTap(pos: Offset) {
        if (scale <= 1.01f && size.width > 0) {
            if (pos.x < size.width * 0.28f) {
                autoTurn(false, pos); return
            }
            if (pos.x > size.width * 0.72f) {
                autoTurn(true, pos); return
            }
        }
        controls = !controls
        controlsTick++
    }

    // ---------------- UI ----------------
    val barColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f)
    val onBar = MaterialTheme.colorScheme.onSurface

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size = it }
                .pointerInput(pageRect, count, animMode, step) {
                    val r = pageRect ?: return@pointerInput
                    val slop = viewConfiguration.touchSlop
                    var lastTapTime = 0L
                    var lastTapPos = Offset.Zero
                    var pendingTap: Job? = null

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (animating) {
                            do {
                                val e = awaitPointerEvent()
                            } while (e.changes.any { it.pressed })
                            return@awaitEachGesture
                        }
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var dragging = false
                        var zoomMode = false
                        var moved = false
                        var forwardDir = true
                        var lastFold = r.right
                        var offSwipe = false
                        var offDx = 0f

                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                zoomMode = true
                                moved = true
                                if (curl != null && !animating) curl = null
                                dragging = false
                                val z = event.calculateZoom()
                                val p = event.calculatePan()
                                val ns = (scale * z).coerceIn(1f, 5f)
                                scale = ns
                                pan = if (ns > 1.01f) clampPan(pan + p, ns) else Offset.Zero
                                event.changes.forEach { it.consume() }
                            } else if (!zoomMode && pressedCount == 1) {
                                val ch: PointerInputChange = event.changes.first { it.pressed }
                                tracker.addPosition(ch.uptimeMillis, ch.position)
                                val dxT = ch.position.x - down.position.x
                                val dyT = ch.position.y - down.position.y
                                if (hypot(dxT, dyT) > slop) moved = true

                                if (scale > 1.01f) {
                                    val d = ch.position - ch.previousPosition
                                    if (d != Offset.Zero) {
                                        pan = clampPan(pan + d, scale)
                                        ch.consume()
                                    }
                                } else if (!dragging && !offSwipe && abs(dxT) > slop && abs(dxT) > abs(dyT)) {
                                    forwardDir = dxT < 0
                                    ch.consume()
                                    if (animMode == AnimMode.OFF) {
                                        offSwipe = true
                                    } else {
                                        val c0 = makeCurl(forwardDir, down.position)
                                        if (c0 != null) {
                                            curl = c0
                                            dragging = true
                                        }
                                    }
                                } else if (dragging) {
                                    val cc = curl
                                    if (cc != null) {
                                        val base = if (forwardDir) r.right else r.left
                                        val fold = (base + dxT).coerceIn(r.left, r.right)
                                        lastFold = fold
                                        val cornerY = if (cc.bottom) r.bottom else r.top
                                        val tilt = min(abs(fold - base) * 0.15f, r.height * 0.25f)
                                        val fy0 = cornerY + dyT * 0.8f
                                        val fy = if (cc.bottom) fy0 - tilt else fy0 + tilt
                                        curl = cc.copy(finger = Offset(2f * fold - r.right, fy))
                                    }
                                    ch.consume()
                                } else if (offSwipe) {
                                    offDx = dxT
                                    ch.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (dragging) {
                            val c = curl
                            if (c != null && !animating) {
                                val vx = tracker.calculateVelocity().x
                                val complete = if (forwardDir) {
                                    vx < -700f || (lastFold < r.left + r.width * 0.6f && vx < 500f)
                                } else {
                                    vx > 700f || (lastFold > r.left + r.width * 0.4f && vx > -500f)
                                }
                                runTurn(c, complete)
                            }
                        } else if (offSwipe) {
                            if (abs(offDx) > size.width * 0.15f) {
                                val u = page / step
                                if (offDx < 0 && u < unitCount - 1) page = (u + 1) * step
                                if (offDx > 0 && u > 0) page = (u - 1) * step
                            }
                        } else if (!moved && !zoomMode) {
                            val now = System.currentTimeMillis()
                            val pos = down.position
                            if (now - lastTapTime < 280L && (pos - lastTapPos).getDistance() < 90f) {
                                pendingTap?.cancel()
                                lastTapTime = 0L
                                scale = if (scale > 1.05f) 1f else 2.5f
                                pan = Offset.Zero
                            } else {
                                lastTapTime = now
                                lastTapPos = pos
                                pendingTap = scope.launch {
                                    delay(280)
                                    singleTap(pos)
                                }
                            }
                        }
                    }
                },
        ) {
            val r = pageRect ?: return@Canvas
            drawIntoCanvas { cv ->
                val nc = cv.nativeCanvas
                val rf = RectF(r.left, r.top, r.right, r.bottom)
                val c = curl
                if (c == null) {
                    nc.save()
                    if (scale != 1f) {
                        nc.translate(pan.x, pan.y)
                        nc.scale(scale, scale, rf.centerX(), rf.centerY())
                    }
                    val u = page / step
                    val bmp = if (scale > 1.15f) (hiRes ?: unitBitmaps[u]) else unitBitmaps[u]
                    CurlRenderer.drawPage(nc, rf, bmp, PAPER)
                    nc.restore()
                } else {
                    CurlRenderer.draw(
                        nc, rf, unitBitmaps[c.top], unitBitmaps[c.under],
                        c.finger.x, c.finger.y, c.bottom, PAPER, shadowLen,
                    )
                }
            }
        }

        // ---- উপরের বার ----
        AnimatedVisibility(
            visible = controls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                color = barColor,
                contentColor = onBar,
                modifier = Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { } },
            ) {
                Row(
                    Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, tr("পিছনে")) }
                    Text(
                        book.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    IconButton(onClick = {
                        controlsTick++
                        val target = (page / step) * step
                        scope.launch { repo.toggleBookmark(book.id, target) }
                    }) {
                        Icon(
                            Icons.Filled.Star, tr("বুকমার্ক"),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else Color(0xFF888888),
                        )
                    }
                    IconButton(onClick = { showBookmarks = true }) { Icon(Icons.Filled.List, tr("বুকমার্ক তালিকা")) }
                    IconButton(onClick = { fullscreen = !fullscreen; controlsTick++ }) {
                        Text(if (fullscreen) "⛶" else "▢")
                    }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Filled.Settings, tr("সেটিংস")) }
                }
            }
        }

        // ---- নিচের বার ----
        AnimatedVisibility(
            visible = controls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                color = barColor,
                contentColor = onBar,
                modifier = Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { } },
            ) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    val shown = (scrub?.roundToInt() ?: page).coerceIn(0, count - 1)
                    Text(
                        "${shown + 1} / $count   •   ${((shown + 1) * 100 / count)}%",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Slider(
                        value = scrub ?: page.toFloat(),
                        onValueChange = { scrub = it; controlsTick++ },
                        onValueChangeFinished = {
                            scrub?.let { goTo(it.roundToInt()) }
                            scrub = null
                        },
                        valueRange = 0f..max(1f, (count - 1).toFloat()),
                    )
                    val pad = PaddingValues(horizontal = 8.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { goTo(0); controlsTick++ }, contentPadding = pad) { Text(tr("প্রথম")) }
                        TextButton(onClick = { showGoTo = true }, contentPadding = pad) { Text(tr("পৃষ্ঠায় যান")) }
                        TextButton(onClick = { goTo(count - 1); controlsTick++ }, contentPadding = pad) { Text(tr("শেষ")) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = {
                            val ns = max(1f, scale / 1.25f)
                            scale = ns; pan = if (ns > 1.01f) clampPan(pan, ns) else Offset.Zero; controlsTick++
                        }, contentPadding = pad) { Text(tr("জুম −")) }
                        TextButton(onClick = {
                            val ns = min(5f, scale * 1.25f)
                            scale = ns; pan = clampPan(pan, ns); controlsTick++
                        }, contentPadding = pad) { Text(tr("জুম +")) }
                        TextButton(onClick = {
                            val r = pageRect
                            if (r != null) {
                                scale = (size.width / r.width).coerceIn(1f, 5f)
                                pan = Offset.Zero
                            }
                            controlsTick++
                        }, contentPadding = pad) { Text(tr("প্রস্থে ফিট")) }
                        TextButton(onClick = { scale = 1f; pan = Offset.Zero; controlsTick++ }, contentPadding = pad) {
                            Text(tr("পৃষ্ঠায় ফিট"))
                        }
                    }
                }
            }
        }
    }

    // ---------------- ডায়ালগ ----------------
    if (showGoTo) {
        var text by remember { mutableStateOf((page + 1).toString()) }
        val n = text.toIntOrNull()
        val valid = n != null && n in 1..count
        AlertDialog(
            onDismissRequest = { showGoTo = false },
            title = { Text(tr("পৃষ্ঠায় যান")) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { ch -> ch.isDigit() }.take(6) },
                    singleLine = true,
                    label = { Text("1 – $count") },
                    isError = text.isNotEmpty() && !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    goTo((n ?: 1) - 1)
                    showGoTo = false
                }) { Text(tr("যান")) }
            },
            dismissButton = { TextButton(onClick = { showGoTo = false }) { Text(tr("বাতিল")) } },
        )
    }

    if (showBookmarks) {
        AlertDialog(
            onDismissRequest = { showBookmarks = false },
            title = { Text(tr("বুকমার্ক")) },
            text = {
                if (bookmarks.isEmpty()) {
                    Text(tr("এখনো কোনো বুকমার্ক নেই। উপরের ★ চেপে বর্তমান পৃষ্ঠা বুকমার্ক করুন।"))
                } else {
                    LazyColumn {
                        items(bookmarks, key = { it.id }) { b ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { goTo(b.page); showBookmarks = false }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(b.title, Modifier.weight(1f))
                                IconButton(onClick = { scope.launch { repo.deleteBookmark(b.id) } }) {
                                    Icon(Icons.Filled.Delete, tr("মুছুন"))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBookmarks = false }) { Text(tr("বন্ধ")) } },
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text(tr("পড়ার সেটিংস")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("পৃষ্ঠা উল্টানোর অ্যানিমেশন"), style = MaterialTheme.typography.labelLarge)
                    AnimMode.entries.forEach { m ->
                        FilterChip(
                            selected = animMode == m,
                            onClick = { settings.updateAnim(m) },
                            label = { Text(tr(m.label)) },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("দুই পৃষ্ঠা (ল্যান্ডস্কেপে)"), Modifier.weight(1f))
                        Switch(checked = settings.doublePage, onCheckedChange = { settings.updateDoublePage(it) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text(tr("ঠিক আছে")) } },
        )
    }
}
