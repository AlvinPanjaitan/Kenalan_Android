package com.kenalan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kenalan.app.ui.navigation.KenalanNavHost
import com.kenalan.app.ui.screens.auth.SessionViewModel
import com.kenalan.app.ui.theme.KenalanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as KenalanApplication).container

        setContent {
            val sessionViewModel: SessionViewModel = viewModel(
                factory = SessionViewModel.factory(
                    authRepository = appContainer.authRepository,
                    settingsDataStore = appContainer.settingsDataStore
                )
            )
            val themeMode by sessionViewModel.themeMode.collectAsStateWithLifecycle()

            KenalanTheme(themeMode = themeMode) {
                KenalanNavHost(
                    container = appContainer,
                    sessionViewModel = sessionViewModel,
                    themeMode = themeMode
                )
            }
        }
    }
}
