package com.antor.boipodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antor.boipodo.ui.BoiPodoTheme
import com.antor.boipodo.ui.LibraryScreen
import com.antor.boipodo.ui.LibraryViewModel
import com.antor.boipodo.ui.ReaderScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoiPodoTheme {
                val vm: LibraryViewModel = viewModel()
                var openBookId by rememberSaveable { mutableStateOf<Long?>(null) }
                val id = openBookId
                if (id == null) {
                    LibraryScreen(vm, onOpen = { openBookId = it })
                } else {
                    ReaderScreen(bookId = id, onBack = { openBookId = null })
                }
            }
        }
    }
}
