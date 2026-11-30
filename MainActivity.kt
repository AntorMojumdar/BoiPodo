package com.antor.boipodo

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import com.antor.boipodo.ui.AppSettings
import com.antor.boipodo.ui.BoiPodoTheme
import com.antor.boipodo.ui.LibraryScreen
import com.antor.boipodo.ui.LibraryViewModel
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
                var openBookId by rememberSaveable { mutableStateOf<Long?>(null) }
                var inSettings by rememberSaveable { mutableStateOf(false) }
                val prompt by updates.prompt.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) { updates.autoCheck(settings.autoUpdateCheck) }

                val id = openBookId
                when {
                    id != null -> ReaderScreen(bookId = id, settings = settings, onBack = { openBookId = null })
                    inSettings -> {
                        BackHandler { inSettings = false }
                        SettingsScreen(settings, library, updates, onBack = { inSettings = false })
                    }
                    else -> LibraryScreen(library, onOpen = { openBookId = it }, onSettings = { inSettings = true })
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
                                inSettings = true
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
