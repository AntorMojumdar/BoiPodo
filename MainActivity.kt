package com.antor.boipodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antor.boipodo.ui.BoiPodoTheme
import com.antor.boipodo.ui.LibraryScreen
import com.antor.boipodo.ui.LibraryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoiPodoTheme {
                val vm: LibraryViewModel = viewModel()
                LibraryScreen(vm)
            }
        }
    }
}
