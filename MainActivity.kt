package com.antor.boipodo

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antor.boipodo.download.BookDownloader
import com.antor.boipodo.ui.AboutScreen
import com.antor.boipodo.ui.AppSettings
import com.antor.boipodo.ui.BoiBottomBar
import com.antor.boipodo.ui.BoiPodoTheme
import com.antor.boipodo.ui.DiscoverScreen
import com.antor.boipodo.ui.DiscoverViewModel
import com.antor.boipodo.ui.DownloadsScreen
import com.antor.boipodo.ui.HomeScreen
import com.antor.boipodo.ui.L
import com.antor.boipodo.ui.LanguageDialog
import com.antor.boipodo.ui.LibraryScreen
import com.antor.boipodo.ui.LibraryViewModel
import com.antor.boipodo.ui.NavTab
import com.antor.boipodo.ui.OnboardingPrefs
import com.antor.boipodo.ui.OnboardingScreen
import com.antor.boipodo.ui.ReaderScreen
import com.antor.boipodo.ui.SettingsScreen
import com.antor.boipodo.ui.ThemeMode
import com.antor.boipodo.ui.UpdateViewModel
import com.antor.boipodo.ui.tr

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = remember { AppSettings(applicationContext) }
            val systemDark = isSystemInDarkTheme()
            val effective = if (settings.theme == ThemeMode.SYSTEM) {
                if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
            } else settings.theme
            val dark = effective == ThemeMode.DARK || effective == ThemeMode.AMOLED

            // থিম অনুযায়ী Status/Navigation Bar-এর আইকনের রঙ
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // উর্দু/আরবির জন্য ডান-থেকে-বাঁয়ে লেআউট
            val direction = if (L.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides direction) {
            BoiPodoTheme(effective) {
                val library: LibraryViewModel = viewModel()
                val updates: UpdateViewModel = viewModel()
                val discover: DiscoverViewModel = viewModel()
                var openBookId by rememberSaveable { mutableStateOf<Long?>(null) }
                var tab by rememberSaveable { mutableStateOf("home") }       // home | library | discover | settings
                var sub by rememberSaveable { mutableStateOf("") }          // "" | downloads | about
                var showLang by rememberSaveable { mutableStateOf(false) }
                var onboarded by remember { mutableStateOf(OnboardingPrefs.isDone(applicationContext)) }
                val prompt by updates.prompt.collectAsStateWithLifecycle()
                val books by library.all.collectAsStateWithLifecycle()
                val libraryIds = remember(books) { books.map { it.id }.toSet() }
                val snack = remember { SnackbarHostState() }
                val tabs = remember {
                    listOf(
                        NavTab("home", "হোম", Icons.Filled.Home, Icons.Outlined.Home),
                        NavTab("library", "লাইব্রেরি", Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks),
                        NavTab("discover", "আবিষ্কার", Icons.Filled.Explore, Icons.Outlined.Explore),
                        NavTab("settings", "সেটিংস", Icons.Filled.Settings, Icons.Outlined.Settings),
                    )
                }

                LaunchedEffect(Unit) { updates.autoCheck(settings.autoUpdateCheck) }
                LaunchedEffect(Unit) {
                    BookDownloader.get(applicationContext).events.collect { snack.showSnackbar(it) }
                }

                val id = openBookId
                when {
                    !onboarded -> OnboardingScreen(
                        settings = settings,
                        onFinish = {
                            OnboardingPrefs.markDone(applicationContext)
                            onboarded = true
                        },
                    )
                    id != null -> {
                        // রিডারের পৃষ্ঠা-উল্টানো ও জেসচার সবসময় বাঁ→ডান থাকে (RTL ভাষাতেও)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            ReaderScreen(bookId = id, settings = settings, onBack = { openBookId = null })
                        }
                    }
                    else -> {
                        BackHandler(enabled = sub.isNotEmpty() || tab != "home") {
                            if (sub.isNotEmpty()) sub = "" else tab = "home"
                        }
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { SnackbarHost(snack) },
                            bottomBar = {
                                if (sub.isEmpty()) {
                                    BoiBottomBar(tabs, tab) { tab = it }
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
                                            "home" -> HomeScreen(
                                                vm = library,
                                                onOpen = { openBookId = it },
                                                onDiscover = { tab = "discover" },
                                                onLibrary = { tab = "library" },
                                                onDownloads = { sub = "downloads" },
                                                onLanguage = { showLang = true },
                                            )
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
                                                onDiscover = { tab = "discover" },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showLang) {
                    LanguageDialog(
                        current = settings.language,
                        onSelect = { settings.updateLanguage(it) },
                        onDismiss = { showLang = false },
                    )
                }

                prompt?.let { info ->
                    AlertDialog(
                        onDismissRequest = { updates.dismissPrompt() },
                        title = { Text(tr("BoiPodo আপডেট পাওয়া গেছে")) },
                        text = {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                Text(tr("বর্তমান সংস্করণ: {0}", updates.currentVersion()))
                                Text(tr("নতুন সংস্করণ: {0}", info.version))
                                Text("\n" + tr("নতুন কী আছে:"))
                                Text(info.notes)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                tab = "settings"
                                sub = ""
                                openBookId = null
                                updates.download(info)
                            }) { Text(tr("এখনই আপডেট")) }
                        },
                        dismissButton = { TextButton(onClick = { updates.dismissPrompt() }) { Text(tr("পরে")) } },
                    )
                }
            }
            }
        }
    }
}
