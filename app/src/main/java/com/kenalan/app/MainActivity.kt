package com.kenalan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kenalan.app.ui.screens.auth.WelcomeScreen
import com.kenalan.app.ui.theme.KenalanTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KenalanTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    WelcomeScreen(
                        onLoginClick = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Halaman login segera tersedia")
                            }
                        },
                        onActivateKeychainClick = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Aktivasi keychain NFC segera tersedia")
                            }
                        }
                    )
                }
            }
        }
    }
}
