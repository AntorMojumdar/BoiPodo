package com.antor.boipodo

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antor.boipodo.download.BookDownloader
import com.antor.boipodo.ui.AboutScreen
import com.antor.boipodo.ui.AppSettings
import com.antor.boipodo.ui.BoiPodoTheme
import com.antor.boipodo.ui.DiscoverScreen
import com.antor.boipodo.ui.DiscoverViewModel
import com.antor.boipodo.ui.DownloadsScreen
import com.antor.boipodo.ui.LibraryScreen
import com.antor.boipodo.ui.LibraryViewModel
import com.antor.boipodo.ui.OnboardingPrefs
import com.antor.boipodo.ui.OnboardingScreen
import com.antor.boipodo.ui.ReaderScreen
import com.antor.boipodo.ui.SettingsScreen
import com.antor.boipodo.ui.ThemeMode
import com.antor.boipodo.ui.UpdateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = remember { AppSettings(applicationContext) }
            val dark = settings.theme == ThemeMode.DARK

            // থিম অনুযায়ী Status/Navigation Bar-এর আইকনের রঙ
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            BoiPodoTheme(settings.theme) {
                val library: LibraryViewModel = viewModel()
                val updates: UpdateViewModel = viewModel()
                val discover: DiscoverViewModel = viewModel()
                var openBookId by rememberSaveable { mutableStateOf<Long?>(null) }
                var tab by rememberSaveable { mutableStateOf("library") }   // library | discover | settings
                var sub by rememberSaveable { mutableStateOf("") }          // "" | downloads | about
                var onboarded by remember { mutableStateOf(OnboardingPrefs.isDone(applicationContext)) }
                val prompt by updates.prompt.collectAsStateWithLifecycle()
                val books by library.all.collectAsStateWithLifecycle()
                val libraryIds = remember(books) { books.map { it.id }.toSet() }
                val snack = remember { SnackbarHostState() }

                LaunchedEffect(Unit) { updates.autoCheck(settings.autoUpdateCheck) }
                LaunchedEffect(Unit) {
                    BookDownloader.get(applicationContext).events.collect { snack.showSnackbar(it) }
                }

                val id = openBookId
                when {
                    !onboarded -> OnboardingScreen(onFinish = {
                        OnboardingPrefs.markDone(applicationContext)
                        onboarded = true
                    })
                    id != null -> ReaderScreen(bookId = id, settings = settings, onBack = { openBookId = null })
                    else -> {
                        BackHandler(enabled = sub.isNotEmpty() || tab != "library") {
                            if (sub.isNotEmpty()) sub = "" else tab = "library"
                        }
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { SnackbarHost(snack) },
                            bottomBar = {
                                if (sub.isEmpty()) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        tonalElevation = 0.dp,
                                    ) {
                                        val itemColors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        NavigationBarItem(
                                            selected = tab == "library", onClick = { tab = "library" },
                                            icon = { Icon(Icons.Filled.List, null) }, label = { Text("লাইব্রেরি") },
                                            colors = itemColors,
                                        )
                                        NavigationBarItem(
                                            selected = tab == "discover", onClick = { tab = "discover" },
                                            icon = { Icon(Icons.Filled.Search, null) }, label = { Text("আবিষ্কার") },
                                            colors = itemColors,
                                        )
                                        NavigationBarItem(
                                            selected = tab == "settings", onClick = { tab = "settings" },
                                            icon = { Icon(Icons.Filled.Settings, null) }, label = { Text("সেটিংস") },
                                            colors = itemColors,
                                        )
                                    }
                                }
                            },
                        ) { inner ->
                            Box(Modifier.padding(inner).consumeWindowInsets(inner)) {
                                when (sub) {
                                    "downloads" -> DownloadsScreen(
                                        libraryIds = libraryIds,
                                        onBack = { sub = "" },
                                        onOpenBook = { openBookId = it },
                                    )
                                    "about" -> AboutScreen(onBack = { sub = "" })
                                    else -> Crossfade(targetState = tab, animationSpec = tween(180), label = "tab") { t ->
                                        when (t) {
                                            "discover" -> DiscoverScreen(
                                                vm = discover,
                                                libraryIds = libraryIds,
                                                onOpenBook = { openBookId = it },
                                                onOpenDownloads = { sub = "downloads" },
                                            )
                                            "settings" -> SettingsScreen(
                                                settings, library, updates,
                                                onAbout = { sub = "about" },
                                                onDownloads = { sub = "downloads" },
                                            )
                                            else -> LibraryScreen(
                                                library,
                                                onOpen = { openBookId = it },
                                                onSettings = { tab = "settings" },
                                                onDiscover = { tab = "discover" },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                prompt?.let { info ->
                    AlertDialog(
                        onDismissRequest = { updates.dismissPrompt() },
                        title = { Text("BoiPodo আপডেট পাওয়া গেছে") },
                        text = {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                Text("বর্তমান সংস্করণ: ${updates.currentVersion()}")
                                Text("নতুন সংস্করণ: ${info.version}")
                                Text("\nনতুন কী আছে:")
                                Text(info.notes)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                tab = "settings"
                                sub = ""
                                openBookId = null
                                updates.download(info)
                            }) { Text("এখনই আপডেট") }
                        },
                        dismissButton = { TextButton(onClick = { updates.dismissPrompt() }) { Text("পরে") } },
                    )
                }
            }
        }
    }
}
